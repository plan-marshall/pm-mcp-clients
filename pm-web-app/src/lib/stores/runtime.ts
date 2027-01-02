import { tick } from 'svelte';
import { writable, get } from 'svelte/store';
import {
  apiClient,
  type StatusResponse,
  type StateRepresentation,
  type OnboardingState,
  type MachineSettingsRecord,
  type SpeechRole,
  type MachineSettingsUpdateResult,
  type ProjectOverviewResponse,
  type EventStreamState,
  type ProcessNode,
  type ProcessTree,
  type EpicResource,
  type IdentityMarkRecord,
  type DecisionEnvelope,
} from '../api/client';
import {
  decisionKeyOf,
  decisionOfEvent,
  scopedDecisionId,
  type AddressedDecision,
} from '../api/decisionAddress';
import { forgetProjectMethods, readProjectMethodsAgain } from './projectSpeech';
import {
  matchPath,
  type Address,
  type AppRoute,
  type DesignerLevel,
  type ObjectTab,
  type RouteParams,
} from '../routes';
import {
  APP_POSITION,
  currentAddress,
  intentFor,
  openedFromOutside,
  parentOf,
  positionOfState,
  switchTab,
  writeAddress,
  type WriteIntent,
} from '../navigation/history';
import {
  isFillableStart,
  readRememberedPlace,
  runningWorkAddress,
  startAddress,
  unfilledLensAddress,
  writeRememberedPlace,
  type PlaceFacts,
  type RememberedPlace,
} from '../navigation/rememberedPlace';
import { currentLocale, hasMessage, t, translate } from '../i18n';
import { reportSubject } from '../utils/reportSubject';
import { REPORTS_VIEW_EVENTS } from '../views/reportsEvents';
import { askedAtFirstCall, type FirstCall } from '../firstCall';
import { leaveIsRepeated, leaveQuestionStands, passesLeaveGuards } from '../forms';
import {
  MACHINE_STEP_COUNT,
  UNSERVED_STEPS,
  familyOfAspect,
  isLaterRunAnsweredFor,
  isLaterRunOf,
  reconfigureNamesOf,
  servesLaterRun,
  stepOfState,
} from '../machineSteps';
import { focusOpenedHeading } from '../navigation/openedHeading';
import {
  actFailureReason,
  errorCodeOf,
  isStorageUnavailable,
  runtimeWasMissed,
} from '../api/errors';
import { isLoopbackSession } from '../utils/loopback';
import { changesIdentityMark, refreshesProjectView, PROJECT_REFRESH_EVENTS } from './refreshEvents';
import { handleNeedsOperatorChanged, loadAttention, resetAttention } from './attention';

export type { AppRoute, RouteParams };
export type { StartPath } from '../routes';

/**
 * The state of the one event stream (UX-P-12).
 *
 * `connecting` is the first attempt, `connected` a live stream, `reconnecting` a dropped stream
 * that retries, and `offline` the state after the retries gave up — the one that offers `Try
 * again`.
 */
export type StreamState = EventStreamState;

export interface RevokedInfo {
  reason?: string;
  /** The channel the browser was revoked over, `cli` for the terminal. */
  channel?: string;
  /** The label of the device it was revoked from, where the runtime names one. */
  device?: string;
  revoked_at?: string;
}

/**
 * The title of the epic on screen, keyed by its id: a title that belonged to an earlier epic never
 * names the one now on screen (the resource's `display_name` is the project's, never a title).
 */
export interface EpicTitle {
  epicId: string;
  title: string;
}

/** Who can ask for a drain, the values `asked_by` of `runtime.draining` has in the event catalogue. */
const DRAIN_ASKERS = ['operator', 'signal', 'service_manager'] as const;

/** Who asked for a drain. */
export type DrainAsker = (typeof DRAIN_ASKERS)[number];

export interface RuntimeState {
  isInitialized: boolean;
  isPaired: boolean;
  isOnboarded: boolean;
  deviceLabel: string;
  machineName: string;
  currentRoute: AppRoute;
  currentState: StateRepresentation | null;
  onboarding?: OnboardingState | null;
  /**
   * Why the runtime refused the last onboarding step, as the catalogue's error sentence. A refused
   * step leaves the state where it is, so the view shows this instead of failing silently.
   */
  onboardingRefusal?: string | null;
  /**
   * Whether the state on screen replaced a wait this browser did not answer: it was answered in the
   * terminal or on another device while the setup was open here (`onboarding.adoc`, Answered
   * elsewhere). The next step of this browser, and the read that opens the setup, drop it.
   */
  onboardingMoved?: boolean;
  /**
   * Whether the state on screen is a step this browser opened from the automatic run's result to
   * change it (`change:<aspect>` on `auto.result`): the engine calls that aspect as a later run
   * (`onboard_run: reconfigure`) although the first run is not accepted yet. The later run's states
   * serve their `aspect`; the mark keeps a page that opened the Change before a state carried it.
   * It holds while the runtime stands in a state of a step and ends with the first state that is
   * none.
   */
  onboardingChange?: boolean;
  machineSettings?: MachineSettingsRecord | null;
  /** The speech role of the machine's answer, read with the settings; `null` before the first read. */
  machineSpeech?: SpeechRole | null;
  isRevoked: boolean;
  revokedReason: string;
  revokedInfo?: RevokedInfo | null;
  /** Whether `revokedInfo` is what a page assumed of its own act, before the runtime reported it. */
  revokedInfoAssumed?: boolean;
  /** A code in the address bar was not redeemed; the pairing page shows why. */
  pairingFailed?: boolean;
  /**
   * What the first call still asks this browser, or nothing once it keeps both values
   * (`entry.adoc`, The First Call).
   */
  firstCall?: FirstCall | null;
  /**
   * Whether the app still owes the note `Paired as …` of a pairing that asked nothing; the first
   * call carries that line itself.
   */
  pairedNote?: boolean;
  isOffline: boolean;
  /** The state of the event stream, for the offline notice. */
  streamState: StreamState;
  /** The network listener this browser reached the machine over was turned off. */
  isListenerClosed: boolean;
  /** When that listener was turned off, for the page that waits for it. */
  listenerClosedAt?: string | null;
  isDraining: boolean;
  drainInfo?: {
    count?: number;
    /** Who asked for the drain, from `runtime.draining` alone: the status names it in free words. */
    askedBy?: DrainAsker;
    /** What still runs, where the runtime names the items; the count is then its length. */
    items?: string[];
    /**
     * `false` where the runtime says that the drain cannot be withdrawn (a signal's, the service
     * manager's): the status says it to a page that got no event, the event to one that did.
     */
    canWithdraw?: boolean;
    /** What follows the drain: `exit` or `restart`, from the event or the status. */
    after?: 'exit' | 'restart';
  } | null;
  /**
   * Whether the last drain ended because its stop was withdrawn: the frame says so where the line
   * stood, until the runtime drains or stops again.
   */
  stopWithdrawn?: boolean;
  isStopped: boolean;
  activeStep: number;
  /** The steps the runtime reports as done, 1-based. */
  completedSteps: number;
  unreadReportsCount: number;
  quietReportNotice?: string | null;
  /**
   * Counts the arrivals the notice above was written for: a report with the subject of the one
   * before, or without one, still changes what the frame's live region holds, so it is announced.
   */
  quietReportSeq?: number;
  selectedReportDetailPlanId?: string | null;
  openDecisionsCount: number;
  quietDecisionNotice?: string | null;
  /** Counts the arrivals the notice above was written for, as `quietReportSeq` does for a report. */
  quietDecisionSeq?: number;
  /** What the column engine announces after a window shift, in the frame's polite live region. */
  quietNavigationNotice?: string | null;
  /**
   * Whether the machine was never read since the app started, because the start failed: nothing
   * is known of its setup yet, so no page may say anything about it.
   */
  statusOwed?: boolean;
  /**
   * The code of the address the runtime refused, while `pairingFailed` stands; undefined where the
   * runtime was not reached, so that the code may still be good.
   */
  refusedCode?: string;
  /**
   * Whether the pairing with the code of the address failed because this browser keeps no site
   * data, while `pairingFailed` stands: the page then says that, never that the code is used up.
   */
  pairingNoSiteData?: boolean;
  /**
   * Whether the runtime had redeemed the code of the address before the browser failed to keep the
   * pairing, while `pairingNoSiteData` stands: that code is used up, and the page asks for a fresh one.
   */
  pairingCodeSpent?: boolean;
  /**
   * Whether the answer to the code of the address held no pairing record the client can read, while
   * `pairingFailed` stands: the page says that, and nothing of the code, which the answer did not
   * speak of.
   */
  pairingUnreadable?: boolean;
  /**
   * How many codes of the address did not pair: every refusal counts on, so the page tells a second
   * one from the first while `pairingFailed` stands, and puts the focus into the code field again.
   */
  pairingRefusals?: number;
  /** The one line above the page that says what is gone; the next navigation takes it away. */
  goneNotice?: string | null;
  projectEventNotice?: string | null;
  /**
   * Counts the events that announce a changed identity mark. A place that draws a mark from a
   * record of its own reads that record again when the count moves; unlike the notice above, a
   * later project event in the same chunk of the stream never replaces it.
   */
  identityMarkChanges?: number;
  selectedPlanId?: string | null;
  selectedEpicId?: string | null;
  selectedProjectId?: string | null;
  selectedTaskId?: string | null;
  /** The project of the open start, when it has not opened an entry yet. */
  startProjectId?: string | null;
  /** The entry of the open start, once the runtime has opened it. */
  startEntryId?: string | null;
  /** Whether the open start is a plan's or an epic's. */
  startKind?: 'plan' | 'epic';
  /** The project onboarding the project route opens, when it names one. */
  selectedOnboardingId?: string | null;
  /** The project the designer opens, carried in `/designer?project=…`. */
  designerProjectId?: string | null;
  /** The workflow unit the designer opens, carried in `/designer?unit=…`. */
  designerUnitId?: string | null;
  /** The level the designer opens the unit at, carried in `/designer?level=…`. */
  designerLevel?: DesignerLevel | null;
  /**
   * The aspect a `Change` of the settings asked to run again and that could not be opened, or
   * `null`: the onboarding's route says so and offers to try again.
   */
  onboardingUnopened?: string | null;
  /**
   * Whether that `Change` found the runtime at work on an earlier one, in a state that waits for
   * nobody: the page then says to try again when it is done.
   */
  onboardingUnopenedWorking?: boolean;
  /**
   * The tab of the settings the `Change` that opened the onboarding's route started on, or `null`.
   * The way back opens that tab again, so a `Change` made on another tab than the first does not
   * end on the first.
   */
  onboardingReturnTab?: string | null;
  /** The aspect whose `Change` is under way, or `null`: the settings show which one runs. */
  onboardingOpening?: string | null;
  /** How an ended plan ended, when a view opened it from Ended Work. */
  selectedPlanEnded?: EndedPlanInfo | null;
  /** The cleanup items the operator unchecked, kept while a preview or another view is open. */
  cleanupUncheckedIds?: Record<string, boolean>;
  /** The job those unchecked items belong to; a reminder opens a new job with no checks kept. */
  cleanupSelectionJobId?: string | null;
  /** The cleanup item a report's detail opened the job at, highlighted once. */
  cleanupHighlightItemId?: string | null;
  /** The decision the decisions route focuses, as a match of the command palette named it. */
  selectedDecisionId?: string | null;
  /** The work kind a figure asked the overview to show, consumed when it opens. */
  overviewFocus?: 'plans' | 'epics' | null;
  /** The report one `/reports/{id}` address names, until the view resolves its plan. */
  selectedReportId?: string | null;
  /** The lens's scope: the project Running work is narrowed to, `?project=`. */
  lensProject?: string | null;
  /** The lens's mode, scope and follow, as the address carries them. */
  lensMode?: 'ended' | null;
  lensGroup?: 'epic' | null;
  lensFollow?: boolean;
  /** The tab of the object column the address names. */
  objectTab?: string | null;
  /** The object the address opens in place beside its caller. */
  openObject?: { kind: string; id: string } | null;
  /** The process tree of the currently loaded plan, for the navigation chain and Up. */
  currentProcessTree?: ProcessTree | null;
  /** The resource of the currently loaded epic, for the navigation chain and Up. */
  currentEpicResource?: EpicResource | null;
  /** The title of the currently loaded epic, beside its resource, keyed by the epic's id. */
  currentEpicTitle?: EpicTitle | null;
  /** The display name of the project the Projects lens shows, for the trail. */
  currentProjectTitle?: string | null;
  /**
   * The identity mark of the project a view shows, with the project it was read for, so the trail
   * and the tab's icon draw it and never lend it to another project.
   */
  currentProjectMark?: { projectId: string; mark?: IdentityMarkRecord | null } | null;
  /** The title of the decision the decisions view shows, for the trail. */
  currentDecisionTitle?: string | null;
  /** The title of the report the reports view shows, for the trail. */
  currentReportTitle?: string | null;
  /** The project name of the onboarding run on screen, for the trail. */
  currentOnboardingProjectName?: string | null;
  /**
   * The node of the plan's phase tree and the file of its changes, as the address names them. The
   * node is the path of ids from the plan down, joined by `/`, exactly as `node=` carries it.
   */
  phaseNode?: string | null;
  changeFile?: string | null;
  /**
   * The process node last selected in the open plan, kept apart from `phaseNode` because a push
   * clears that field: a return to Process writes it back as `node=`. It names its plan, so a node
   * of another plan is never written into this plan's address. The node is the same path
   * `phaseNode` carries.
   */
  rememberedNode?: { planId: string; nodeId: string } | null;
  /** Whether the chat stands as a side column, and the turn it scrolls to. */
  chatOpen?: boolean;
  chatTurn?: string | null;
  /** The start page's own lens: `?lens=waits`, which the remembered place never fills. */
  lens?: 'waits' | null;
}

/** An ended plan as Ended Work names it, for the plan view it opens. */
export interface EndedPlanInfo {
  plan_id: string;
  outcome?: string | null;
  reason?: string | null;
  ended_at?: string | null;
}

const initialState: RuntimeState = {
  isInitialized: false,
  isPaired: false,
  isOnboarded: false,
  deviceLabel: '',
  machineName: 'local-machine',
  currentRoute: 'pair',
  currentState: null,
  isRevoked: false,
  revokedReason: '',
  revokedInfo: null,
  pairingFailed: false,
  firstCall: null,
  pairedNote: false,
  isOffline: false,
  streamState: 'connecting',
  isListenerClosed: false,
  listenerClosedAt: null,
  isDraining: false,
  drainInfo: null,
  isStopped: false,
  activeStep: 1,
  completedSteps: 0,
  unreadReportsCount: 0,
  quietReportNotice: null,
  selectedReportDetailPlanId: null,
  openDecisionsCount: 0,
  quietDecisionNotice: null,
  quietNavigationNotice: null,
  goneNotice: null,
  projectEventNotice: null,
  identityMarkChanges: 0,
  selectedPlanId: null,
  selectedEpicId: null,
  selectedProjectId: null,
  selectedTaskId: null,
  startProjectId: null,
  startEntryId: null,
  startKind: 'plan',
  selectedOnboardingId: null,
  designerProjectId: null,
  designerUnitId: null,
  designerLevel: null,
  onboardingUnopened: null,
  selectedPlanEnded: null,
  cleanupUncheckedIds: {},
  cleanupSelectionJobId: null,
  cleanupHighlightItemId: null,
  overviewFocus: null,
  selectedReportId: null,
  lensProject: null,
  lensMode: null,
  lensGroup: null,
  lensFollow: false,
  objectTab: null,
  openObject: null,
  phaseNode: null,
  changeFile: null,
  rememberedNode: null,
  chatOpen: false,
  chatTurn: null,
  lens: null,
  currentProcessTree: null,
  currentEpicResource: null,
  currentEpicTitle: null,
  currentProjectTitle: null,
  currentProjectMark: null,
  currentDecisionTitle: null,
  currentReportTitle: null,
  currentOnboardingProjectName: null,
};

export const runtimeStore = writable<RuntimeState>(initialState);

let hashListenerRegistered = false;
let eventsUnsubscribe: (() => void) | null = null;

/**
 * The quiet timer on which the app tries again to reach a runtime it could not reach; the pages
 * of a lost connection wait on the same one.
 */
export const RECONNECT_INTERVAL_MS = 15_000;

/** The timer that retries a failed initialization, while one is owed. */
let recovery: ReturnType<typeof setInterval> | null = null;
/** Whether a retry of the initialization is in flight, so a second one is not started beside it. */
let retryInFlight = false;
/**
 * Counts the stops of the retry. An initialization notes the count at its start, and its failure
 * starts no retry once a stop came after that start: the shell was torn down meanwhile, or another
 * initialization succeeded.
 */
let recoveryStops = 0;

/**
 * Starts retrying the initialization after one failed.
 *
 * The store owns the retry, not the page that shows the lost connection: any successful request
 * clears the offline state and removes that page, but only a successful initialization loads the
 * runtime's state and opens the event stream. The retry therefore runs until one initialization has
 * succeeded, whatever clears the offline state in the meantime.
 *
 * @param stopsAtStart the count of stops the failed initialization noted at its start; a stop
 *   since then wins over the late failure, so no timer outlives the shell that ended the retry
 */
function startRecovery(stopsAtStart: number): void {
  if (recovery !== null || stopsAtStart !== recoveryStops) return;
  recovery = setInterval(
    () => void retryRuntime(get(runtimeStore).streamState === 'connected'),
    RECONNECT_INTERVAL_MS,
  );
}

/** Stops retrying the initialization: one succeeded, or the app is torn down. */
export function stopRuntimeRecovery(): void {
  recoveryStops += 1;
  if (recovery !== null) {
    clearInterval(recovery);
    recovery = null;
  }
}

/**
 * A test hook: no view reads it; the store's tests observe the retry timer through it.
 *
 * @returns whether a retry of the initialization is owed and its timer runs
 */
export function isRuntimeRecovering(): boolean {
  return recovery !== null;
}

/**
 * Runs the initialization again, unless a retry is already in flight. The store's own timer and
 * the page of the unreachable runtime both retry through it, so they never run two side by side.
 *
 * @param keepLive whether this retry is `Try again` on a stream the store still reports connected,
 *   which keeps that subscription instead of tearing it down and opening a second one (UA-045)
 */
export async function retryRuntime(keepLive = false): Promise<void> {
  if (retryInFlight) return;
  retryInFlight = true;
  try {
    await initRuntime(keepLive);
  } finally {
    retryInFlight = false;
  }
}

/**
 * A reconnect controller that manages periodic and manual retries while a view is mounted,
 * ensuring only one reconnection attempt runs at a time and errors are safely caught.
 *
 * @param onStateChange optional callback notified when reconnecting state changes
 * @returns controller with reconnect, start, and stop methods
 */
export function createReconnectLoop(
  onStateChange?: (reconnecting: boolean) => void,
  retryFn: () => Promise<void> = retryRuntime,
) {
  let isReconnecting = false;
  let interval: ReturnType<typeof setInterval> | null = null;
  let mounted = true;

  async function reconnect(): Promise<void> {
    if (isReconnecting || !mounted) return;
    isReconnecting = true;
    onStateChange?.(true);
    try {
      await retryFn();
    } catch {
      // Swallowed: retries continue on the interval or manual trigger
    } finally {
      isReconnecting = false;
      if (mounted) {
        onStateChange?.(false);
      }
    }
  }

  function start(): void {
    mounted = true;
    // A second start neither leaks the first interval nor replaces it: the loop is one timer.
    if (interval !== null) return;
    interval = setInterval(() => void reconnect(), RECONNECT_INTERVAL_MS);
  }

  function stop(): void {
    mounted = false;
    if (interval) {
      clearInterval(interval);
      interval = null;
    }
  }

  return {
    reconnect,
    start,
    stop,
    get isReconnecting() {
      return isReconnecting;
    },
  };
}

/** Where the person stood: the address and the route the store showed. */
interface RouteMark {
  path: string;
  route: AppRoute;
}

/** @returns where the person stands now */
function routeMark(): RouteMark {
  return {
    path: window.location.pathname,
    route: get(runtimeStore).currentRoute,
  };
}

/**
 * @param mark where the person stood when the initialization started
 * @returns whether the person moved since: the initialization then writes no route of its own,
 *   so a late answer never takes them back to the address it read at its start
 */
function navigatedSince(mark: RouteMark): boolean {
  const now = routeMark();
  return now.path !== mark.path || now.route !== mark.route;
}

/**
 * Opens the one shared subscription of the store, or keeps the live one on a retry.
 *
 * `Try again` and the recovery timer re-read the runtime through {@link retryRuntime}, whose
 * `keepLive` is what keeps a stream that is still open. Every other start — the shell's first one,
 * a new pairing after a revocation — opens the subscription again, so a stream the client aborted
 * under the store is always replaced.
 *
 * @param keepLive whether the caller is a retry, which keeps a stream that is still open
 */
function subscribeToEvents(keepLive = false): void {
  if (eventsUnsubscribe && keepLive) {
    // A start or a reload finds decisions it never announced: the set is primed silently, never
    // re-announced (`decisions.adoc#announce`).
    void primeDecisionAnnouncer();
    return;
  }
  eventsUnsubscribe?.();
  eventsUnsubscribe = null;
  eventsUnsubscribe = apiClient.subscribeEvents((event, data) => {
    handleRuntimeEvent(event, data);
  });
  void primeDecisionAnnouncer();
}

/**
 * Reads again what the stream may have missed, instead of announcing it.
 *
 * Every read that a reconnect owes (`UA-043`), and every read a `reset` owes: the runtime says its
 * history is gone and the client reads the scope's resources again (`06-event-catalogue.adoc`).
 */
function readAfterTheStreamCameBack(): void {
  void readLifecycleAgain();
  void refreshReportsCount();
  void refreshDecisionsCount();
  void handleNeedsOperatorChanged();
  void primeDecisionAnnouncer();
  // A method of the speech role may have been withdrawn while the stream was away, or its first read
  // may have failed with the connection.
  if (speechRoleIsAsked()) void loadMachineSpeech();
  readProjectMethodsAgain();
}

/**
 * What the probe of an existing pairing found.
 *
 * `still-paired` keeps the pairing and never redeems; `refused` means the stored secret is no
 * longer accepted, or was dropped while it was asked about, so the code in the address bar is
 * redeemed; `offline` keeps the fragment.
 */
type PairingProbe = 'unpaired' | 'still-paired' | 'refused' | 'offline';

/**
 * What became of the secret a read was sent with. Every tab of the browser shares it, so it can be
 * gone or be another one by the time the read answers.
 *
 * @param secret the secret the read was sent with
 * @param failure the message of the read's failure, or `null` where it was answered
 * @returns `ended` where no pairing is left, `replaced` where a refusal was about a secret another
 *   tab replaced meanwhile, else `kept`
 */
function fateOfSecret(secret: string, failure: string | null): 'kept' | 'ended' | 'replaced' {
  const held = apiClient.getSecret();
  if (!held) return 'ended';
  if (failure !== 'unauthorized') return 'kept';
  return held === secret ? 'ended' : 'replaced';
}

/**
 * Probes the stored secret before a code in the address bar is redeemed.
 *
 * @returns what the probe found
 */
async function probeExistingPairing(): Promise<PairingProbe> {
  const secret = apiClient.getSecret();
  if (!secret) return 'unpaired';
  let failure: string | null = null;
  try {
    await apiClient.getStatus();
  } catch (err: unknown) {
    failure = (err as Error)?.message ?? '';
  }
  const fate = fateOfSecret(secret, failure);
  if (fate === 'replaced') return probeExistingPairing();
  if (fate === 'ended') return 'refused';
  return failure === null ? 'still-paired' : 'offline';
}

/**
 * The address the bar names, mapped to the start point it is.
 *
 * `/` is the list of what waits and parses here like any route; a path that is none of the app's
 * is the page that says so (`entry.adoc#unknown-address`), never another view in its place.
 *
 * @returns the address of the bar
 */
function requestedStart(): Address {
  return currentAddress() ?? { route: 'nowhere' };
}

/** Drops the code fragment after the browser is known to be paired. */
function dropCodeFragment(): void {
  // The fragment is not part of the address the app writes, so the pairing code never reaches the
  // history. The mark of this load was read before this write, so the write never turns a load the
  // app was opened at into an app-created one.
  const address = currentAddress();
  if (address) {
    writeAddress(address, 'replace');
  } else {
    // The start point has no route of its own yet (PLAN-49 registers `/`): the fragment is dropped
    // and the entry the app leaves carries its mark.
    const current =
      typeof window.history.state === 'object' && window.history.state !== null
        ? (window.history.state as Record<string, unknown>)
        : {};
    const position = positionOfState(window.history.state);
    window.history.replaceState(
      {
        ...current,
        path: window.location.pathname,
        pmApp: true,
        ...(position !== null ? { [APP_POSITION]: position } : {}),
      },
      '',
      window.location.pathname,
    );
  }
  runtimeStore.update((s) => ({ ...s, ...NO_PAIRING_FAILURE }));
}

/** The redemption under way, with the fragment that carries its code. */
let redemption: { hash: string; done: Promise<boolean> } | null = null;

/**
 * Redeems the pairing code in the address bar. A code is taken once, and both the start and the
 * event of a changed address look for it: whichever comes second waits for the first's answer.
 *
 * @returns whether a code was redeemed
 */
export async function checkUrlHashForCode(): Promise<boolean> {
  const { hash } = window.location;
  if (redemption?.hash === hash) return redemption.done;
  const mine = { hash, done: redeemCodeOfAddress() };
  redemption = mine;
  try {
    return await mine.done;
  } finally {
    if (redemption === mine) {
      redemption = null;
      // The page of a pairing that ended meanwhile waited for this code; it shows now.
      runtimeStore.update((s) => (s.isRevoked ? { ...s, isInitialized: true } : s));
    }
  }
}

/** @returns the code the fragment of the address carries, as it is written there */
function codeOfAddress(): string | null {
  return /code=([^&]+)/.exec(window.location.hash)?.[1] ?? null;
}

async function redeemCodeOfAddress(): Promise<boolean> {
  const written = codeOfAddress();
  if (written === null) {
    return false;
  }
  const extracted = decodedCode(written);

  // A code is single use and this browser already holds a secret: probe it rather than redeeming
  // again (the spec's Redeem rule). Only a refused secret falls through.
  const probe = await probeExistingPairing();
  if (probe === 'still-paired') {
    dropCodeFragment();
    return false;
  }
  if (probe === 'offline') {
    // The runtime is unreachable: keep the fragment so a later visit can retry.
    runtimeStore.update((s) => ({ ...s, isOffline: true, ...NO_PAIRING_FAILURE }));
    return false;
  }

  try {
    await pairBrowser(extracted);
    dropCodeFragment();
    return true;
  } catch (err: unknown) {
    // Keep the fragment: a premature rewrite loses the code and makes the refusal look like a
    // plain redirect to /pair. The pairing page shows why the code did not pair. Only a code the
    // runtime redeemed before the browser failed to keep the pairing goes: it is used up, and a
    // reload must not offer it again.
    const noSiteData = isStorageUnavailable(err);
    if (noSiteData && err.codeSpent) dropCodeFragment();
    // An answer the client cannot read says nothing of the code, as little as no answer does.
    const unreadable = errorCodeOf(err) === 'invalid_response';
    runtimeStore.update((s) => ({
      ...s,
      pairingFailed: true,
      pairingRefusals: (s.pairingRefusals ?? 0) + 1,
      pairingNoSiteData: noSiteData,
      pairingCodeSpent: noSiteData && err.codeSpent,
      pairingUnreadable: unreadable,
      refusedCode: unreadable || runtimeWasMissed(err) ? undefined : extracted,
    }));
    return false;
  }
}

/**
 * The state without a failed pairing: the failure and what it said of its cause go together, so no
 * later refusal reads the cause of an earlier one.
 */
export const NO_PAIRING_FAILURE = {
  pairingFailed: false,
  pairingNoSiteData: false,
  pairingCodeSpent: false,
  pairingUnreadable: false,
} as const;

/** @param written the code as the address carries it @returns the code; as written where it is no valid encoding */
function decodedCode(written: string): string {
  try {
    return decodeURIComponent(written);
  } catch {
    return written;
  }
}

/** Reads whether the machine is onboarded, and its name, from a status response. */
function onboardedOf(status: StatusResponse): boolean {
  if (typeof status.onboarded === 'boolean') {
    return status.onboarded;
  }
  if (typeof status.machine === 'object' && status.machine) {
    return Boolean(status.machine.onboarded);
  }
  return false;
}

function machineNameOf(status: StatusResponse): string {
  if (typeof status.machine === 'string') {
    return status.machine;
  }
  return status.machine?.name || 'local-machine';
}

/**
 * The one start rule of the app, as a route.
 *
 * The remembered place fills a mark-less load at `/` or at the bare `/overview`; a full address
 * opens what it names, and without a place — and without a remembered place — the app opens what
 * waits, its start page at `/` (needs-and-find.adoc, The Start Page Is What Waits). The onboarding
 * comes first while the machine is not onboarded.
 *
 * @param requested the address the bar names, if it names one
 * @param onboarded whether the machine is onboarded
 * @param place the remembered place
 * @param facts what the runtime knows about the remembered objects
 * @param fromOutside whether the load carries no mark of the app
 * @returns the route to open
 */
export function startRouteFor(
  requested: Address | null,
  onboarded: boolean,
  place: RememberedPlace,
  facts: PlaceFacts,
  fromOutside: boolean,
): AppRoute {
  return startAddress({ fromOutside, requested, onboarded, place, facts }).route ?? 'inbox';
}

/**
 * What the start needs to know about the remembered place: the work it names and the work of its
 * project.
 *
 * @param summary the projects summary, or `null` when it could not be read
 * @param place the remembered place
 * @param objectEnded whether the remembered plan or epic was read and has ended
 * @returns the facts the fall-backs read
 */
export function factsOf(
  summary: ProjectOverviewResponse | null,
  place: RememberedPlace,
  objectEnded = false,
): PlaceFacts {
  const projects = summary?.projects ?? [];
  const project = place.project
    ? projects.find((entry) => entry.project_id === place.project)
    : undefined;
  // A project the machine no longer lists runs nothing; one that was never read may.
  const projectRuns = project ? hasWork({ projects: [project] }) : !(summary && place.project);
  return {
    workRunning: hasWork(summary),
    projectRuns,
    // The summary names no plan, so a remembered plan opens while its project still runs work and
    // falls back to the project otherwise.
    planEnded: projectRuns ? objectEnded : undefined,
  };
}

/** The remembered place a start may open, and whether the object it names has ended. */
interface PlaceAtStart {
  place: RememberedPlace;
  objectEnded: boolean;
}

/** A plan or an epic the runtime no longer has. */
export interface GoneObject {
  kind: 'plan' | 'epic';
  id: string;
  /** The name the page showed. */
  name: string;
}

/**
 * Forgets a plan or an epic the runtime no longer has; its project and its grouping stay.
 *
 * Every tab of the browser shares the remembered place, so it is read again here: only the object
 * that is gone is forgotten, never one another tab remembered since.
 *
 * @param kind whether a plan or an epic is gone
 * @param id its id
 */
function forgetRememberedObject(kind: GoneObject['kind'], id: string): void {
  const { project, group, planId, epicId } = readRememberedPlace();
  if ((kind === 'plan' ? planId : epicId) !== id) return;
  writeRememberedPlace({ project, group });
}

/**
 * Asks the runtime for the remembered plan or epic before the start opens it.
 *
 * One this machine no longer has is forgotten, and the start opens its project instead of a page
 * that says it is missing. A read that fails for any other reason leaves the place as it is: the
 * view it opens says what went wrong. What the read says belongs to the object that was asked
 * about: where another tab remembered another one meanwhile, that one opens, unasked.
 *
 * @param fills whether the start opens the remembered place at all; nothing is asked otherwise
 * @returns the place to start from
 */
async function placeAtStart(fills: boolean): Promise<PlaceAtStart> {
  const { planId, epicId } = readRememberedPlace();
  let objectEnded = false;
  try {
    if (fills && planId) {
      objectEnded = Boolean((await apiClient.getPlanProcess(planId)).ended);
    } else if (fills && epicId) {
      objectEnded = Boolean((await apiClient.getEpicResource(epicId)).terminal_reason);
    }
  } catch (err: unknown) {
    if ((err as { status?: number }).status === 404) {
      if (planId) forgetRememberedObject('plan', planId);
      else if (epicId) forgetRememberedObject('epic', epicId);
    }
  }
  const place = readRememberedPlace();
  const same =
    (place.planId ?? null) === (planId ?? null) && (place.epicId ?? null) === (epicId ?? null);
  return { place, objectEnded: same && objectEnded };
}

/**
 * Whether the machine reports work that runs or waits for the operator.
 *
 * @param summary the projects summary, or `null` when it could not be read
 * @returns `true` when at least one project carries work
 */
function hasWork(summary: ProjectOverviewResponse | null): boolean {
  if (!summary?.projects?.length) {
    return false;
  }
  return summary.projects.some((project) => {
    const plans = Number(project.active_plans_count ?? 0);
    const epics = Number(project.active_epics_count ?? 0);
    const needs = Number(project.needs_operator_count ?? 0);
    return plans > 0 || epics > 0 || needs > 0 || project.setup_needs_operator === true;
  });
}

/**
 * Opens the operator's start page by the same rule as a first visit.
 *
 * The brand click names no address of its own: the start rule decides, so a click never fills the
 * remembered place (that is the Running work entry's job). A route already shown is not written
 * again, so the brand click adds no history entry.
 */
export async function openStartPage(): Promise<void> {
  if (!apiClient.isPaired()) {
    return;
  }
  // The brand is a person's click, and its replace leaves the view: a form with unsaved changes
  // asks first, as for every other entry of the rail.
  if (!passesLeaveGuards(() => void openStartPage())) return;
  const state = get(runtimeStore);
  const intent = beginNavigation();
  const epoch = navigationEpochOf();
  const summary = state.isOnboarded ? await apiClient.getProjects().catch(() => null) : null;
  // The person moved while the summary was in flight, or a later navigation began meanwhile:
  // their choice stands.
  if (intent !== navigationIntent || epoch !== navigationEpochOf()) {
    return;
  }
  const place = readRememberedPlace();
  const target = startRouteFor(null, state.isOnboarded, place, factsOf(summary, place), false);
  if (target !== get(runtimeStore).currentRoute) {
    show({ route: target }, 'replace');
  }
}

/**
 * The parameters a push of a route carries into the store.
 *
 * A start addressed by its project is a plan's unless the caller names the kind: the address
 * carries none, and the kind of the entry that was open last is not the caller's. It goes into the
 * store with the route, in one update, so no state between asks for the kind before.
 *
 * @param route the route that is pushed
 * @param params what the caller names
 * @returns the parameters, with the kind of a start that begins anew
 */
function pushedParams(route: AppRoute, params: RouteParams): RouteParams {
  const startsAnew = route === 'start' && !params.entryId;
  return startsAnew ? { ...params, startKind: params.startKind ?? 'plan' } : params;
}

/**
 * Shows an address and writes it to the bare, as the app's own navigation.
 *
 * @param address the address to show
 * @param intent whether the change pushes a history entry or replaces the current one
 */
function show(address: Address, intent: WriteIntent): void {
  // A push leaves the view (a rail entry, a breadcrumb, Up): a form with unsaved changes asks first.
  if (intent === 'push' && !passesLeaveGuards(() => show(address, intent))) return;
  const route = address.route ?? 'overview';
  applyRoute(route, intent === 'push' ? pushedParams(route, address) : address);
  runtimeStore.update((s) => ({
    ...s,
    ...fieldsOfAddress(address),
    ...(address.project ? { selectedProjectId: address.project } : {}),
  }));
  // The address is written as it was built: the store carries the selection, not every query key
  // (the lens scope is not a store field of its own).
  if (writeAddress(address, intent)) {
    void focusOpenedHeading(intent === 'push' ? {} : { onlyIfLost: true });
  }
}

/**
 * The store fields an address names, so the bar and the store never disagree.
 *
 * @param address the address that was read or written
 * @returns the fields it sets
 */
function fieldsOfAddress(address: Address): Partial<RuntimeState> {
  return {
    lensProject: address.project ?? null,
    lensMode: address.mode ?? null,
    lensGroup: address.group ?? null,
    lensFollow: address.follow ?? false,
    objectTab: address.tab ?? null,
    openObject: address.open ?? null,
    phaseNode: address.node ?? null,
    changeFile: address.file ?? null,
    chatOpen: address.chat ?? false,
    chatTurn: address.turn ?? null,
    lens: address.lens ?? null,
  };
}

/**
 * Opens Running work and fills it from the remembered place, by a push.
 *
 * The rail's entry and the phone's bottom bar both call it; the pushed entry carries the app's
 * mark, so a reload of it stays as it is. A remembered project that runs nothing any more gives way
 * to the list of projects, in the same entry.
 */
export async function openRunningWork(): Promise<void> {
  if (!apiClient.isPaired()) {
    return;
  }
  if (!passesLeaveGuards(() => void openRunningWork())) return;
  const intent = beginNavigation();
  const place = readRememberedPlace();
  // The click is answered at once; the project's work is read behind the lens it opened.
  show(runningWorkAddress(place, { workRunning: true }), 'push');
  if (!place.project) return;
  const opened = lensSelection();
  const epoch = navigationEpochOf();
  const summary = await apiClient.getProjects().catch(() => null);
  // The person picked another destination while the summary was in flight, or a later navigation
  // began meanwhile: it wins.
  if (intent !== navigationIntent || epoch !== navigationEpochOf()) {
    return;
  }
  // Another project, grouping or mode selected in the lens meanwhile is the person's choice too.
  if (lensSelection() !== opened) return;
  const settled = runningWorkAddress(place, factsOf(summary, place));
  if (settled.route !== 'overview') show(settled, 'replace');
}

/** @returns what is selected in the lens: its project, its mode and its grouping, as one value */
function lensSelection(): string {
  const { lensProject, lensMode, lensGroup } = get(runtimeStore);
  return JSON.stringify([lensProject ?? null, lensMode ?? null, lensGroup ?? null]);
}

/**
 * Opens the lens's own list with nothing selected, by a push: what Up and the breadcrumb's lens
 * segment do, and PLAN-144 calls it.
 */
export function openLensList(): void {
  show(unfilledLensAddress(), 'push');
}

/**
 * Opens the start page, the list of what waits, by a push.
 *
 * The rail's first destination and the phone's first item both call it. The pushed entry carries
 * the lens's own address (`/?lens=waits`), so a reload of it stays on the list and the remembered
 * place never fills it — the remembered place only fills a bare load at `/`.
 */
export function openAttention(): void {
  if (!apiClient.isPaired()) {
    return;
  }
  show({ route: 'inbox', lens: 'waits' }, 'push');
}

/**
 * Shows an address of the app and writes it, as the app's own navigation.
 *
 * The attention list's act opens the place an item belongs to through it: the address carries what
 * `pushRoute` takes from the store (a settings tab, for one), so the act never opens a place the
 * address does not name.
 *
 * @param address the address to show
 */
export function openAddress(address: Address): void {
  show(address, 'push');
}

/**
 * Opens an address by replacing the current history entry: Back never returns to the view the
 * address left. The onboarding uses it when a settings state returns the app to the settings, so
 * Back does not replay the same navigation into a loop.
 *
 * @param address the address to replace the current entry with
 */
export function replaceAddress(address: Address): void {
  show(address, 'replace');
}

/**
 * @param status the status the runtime reports
 * @param previousDrainInfo what the store held of the drain, whose `then` stays where the status
 *   names none
 * @returns the lifecycle fields the store keeps, so every read of them agrees
 */
export function lifecycleFieldsOf(
  status: StatusResponse,
  previousDrainInfo?: RuntimeState['drainInfo'],
): Pick<RuntimeState, 'isDraining' | 'drainInfo' | 'isStopped'> &
  Partial<Pick<RuntimeState, 'stopWithdrawn'>> {
  // The daemon's own status resource writes the lifecycle under `state`; the mock and the tests
  // use `lifecycle_state`. Both are read, the daemon's first.
  const lifecycle = status.state ?? status.lifecycle_state;
  const draining = lifecycle === 'draining';
  const stopped = lifecycle === 'stopped';
  const after =
    status.then === 'restart' || status.then === 'exit' ? status.then : previousDrainInfo?.after;
  return {
    isDraining: draining,
    drainInfo: draining
      ? {
          ...drainInfoOf(status.drain_remaining_items, status.drain_remaining_count),
          ...((status.drain_withdrawable ?? status.can_withdraw) === false
            ? { canWithdraw: false }
            : {}),
          ...(after ? { after } : {}),
        }
      : null,
    isStopped: stopped,
    // A runtime that drains or is stopped again has left the withdrawn stop behind; one that runs
    // says nothing about it, so the sentence stays.
    ...(draining || stopped ? { stopWithdrawn: false } : {}),
  };
}

/**
 * @param items the names of what still runs, where the runtime sends them
 * @param count the count the runtime reports beside them
 * @returns what the drain still holds; a named list is its own count, and an empty list says
 *   nothing about the count the runtime reported beside it
 */
function drainInfoOf(
  items: string[] | undefined,
  count: number | undefined,
): NonNullable<RuntimeState['drainInfo']> {
  return {
    items,
    count: items && items.length > 0 ? items.length : count,
  };
}

/** @returns how much a report says of an ended pairing: its reason, its actor and its moment */
function factsOfEnd(info: RevokedInfo): number {
  const known = info.reason === 'device_revoked' || info.reason === 'device_expired';
  const actor = info.channel === 'cli' || info.device;
  return [known, actor, info.revoked_at].filter(Boolean).length;
}

/**
 * Ends the pairing of this browser: the pairing page says why, above its form.
 *
 * One end can be reported twice, by the event stream with its actor and its moment and by a
 * request that was refused with neither: the report that says more stands. Where both say as much,
 * the runtime's stands and not what this page assumed of its own act.
 *
 * @param info what is known of the end
 * @param assumed whether this page says it itself, before the runtime reported it
 */
export function endPairing(info: RevokedInfo, assumed = false): void {
  runtimeStore.update((s) => {
    const known = s.isRevoked ? s.revokedInfo : null;
    const lead = known ? factsOfEnd(known) - factsOfEnd(info) : -1;
    const knownStands = lead > 0 || (lead === 0 && s.revokedInfoAssumed !== true);
    const told = known && knownStands ? known : info;
    return {
      ...s,
      // While a code of the address is redeemed, or is about to be at the start, the app waits:
      // the page would show an end that the code is about to replace.
      isInitialized: redemption === null && (s.isInitialized || codeOfAddress() === null),
      revokedInfoAssumed: told === info ? assumed : s.revokedInfoAssumed,
      isPaired: false,
      isRevoked: true,
      revokedReason: told.reason ?? 'device_revoked',
      revokedInfo: told,
      currentRoute: 'revoked',
      goneNotice: null,
      // The live region stands outside the paired part of the page: what it said last, the title
      // of a plan that is gone among it, does not stay on the page of an ended pairing.
      quietNavigationNotice: null,
      pairedNote: false,
    };
  });
  // The page of an ended pairing keeps no list of what a lost pairing waits for.
  resetAttention();
  forgetMachineSpeech();
  forgetArrivals();
}

/** Opens the page of a browser without a pairing: the first visit's, or the ended pairing's. */
function openUnpaired(): void {
  stopRuntimeRecovery();
  runtimeStore.update((s) => ({
    ...s,
    isInitialized: true,
    isPaired: false,
    // A pairing that ended keeps its page, which says so above the form.
    currentRoute: s.isRevoked ? 'revoked' : 'pair',
  }));
}

/**
 * Opens the page of the ended pairing for a browser whose secret went while the app was read. It
 * may have gone without a word to this page, as when another tab met the end.
 */
function openEnded(): void {
  endPairing({ reason: 'unauthorized' });
  openUnpaired();
}

/** Hands the client what it tells the store: the end of the pairing, the connection, the stream. */
function listenToClient(): void {
  apiClient.setOnRevoked((info) => {
    endPairing(typeof info === 'object' ? info : { reason: info ?? 'device_revoked' });
  });

  apiClient.setOnOffline(() => {
    runtimeStore.update((s) => ({
      ...s,
      isOffline: true,
    }));
  });

  apiClient.setOnOnline(() => {
    // Only a real state change notifies: the request that reports it must not restart the
    // observers that issued it.
    if (get(runtimeStore).isOffline) {
      runtimeStore.update((s) => ({ ...s, isOffline: false }));
    }
  });

  // The stream reports its own state, so the offline notice knows when it has given up instead
  // of inferring it from a request that happened to fail.
  apiClient.setOnStreamState((state) => {
    const previous = get(runtimeStore).streamState;
    if (previous !== state) {
      runtimeStore.update((s) => ({
        ...s,
        streamState: state,
        // A stream goes on with the pairing another tab made meanwhile: its name is the one to show.
        deviceLabel: (state === 'connected' && apiClient.getLabel()) || s.deviceLabel,
      }));
    }
    // The stream came back: what it missed while it was away is read, not announced.
    if (state === 'connected' && (previous === 'reconnecting' || previous === 'offline')) {
      readAfterTheStreamCameBack();
    }
  });
}

/** Opens the page of a browser that holds no secret when the app starts, or starts again. */
function openWithoutSecret(): void {
  // A page that was open with a pairing has lost it; any other browser is here for the first time.
  if (get(runtimeStore).isPaired) openEnded();
  else openUnpaired();
}

/** Listens once for a code that arrives in the address of the open app. */
function listenToHash(): void {
  if (hashListenerRegistered) return;
  window.addEventListener('hashchange', () => {
    void checkUrlHashForCode();
  });
  hashListenerRegistered = true;
}

/**
 * Starts the runtime: the pairing probe, the status read, the route and the shared stream.
 *
 * @param keepLive whether this start is a retry, which keeps a stream that is still open
 */
export async function initRuntime(keepLive = false): Promise<void> {
  // Whether the app was opened from outside is read before anything writes: dropping a pairing
  // fragment is a write of this load, and it must not make the load look app-created.
  const fromOutside = openedFromOutside();
  const stopsAtStart = recoveryStops;
  listenToHash();
  listenToClient();

  const hasCodeInHash = await checkUrlHashForCode();
  if (hasCodeInHash) {
    return;
  }

  const secret = apiClient.getSecret();
  const requested = matchPath(window.location.pathname);
  const mark = routeMark();

  if (!secret) {
    openWithoutSecret();
    return;
  }

  try {
    const status: StatusResponse = await apiClient.getStatus();
    const onboarded = onboardedOf(status);
    const machineName = machineNameOf(status);

    // The landing point depends on whether work runs or waits; the explorer summary answers it.
    // A paired browser that the runtime reports as not onboarded needs no summary.
    const fills = onboarded && fromOutside && isFillableStart(requestedStart());
    const [summary, { place, objectEnded }] = await Promise.all([
      onboarded ? apiClient.getProjects().catch(() => null) : null,
      placeAtStart(fills),
    ]);
    if (!apiClient.isPaired()) {
      // The pairing ended after the first read.
      openEnded();
      return;
    }

    // If there is a current state reported in status, store it
    const currentState: StateRepresentation = status as unknown as StateRepresentation;

    // A person who moved while the reads were in flight stays where they went.
    const facts = factsOf(summary, place, objectEnded);
    const start = startAddress({
      fromOutside,
      requested: requestedStart(),
      onboarded,
      place,
      facts,
    });
    const navigated = navigatedSince(mark);
    // The start address is written before any page adopts the bar, so the fill of the remembered
    // place is what the page reads. A replace, never a push: the entry the app was opened at is
    // the one it shows.
    if (!navigated && start.route) {
      writeAddress(start, 'replace');
    }
    const route = navigated
      ? {}
      : {
          currentRoute: start.route ?? 'inbox',
          ...fieldsOfAddress(start),
          selectedPlanId: start.planId ?? null,
          selectedEpicId: start.epicId ?? null,
          selectedTaskId: start.taskId ?? null,
          startProjectId: start.projectId ?? null,
          startEntryId: start.entryId ?? null,
        };

    runtimeStore.update((s) => ({
      ...s,
      isInitialized: true,
      isPaired: true,
      isOnboarded: onboarded,
      deviceLabel: apiClient.getLabel() ?? '',
      firstCall: askedAtFirstCall(),
      machineName,
      ...route,
      currentState,
      activeStep: stepOfState(currentState?.state),
      ...lifecycleFieldsOf(status, s.drainInfo),
      isOffline: false,
      isRevoked: false,
      statusOwed: false,
    }));

    // The runtime's state is loaded: no retry is owed any longer.
    stopRuntimeRecovery();
    subscribeToEvents(keepLive);
    void refreshReportsCount();
    void refreshDecisionsCount();
    void loadAttention();
  } catch (err: unknown) {
    const fate = fateOfSecret(secret, (err as Error)?.message ?? '');
    if (fate === 'replaced') return initRuntime();
    if (fate === 'ended') {
      openEnded();
      return;
    }
    const moved = navigatedSince(mark);
    runtimeStore.update((s) => ({
      ...s,
      isInitialized: true,
      // The browser still holds its pairing; a status read that failed is no reason to send the
      // person back to the pairing page, or away from the address they opened. The view that
      // address names then draws the error pattern of the load it could not finish. The pairing and
      // entry pages are not views to land on, so they keep the previous route instead, and so does
      // a person who moved while the read was in flight.
      isPaired: true,
      isOffline: true,
      deviceLabel: apiClient.getLabel() ?? '',
      // What this browser is asked first is its own, so it is known without the machine.
      firstCall: askedAtFirstCall(),
      statusOwed: s.statusOwed === true || !s.isInitialized,
      currentRoute:
        !moved && requested && requested.route !== 'pair' && requested.route !== 'entry'
          ? requested.route
          : s.currentRoute,
      selectedPlanId: moved ? s.selectedPlanId : (requested?.planId ?? s.selectedPlanId),
      selectedEpicId: moved ? s.selectedEpicId : (requested?.epicId ?? s.selectedEpicId),
      startProjectId: moved ? s.startProjectId : (requested?.projectId ?? s.startProjectId),
      startEntryId: moved ? s.startEntryId : (requested?.entryId ?? s.startEntryId),
      // No stream opens on this path; the unreachable page owns the retry, and the state records
      // the failure as offline unless a retry already connected one, whose state then stands.
      streamState: s.streamState === 'connected' ? 'connected' : 'offline',
    }));
    // The runtime's state was not loaded: retry until an initialization succeeds, unless the
    // retry was stopped while this one waited.
    startRecovery(stopsAtStart);
  }
}

/**
 * Retries the event stream after it gave up, and re-reads the runtime.
 *
 * The offline notice's `Try again` calls it: the stream reconnects at once, and the status read
 * that follows settles whether the machine is reachable again. The notice stands until the stream is
 * connected, so nothing here writes the stream's state.
 *
 * While a read of the runtime is in flight already, as the retry after a lost connection, nothing is
 * asked: neither the stream nor the runtime, and the call is over at once.
 *
 * @returns settles once the runtime was read again and the attempt of the stream is over, so the
 *   act can show that the attempt it started runs (`README.adoc`, The Stream Offline Notice); at
 *   once where a read of the runtime is in flight
 */
export async function retryEventStream(): Promise<void> {
  if (retryInFlight) return;
  const stream = apiClient.retryEventStream();
  // The stream is kept, live or not: it goes on trying by itself, it is the one Try again revives,
  // and a second stream would lose the events in between (UA-045). Through the guarded retry, never
  // the initialization directly: a click while one is in flight starts no second one.
  await Promise.all([stream, retryRuntime(true)]);
}

/**
 * The newest read of each count.
 *
 * Two bursts can issue two reads, and the older answer can arrive last; only the newest read writes
 * the store, so a late answer never restores a count a newer read already replaced.
 */
let reportsCountGeneration = 0;
let decisionsCountGeneration = 0;

export async function refreshReportsCount(): Promise<void> {
  if (!apiClient.isPaired()) return;
  const generation = (reportsCountGeneration += 1);
  try {
    const page = await apiClient.getReports();
    if (generation !== reportsCountGeneration) return;
    runtimeStore.update((s) => ({
      ...s,
      unreadReportsCount: page.unread_count,
    }));
  } catch {
    // Ignore fetch failures
  }
}

export async function refreshDecisionsCount(): Promise<void> {
  if (!apiClient.isPaired()) return;
  const generation = (decisionsCountGeneration += 1);
  try {
    const decisions = await apiClient.getDecisions();
    if (generation !== decisionsCountGeneration) return;
    runtimeStore.update((s) => ({
      ...s,
      openDecisionsCount: decisions.length,
    }));
  } catch {
    // Ignore fetch failures
  }
}

/**
 * Records that the network listener this browser reached the machine over was closed.
 *
 * A browser on the loopback listener keeps working, so it stays where it is and only the
 * connection banner changes; a browser on the network loses its access and lands on the page
 * that says why, with its pairing kept.
 */
function markListenerClosed(): void {
  const onLoopback = isLoopbackSession();
  const closedAt = new Date().toISOString();
  runtimeStore.update((s) => ({
    ...s,
    isListenerClosed: true,
    listenerClosedAt: s.listenerClosedAt ?? closedAt,
    currentRoute: onLoopback ? s.currentRoute : 'listener-off',
  }));
}

/**
 * A listener change for the LAN listener: closed marks this browser, any other state clears it.
 *
 * The event names the listener in `listener` (`ListenerChangedEvent {listener, state, port}`).
 */
function handleListenerChanged(data: unknown): void {
  const changed = (data || {}) as { state?: string; listener?: string };
  if (changed.listener !== 'lan') {
    return;
  }
  if (changed.state === 'closed') {
    markListenerClosed();
  } else {
    runtimeStore.update((s) => ({ ...s, isListenerClosed: false, listenerClosedAt: null }));
  }
}

/**
 * Announces the column now in view after a shift of the column window, in the frame's polite live
 * region (`navigation.adoc#keys`). The engine calls it; the frame owns the region.
 *
 * @param text what the shift moved to — the column's name and its kind
 */
export function announceNavigation(text: string): void {
  runtimeStore.update((s) => ({ ...s, quietNavigationNotice: text }));
}

/**
 * Says that the object the page showed is gone: one line above the page that took its place, and
 * the same words in the frame's polite live region.
 *
 * @param text the sentence that names the object
 */
function tellGone(text: string): void {
  runtimeStore.update((s) => ({ ...s, goneNotice: text }));
  announceNavigation(text);
}

/**
 * Leaves a plan or an epic the runtime no longer has while its page shows it
 * (`navigation.adoc#missing`): Running work of its project takes its place, the address is
 * replaced, so Back never returns to it, and one line says what is gone.
 *
 * @param gone the object that is gone, with the name the page showed
 * @param projectId the project it belonged to, or `null` when the page never learned it
 */
export function leaveGoneObject(gone: GoneObject, projectId: string | null): void {
  forgetRememberedObject(gone.kind, gone.id);
  // The page of an object that is gone cannot stay, whatever a form on it holds.
  show(projectId ? { route: 'overview', project: projectId } : unfilledLensAddress(), 'replace');
  tellGone(translate(get(currentLocale), 'web.nav.gone', { name: gone.name }));
}

/**
 * Schedules the one re-read of the unread count a burst of report events owes.
 *
 * A count is never moved by ±1 on the strength of an event: two events for one report, or a
 * decision answered and closed, would each move it again. The coalesced read takes the runtime's
 * own figure instead (UA-044).
 */
let reportsCountReadQueued = false;

function scheduleReportsCountRead(): void {
  if (reportsCountReadQueued) return;
  reportsCountReadQueued = true;
  queueMicrotask(() => {
    reportsCountReadQueued = false;
    void refreshReportsCount();
  });
}

/** The same coalesced re-read for the open decisions, whose events arrive in pairs. */
let decisionsCountReadQueued = false;

function scheduleDecisionsCountRead(): void {
  if (decisionsCountReadQueued) return;
  decisionsCountReadQueued = true;
  queueMicrotask(() => {
    decisionsCountReadQueued = false;
    void refreshDecisionsCount();
  });
}

/** The number of the report that arrived last: the read of an earlier one replaces no newer notice. */
let latestArrival = 0;

/**
 * Says quietly which report arrived. The event names the report; its subject is read. A report that
 * cannot be read is still an arrival, without its subject.
 *
 * @param data the payload of `report.sent`
 */
async function announceReport(data: unknown): Promise<void> {
  // A stream of the pairing that just ended may still deliver: its page names nothing.
  if (get(runtimeStore).isRevoked) return;
  const arrival = ++latestArrival;
  const reportId = (data as { report_id?: string } | null)?.report_id;
  const report = reportId ? await apiClient.getReport(reportId).catch(() => null) : null;
  if (arrival !== latestArrival) return;
  runtimeStore.update((s) => ({
    ...s,
    quietReportNotice:
      (report ? reportSubject(report, { t: get(t), has: hasMessage }) : '') ||
      translate(get(currentLocale), 'report.arrival.quiet'),
    quietReportSeq: (s.quietReportSeq ?? 0) + 1,
  }));
}

/** A new or read report: the quiet notice of an arrival and one re-read of the unread count. */
function handleReportEvent(event: string, data: unknown): void {
  if (event === 'report.sent') void announceReport(data);
  scheduleReportsCountRead();
}

/** The storage key of the notification permission the operator gave once. */
const NOTIFY_KEY = 'pm_decision_notify';

/** How long a burst of decisions collects before it makes one notification. */
export const DECISION_BURST_MS = 1000;

/** The fields of a decision an announcement names its subject by. */
export interface AnnouncedDecision {
  id: string;
  subject?: string;
  is_waiver?: boolean;
  /** What names the scope that asked it: its id is unique within that scope only. */
  scope?: string;
  address?: string;
  plan?: string;
}

/** One notification the announcer asks the browser to show. */
export interface AnnouncedNotification {
  title: string;
  onclick: () => void;
}

/** Everything the announcer reads and does, so a test drives it with a fake clock and a fake browser. */
export interface DecisionAnnouncerDeps {
  /** The permission the operator gave, read at the moment a notification would show. */
  permission: () => 'granted' | 'denied' | 'default';
  /**
   * Whether the tab stands in front: a notification is for a tab nobody is looking at, while the
   * quiet notice, the badge and the tab title carry the arrival on the page itself.
   */
  visible: () => boolean;
  /** Reads the decisions that are open now, for the silent prime. */
  openDecisions: () => Promise<ReadonlyArray<AnnouncedDecision>>;
  /** Shows one notification and wires its click. */
  notify: (notification: AnnouncedNotification) => void;
  /** Opens the list of open decisions. */
  openList: () => void;
  /** Opens one decision. */
  openDecision: (id: string) => void;
  setTimer: (callback: () => void, ms: number) => ReturnType<typeof setTimeout>;
  clearTimer: (timer: ReturnType<typeof setTimeout>) => void;
}

/** What the store and the views call. */
export interface DecisionAnnouncer {
  /** Primes the announced set from the open decisions, silently: start, reload and reconnect. */
  prime: () => Promise<void>;
  /** A decision arrived; it is announced once, inside its burst. */
  decisionOpened: (decision: AnnouncedDecision) => void;
  /** An arrived decision was read: a burst that has not shown yet names its subject by the read. */
  decisionRead: (decision: AnnouncedDecision) => void;
  /** A decision closed; it is dropped from a burst that has not shown yet. */
  decisionClosed: (closed: AddressedDecision) => void;
  /** The pairing that may read the decisions ended: the burst that has not shown yet is dropped. */
  pairingEnded: () => void;
}

/** The decisions of one second, and the timer that ends it: each burst has its own. */
interface DecisionBurst {
  decisions: AnnouncedDecision[];
  timer: ReturnType<typeof setTimeout>;
}

/**
 * The decision announcer (`decisions.adoc#announce`): one notification for what is new.
 *
 * It keeps the set of decisions it has announced, and the first read after a start, a reload or a
 * reconnect primes that set silently — a decision the client finds by reading everything again is
 * never announced. Decisions that arrive within one second make one notification, which opens the
 * list of open decisions; a single one opens that decision. A decision answered before the
 * notification shows is dropped from it, and nothing of a decision's content is ever carried: the
 * title names its subject and its kind alone, and neither where the decision could not be read.
 *
 * The burst window opens with the first arrival and does not slide: a steady stream of decisions
 * still makes one notification per second, so an announcement always arrives. A returned stream
 * replays what it missed while the prime still reads: a burst that ends meanwhile waits for that
 * read, and loses what its list holds. It stays apart from the window that opens after it, whose
 * timer is its own and is cancelled with it.
 *
 * @param deps the clock, the browser's notification, the open-decision read and the two ways to open
 * @returns the announcer the event stream and the reconnect prime
 */
export function createDecisionAnnouncer(deps: DecisionAnnouncerDeps): DecisionAnnouncer {
  /** The decisions the announcer has announced, or primed silently, by scope and id. */
  const announced = new Set<string>();
  /** The burst that still collects, with the timer that ends it: the timer is cancelled with it. */
  let collecting: DecisionBurst | null = null;
  /** The decisions of the bursts that ended while a prime was reading: they show once it has read. */
  let owed: AnnouncedDecision[] = [];
  /** The primes that still read the open decisions. */
  let priming = 0;

  /** Shows what one burst collected. */
  function show(collected: AnnouncedDecision[]): void {
    if (collected.length === 0 || deps.permission() !== 'granted' || deps.visible()) {
      return;
    }
    if (collected.length === 1) {
      const decision = collected[0];
      deps.notify({
        title: decision.subject
          ? translate(get(currentLocale), 'decision.notify.title', notificationParams(decision))
          : translate(get(currentLocale), 'decision.arrival.quiet'),
        onclick: () => deps.openDecision(scopedDecisionId(decision)),
      });
      return;
    }
    deps.notify({
      title: translate(get(currentLocale), 'decision.notify.several', { count: collected.length }),
      onclick: () => deps.openList(),
    });
  }

  /**
   * Ends a burst at the end of its second: it shows, or waits for the prime that still reads. What
   * arrives after it opens a window of its own.
   *
   * @param ended the burst whose timer fired
   */
  function end(ended: DecisionBurst): void {
    if (collecting === ended) collecting = null;
    if (priming > 0) {
      owed = [...owed, ...ended.decisions];
      return;
    }
    show(ended.decisions);
  }

  /** Shows what waited for the last prime to read. */
  function showOwed(): void {
    const waited = owed;
    owed = [];
    show(waited);
  }

  /**
   * Rewrites the decisions that have not shown yet, in the burst that collects and in what is owed.
   *
   * @param rewrite what becomes of the decisions of one of them
   */
  function rewritePending(rewrite: (decisions: AnnouncedDecision[]) => AnnouncedDecision[]): void {
    owed = rewrite(owed);
    if (collecting !== null) collecting.decisions = rewrite(collecting.decisions);
  }

  /** @returns the decisions that have not shown yet */
  function pending(): AnnouncedDecision[] {
    return [...owed, ...(collecting?.decisions ?? [])];
  }

  return {
    async prime(): Promise<void> {
      const arrivedBefore = new Set(pending().map(decisionKeyOf));
      priming += 1;
      try {
        const open = new Set((await deps.openDecisions()).map(decisionKeyOf));
        for (const key of open) announced.add(key);
        rewritePending((decisions) =>
          decisions.filter((decision) => {
            const key = decisionKeyOf(decision);
            return arrivedBefore.has(key) || !open.has(key);
          }),
        );
      } catch {
        // An unreadable list primes nothing: the next arrival is then announced, which is the
        // direction that tells the operator too much rather than nothing at all.
      } finally {
        priming -= 1;
        if (priming === 0) showOwed();
      }
    },

    decisionOpened(decision: AnnouncedDecision): void {
      const key = decisionKeyOf(decision);
      if (announced.has(key)) {
        return;
      }
      announced.add(key);
      if (collecting !== null) {
        collecting.decisions = [...collecting.decisions, decision];
        return;
      }
      const burst: DecisionBurst = {
        decisions: [decision],
        timer: deps.setTimer(() => end(burst), DECISION_BURST_MS),
      };
      collecting = burst;
    },

    decisionRead(read: AnnouncedDecision): void {
      const key = decisionKeyOf(read);
      rewritePending((decisions) =>
        decisions.map((decision) => (decisionKeyOf(decision) === key ? read : decision)),
      );
    },

    decisionClosed(closed: AddressedDecision): void {
      const key = decisionKeyOf(closed);
      rewritePending((decisions) =>
        decisions.filter((decision) => decisionKeyOf(decision) !== key),
      );
    },

    pairingEnded(): void {
      owed = [];
      if (collecting !== null) deps.clearTimer(collecting.timer);
      collecting = null;
    },
  };
}

/**
 * The parameters a notification's title names the decision's subject by.
 *
 * @param decision the announced decision
 * @returns the subject, its name and the kind of decision
 */
export function notificationParams(decision: AnnouncedDecision): Record<string, string> {
  const subject = decision.subject ?? '';
  const kind = decision.is_waiver ? 'waiver' : 'decision';
  if (subject.startsWith('epic ')) {
    return { subject: 'epic', name: subject.slice('epic '.length), kind };
  }
  if (subject.startsWith('setup of ')) {
    return { subject: 'setup', project: subject.slice('setup of '.length), kind };
  }
  if (subject.startsWith('start ')) {
    return { subject: 'entry', project: subject.replace(/^start (in )?/, ''), kind };
  }
  return { subject: 'other', name: subject.replace(/^plan /, ''), kind };
}

/**
 * @returns the permission the operator gave once, or the browser's own while they gave none
 */
function decisionNotifyPermission(): 'granted' | 'denied' | 'default' {
  try {
    const stored = window.localStorage.getItem(NOTIFY_KEY);
    if (stored === 'granted' || stored === 'denied') {
      return stored;
    }
    if (typeof Notification === 'undefined') {
      return 'denied';
    }
    const permission = Notification.permission;
    if (permission === 'granted') return 'granted';
    if (permission === 'denied') return 'denied';
    return 'default';
  } catch {
    return 'denied';
  }
}

/** The announcer the app runs: the browser's notification, the runtime's list and the app's routes. */
const decisionAnnouncer = createDecisionAnnouncer({
  permission: decisionNotifyPermission,
  visible: () => typeof document !== 'undefined' && document.visibilityState === 'visible',
  openDecisions: async () => await apiClient.getDecisions(),
  notify: ({ title, onclick }) => {
    try {
      const shown = new Notification(title);
      shown.onclick = () => {
        window.focus();
        onclick();
      };
    } catch {
      // A browser that refuses the notification leaves the tab title and the list to say so.
    }
  },
  openList: () => pushRoute('decisions', {}),
  openDecision: (id) => pushRoute('decision', { decisionId: id }),
  setTimer: (callback, ms) => setTimeout(callback, ms),
  clearTimer: (timer) => clearTimeout(timer),
});

/**
 * Primes the announced set from the decisions open now, silently.
 *
 * @returns the prime, so a caller can wait for it
 */
export async function primeDecisionAnnouncer(): Promise<void> {
  await decisionAnnouncer.prime();
}

/** The read each opened decision waits for before it is announced, by its key; an end drops it. */
const openedReads = new Map<string, symbol>();

/** The number of the decision that arrived last, counted before its read. */
let latestDecisionArrival = 0;

/** The arrival whose notice was written last: the read of an earlier one replaces no newer notice. */
let noticedDecisionArrival = 0;

/**
 * Announces an opened decision. The event names the decision; what it asks is read at its address.
 * The notification's burst begins with the arrival, whatever the read takes: one that is not read
 * by its end, or cannot be, is announced by what the event names and without its subject. A decision
 * that ended before the read answered is not announced. The arrivals are counted before their reads:
 * the notice is one, and it follows the decision that arrived last, whichever read answers last. An
 * earlier decision whose read answers after that writes no notice, also where the later one named
 * no subject or has ended since.
 *
 * @param data the payload of `decision.opened`
 */
async function announceDecision(data: unknown): Promise<void> {
  if (get(runtimeStore).isRevoked) return;
  const arrival = ++latestDecisionArrival;
  const named = decisionOfEvent(data);
  let opened: DecisionEnvelope | null = null;
  if (named) {
    const key = decisionKeyOf(named);
    const read = Symbol(key);
    let isGone = false;
    openedReads.set(key, read);
    decisionAnnouncer.decisionOpened(named);
    try {
      opened = await apiClient.getDecision(named);
    } catch (err: unknown) {
      isGone = (err as { status?: number }).status === 404;
    }
    if (openedReads.get(key) !== read) return;
    openedReads.delete(key);
    if (isGone) {
      decisionAnnouncer.decisionClosed(named);
      return;
    }
    if (opened) decisionAnnouncer.decisionRead(opened);
  }
  // The notification above is each decision's own; the notice is one, and the latest arrival's.
  if (arrival < noticedDecisionArrival) return;
  noticedDecisionArrival = arrival;
  const notice = opened?.title || translate(get(currentLocale), 'decision.arrival.quiet');
  runtimeStore.update((s) => ({
    ...s,
    quietDecisionNotice: notice,
    quietDecisionSeq: (s.quietDecisionSeq ?? 0) + 1,
  }));
}

/**
 * Takes back what the ended pairing let this page say: the notices on screen, the notification that
 * waits for its burst, and the reads on their way, whose answers would name a report or a decision
 * on the page of a browser that may no longer read them.
 */
function forgetArrivals(): void {
  latestArrival += 1;
  openedReads.clear();
  decisionAnnouncer.pairingEnded();
  runtimeStore.update((s) => ({ ...s, quietReportNotice: null, quietDecisionNotice: null }));
}

/** A new or closed decision: one re-read of the open count, the announcement and the arrival notice. */
function handleDecisionEvent(event: string, data: unknown): void {
  if (event === 'decision.opened') {
    void announceDecision(data);
  } else {
    const closed = decisionOfEvent(data);
    if (closed) {
      openedReads.delete(decisionKeyOf(closed));
      decisionAnnouncer.decisionClosed(closed);
    }
  }
  // The count comes from the read, never from ±1: `decision.answered` and `decision.closed` both
  // arrive for one closed decision (UA-044).
  scheduleDecisionsCountRead();
}

/**
 * How many lifecycle changes the store has seen. A snapshot of the status is only applied while
 * this is the value it was read at, so a lifecycle event that arrives during the read wins over
 * the older answer.
 */
let lifecycleEpoch = 0;

/** Counts the reads of the whole lifecycle; an answer older than one taken up is dropped. */
let lifecycleReads = 0;

/** The latest read of the whole lifecycle whose answer was taken up. */
let lifecycleAnswered = 0;

/** @returns the number of lifecycle changes the store has seen so far */
export function lifecycleEpochOf(): number {
  return lifecycleEpoch;
}

/** Advances the lifecycle epoch, so older snapshots cannot overwrite a newer act or event. */
export function advanceLifecycleEpoch(): number {
  lifecycleEpoch += 1;
  return lifecycleEpoch;
}

/**
 * @param data the payload of a `runtime.stopping` event
 * @returns whether the stop is a restart
 */
function isRestart(data: unknown): boolean {
  return (data as { then?: string } | null)?.then === 'restart';
}

/**
 * Reads what a drain still waits for: the event says who asked for the drain, and only the status
 * names the items. A lifecycle event that arrives during the read is newer than its answer, and a
 * read that fails leaves what the store holds.
 *
 * @param epoch the lifecycle epoch of the event that asked for the read
 */
async function readWhatTheDrainWaitsFor(epoch: number): Promise<void> {
  const status = await apiClient.getStatus().catch(() => null);
  const remaining = status && lifecycleFieldsOf(status).drainInfo;
  if (!remaining || epoch !== lifecycleEpoch) return;
  runtimeStore.update((s) => ({
    ...s,
    drainInfo: { ...s.drainInfo, count: remaining.count, items: remaining.items },
  }));
}

/**
 * Reads the lifecycle the stream may have missed: a drain that ended or began while it was away.
 *
 * Without it a drain that ended meanwhile keeps its line with _Stop now_, which would then stop a
 * runtime that works. The drain can be another one by now, so who asked for it is not kept
 * (`system.adoc#draining`). A lifecycle event that arrives during the read is newer than its answer,
 * and so is the answer of a later read; a read that fails leaves what the store holds.
 */
async function readLifecycleAgain(): Promise<void> {
  const epoch = lifecycleEpoch;
  lifecycleReads += 1;
  const read = lifecycleReads;
  const status = await apiClient.getStatus().catch(() => null);
  if (!status || epoch !== lifecycleEpoch || read < lifecycleAnswered) return;
  lifecycleAnswered = read;
  runtimeStore.update((s) => ({ ...s, ...lifecycleFieldsOf(status, s.drainInfo) }));
}

/**
 * Follows a stop or a restart this client asked for, once the runtime accepted it.
 *
 * The event `runtime.draining` can arrive before the answer; its read of what the drain waits for
 * is then older than the answer and dropped. So the answer reads it itself, and the line never
 * stays without its count and items. An event that arrived while the request was pending is newer
 * than the answer, as a runtime with nothing to wait for stops at once: the state it set stays.
 *
 * @param when whether the runtime drains first or stops now
 * @param then whether the runtime exits or has its successor started
 * @param epochAsked the lifecycle epoch read before the request was sent
 */
export function followOwnStop(
  when: 'drain' | 'now',
  then: 'exit' | 'restart',
  epochAsked: number,
): void {
  const superseded = epochAsked !== lifecycleEpoch;
  const epoch = advanceLifecycleEpoch();
  if (when === 'now') {
    // A restart has its successor started: the runtime is not stopped (as `runtime.stopping`).
    if (!superseded && then === 'exit') {
      runtimeStore.update((s) => ({
        ...s,
        isDraining: false,
        drainInfo: null,
        stopWithdrawn: false,
        isStopped: true,
      }));
    }
    return;
  }
  if (!superseded) {
    runtimeStore.update((s) => ({
      ...s,
      isDraining: true,
      isStopped: false,
      stopWithdrawn: false,
      drainInfo: { ...s.drainInfo, askedBy: 'operator', after: then },
    }));
  }
  if (get(runtimeStore).isDraining) void readWhatTheDrainWaitsFor(epoch);
}

/** The runtime's lifecycle: a drain, a withdrawn drain, a restart, or a stop. */
function handleLifecycleEvent(event: string, data: unknown): void {
  const epoch = advanceLifecycleEpoch();
  if (event === 'runtime.draining') {
    const { asked_by, withdrawable, then } = (data ?? {}) as {
      asked_by?: string;
      withdrawable?: boolean;
      then?: string;
    };
    const askedBy = DRAIN_ASKERS.find((asker) => asker === asked_by);
    runtimeStore.update((s) => ({
      ...s,
      isDraining: true,
      isStopped: false,
      stopWithdrawn: false,
      drainInfo: {
        ...s.drainInfo,
        askedBy,
        canWithdraw: withdrawable === false ? false : undefined,
        ...(then === 'restart' || then === 'exit' ? { after: then } : {}),
      },
    }));
    void readWhatTheDrainWaitsFor(epoch);
  } else if (event === 'runtime.drain_withdrawn') {
    runtimeStore.update((s) => ({ ...s, isDraining: false, drainInfo: null, stopWithdrawn: true }));
  } else if (isRestart(data)) {
    // A restart has its successor started on the same release: the drain ends, but the runtime
    // is not stopped, so no page tells the operator to start it on the machine.
    runtimeStore.update((s) => ({
      ...s,
      isDraining: false,
      drainInfo: null,
      stopWithdrawn: false,
      isStopped: false,
    }));
  } else {
    runtimeStore.update((s) => ({
      ...s,
      isDraining: false,
      stopWithdrawn: false,
      isStopped: true,
    }));
  }
}

const REPORT_EVENTS: ReadonlySet<string> = new Set(REPORTS_VIEW_EVENTS);
const DECISION_EVENTS: ReadonlySet<string> = new Set([
  'decision.opened',
  'decision.answered',
  'decision.closed',
]);
const LIFECYCLE_EVENTS: ReadonlySet<string> = new Set([
  'runtime.draining',
  'runtime.drain_withdrawn',
  'runtime.stopping',
]);
/** The stream-control events the store follows: a listener change, and the stream's own end. */
const STREAM_EVENTS: ReadonlySet<string> = new Set(['stream.closed', 'listener.changed']);
/**
 * The events the store reads the machine's onboarding and settings again on: a step of the machine's
 * onboarding moves its progress or enters a state, and a setting is written at one level.
 */
const RECORD_EVENTS: ReadonlySet<string> = new Set([
  'progress.changed',
  'state.entered',
  'settings.changed',
]);

/**
 * The one checked set of every event name this store follows (watch W-12).
 *
 * Every name is a member of `pm-api`'s closed `EventName` catalogue, without an exception: the
 * runtime sends no other, and a rename in the catalogue would silently stop the store from
 * following it. `runtime.test.ts` checks every member, the way `refreshEvents.test.ts` checks the
 * refresh sets.
 */
export const RUNTIME_EVENT_NAMES: readonly string[] = Object.freeze([
  ...STREAM_EVENTS,
  ...REPORT_EVENTS,
  ...DECISION_EVENTS,
  ...LIFECYCLE_EVENTS,
  ...PROJECT_REFRESH_EVENTS,
  ...RECORD_EVENTS,
  // The end of a cleanup, which may have deleted the object on screen.
  'cleanup.done',
  'needs_operator.changed',
  // The stream-control event that says the client's position is gone: the store reads again.
  'reset',
]);

/** The object the address shows, as a re-probe after a cleanup names it. */
interface ShownObject {
  kind: 'plan' | 'epic' | 'report' | 'task';
  id: string;
  /** What the notice prints for it. */
  name: string;
  /** The plan a task belongs to. */
  planId?: string;
}

/**
 * @param state the store
 * @param address the address bar's address
 * @returns the object the address shows, or `null` for a route that shows none
 */
function shownObjectOf(state: RuntimeState, address: Address | null): ShownObject | null {
  switch (address?.route) {
    case 'plan':
      return address.planId
        ? {
            kind: 'plan',
            id: address.planId,
            name:
              state.currentProcessTree?.plan_id === address.planId
                ? state.currentProcessTree.title || address.planId
                : address.planId,
          }
        : null;
    case 'epic': {
      if (!address.epicId) return null;
      // The epic's own title, keyed to its id; never the resource's `display_name` (the project's).
      const title =
        state.currentEpicTitle?.epicId === address.epicId ? state.currentEpicTitle.title : null;
      return { kind: 'epic', id: address.epicId, name: title || address.epicId };
    }
    case 'report':
      return address.reportId
        ? { kind: 'report', id: address.reportId, name: address.reportId }
        : null;
    case 'task':
      return address.planId && address.taskId
        ? { kind: 'task', id: address.taskId, name: address.taskId, planId: address.planId }
        : null;
    default:
      return null;
  }
}

/**
 * @param nodes the plan's process tree
 * @param taskId the task to find
 * @returns whether the tree still carries that task
 */
function treeHasTask(nodes: ProcessNode[], taskId: string): boolean {
  return nodes.some(
    (node) =>
      (node.leaf_tasks ?? []).some((task) => task.task_id === taskId) ||
      treeHasTask(node.sub_nodes ?? [], taskId),
  );
}

/** Where a deletion sends the client: the project's ended work, or the object's parent. */
type DeletionTarget = { kind: 'ended-work'; project: string | null } | { kind: 'parent' };

/**
 * @param state the store
 * @param shown the object the address shows
 * @returns the project of that object, from a cached resource that names the same object
 */
function projectOfShownObject(state: RuntimeState, shown: ShownObject): string | null {
  if (shown.kind === 'epic') {
    const resource = state.currentEpicResource;
    return resource?.epic_id === shown.id ? resource.project_id : null;
  }
  const planId = shown.kind === 'task' ? shown.planId : shown.id;
  const tree = state.currentProcessTree;
  return tree && tree.plan_id === planId ? tree.project.project_id : null;
}

/**
 * Re-probes the object on screen and names where it goes when the runtime no longer has it.
 *
 * @param shown the object the address shows
 * @returns the target, or `null` when the runtime still serves the object or cannot say
 */
async function deletionTargetOf(shown: ShownObject): Promise<DeletionTarget | null> {
  const state = get(runtimeStore);
  const endedWork = (): DeletionTarget => ({
    kind: 'ended-work',
    project: projectOfShownObject(state, shown),
  });
  try {
    if (shown.kind === 'task' && shown.planId) {
      const tree = await apiClient.getPlanProcess(shown.planId);
      return treeHasTask(tree.nodes ?? [], shown.id) ? null : { kind: 'parent' };
    }
    if (shown.kind === 'plan') {
      await apiClient.getPlanProcess(shown.id);
      return null;
    }
    if (shown.kind === 'epic') {
      await apiClient.getEpicResource(shown.id);
      return null;
    }
    await apiClient.getReport(shown.id);
    return null;
  } catch (err: unknown) {
    if ((err as { status?: number }).status !== 404) return null;
    return shown.kind === 'report' ? { kind: 'parent' } : endedWork();
  }
}

/**
 * Follows a cleanup that may have deleted the object on screen: the store re-probes it and, when
 * the runtime no longer serves it, falls back to the target the specification names
 * (`cleanup.adoc#deleting`). The notice says that the object no longer exists; who decided the
 * cleanup and when is in no event and in no resource, so it names neither.
 */
async function fallBackFromCleanup(): Promise<void> {
  const state = get(runtimeStore);
  const intent = navigationIntent;
  const epoch = navigationEpochOf();
  const route = state.currentRoute;
  const shown = shownObjectOf(state, currentAddress());
  if (!shown) return;
  const target = await deletionTargetOf(shown);
  if (!target) return;
  // A navigation that began while the read ran wins, and so does a route the runtime changed on
  // its own (a closed listener, which has no address of its own).
  if (intent !== navigationIntent || epoch !== navigationEpochOf()) return;
  if (get(runtimeStore).currentRoute !== route) return;
  // The address may have moved while the read ran: a stale probe never navigates.
  const stillShown = shownObjectOf(get(runtimeStore), currentAddress());
  if (stillShown?.kind !== shown.kind || stillShown.id !== shown.id) return;
  const notice = translate(get(currentLocale), 'web.nav.gone', { name: shown.name });
  if (target.kind === 'ended-work') {
    const endedWork: Address = {
      route: 'overview',
      project: target.project ?? undefined,
      mode: 'ended',
    };
    applyRoute('overview', endedWork);
    runtimeStore.update((s) => ({
      ...s,
      lensProject: target.project,
      lensMode: 'ended',
    }));
  } else {
    const parent = parentOf(addressOfState(get(runtimeStore)));
    if (!parent?.route) return;
    applyRoute(parent.route, parent);
  }
  writeAddress(addressOfState(get(runtimeStore)), 'replace');
  tellGone(notice);
}

/** Counts the reads of the held epic that mark events started. */
let heldEpicReads = 0;

/** The selected epic a mark changed for while the shell did not hold it yet, or `null`. */
let heldEpicReadOwedFor: string | null = null;

/**
 * Reads the epic the shell holds again, for its mark and its project's: the trail and the tab draw
 * them on every route of the epic, also on one whose view reads the epic only once. A failed read
 * and an epic that is no longer the one held change nothing.
 */
async function readCurrentEpicResourceAgain(): Promise<void> {
  const state = get(runtimeStore);
  const held = state.currentEpicResource;
  if (!held) {
    // A view that holds its epic once may be reading it right now, and its answer can be the one
    // of before the change: the epic is read again once it is held.
    heldEpicReadOwedFor = state.selectedEpicId ?? null;
    return;
  }
  heldEpicReadOwedFor = null;
  // The read asked for last is the one that is kept: an older answer that arrives after it
  // would put the mark of before back.
  const read = ++heldEpicReads;
  const fresh = await apiClient.getEpicResource(held.epic_id).catch(() => null);
  if (read !== heldEpicReads || fresh?.epic_id !== held.epic_id) return;
  runtimeStore.update((s) =>
    s.currentEpicResource?.epic_id === held.epic_id ? { ...s, currentEpicResource: fresh } : s,
  );
}

// The epic a mark event found selected and not yet held is read again when it comes to be held.
runtimeStore.subscribe((state) => {
  const owedFor = heldEpicReadOwedFor;
  const held = state.currentEpicResource;
  if (owedFor === null || !held) return;
  heldEpicReadOwedFor = null;
  if (held.epic_id === owedFor) void readCurrentEpicResourceAgain();
});

/**
 * Notes an event the project views read again for, and counts it where it changed an identity
 * mark: the places that draw a mark from their own record follow the count.
 *
 * @param event the name of the event
 */
function handleProjectViewEvent(event: string): void {
  // A project enrolled again can come with other settings.
  if (event === 'project.changed') readProjectMethodsAgain();
  const marks = changesIdentityMark(event) ? 1 : 0;
  runtimeStore.update((s) => ({
    ...s,
    projectEventNotice: `${event}_${Date.now()}`,
    identityMarkChanges: (s.identityMarkChanges ?? 0) + marks,
  }));
  if (marks === 0) return;
  // The list of what waits names the project and the epic of every row by their marks, and
  // only the read carries a mark: the list is read again, as every view reads its own record.
  void handleNeedsOperatorChanged();
  void readCurrentEpicResourceAgain();
}

/**
 * Reads again what an onboarding step or a changed setting may have changed: a project's own speech
 * methods come with each of them, since a value can be written at any level of the configuration.
 *
 * @param event the name of the event
 * @param data its payload
 */
function handleRecordEvent(event: string, data: unknown): void {
  const { level, scope } = (data ?? {}) as { level?: string; scope?: { kind?: string } };
  if (event === 'settings.changed') {
    readProjectMethodsAgain();
    if (level === 'machine') void readChangedMachineSettings();
    return;
  }
  // The progress and the states of a plan, an entry or a project's setup are no step of the machine.
  if (scope?.kind !== 'machine') return;
  readProjectMethodsAgain();
  void loadOnboardingState();
  // The roles step records the methods of the speech role, also where no consent changed: a
  // settings view that holds the role reads it again.
  // A first read still under way counts too: its answer may be from before the step.
  if (speechRoleIsAsked()) void loadMachineSpeech();
}

export function handleRuntimeEvent(event: string, data: unknown): void {
  if (event === 'stream.closed') {
    if ((data as { reason?: string })?.reason === 'listener_closed') {
      markListenerClosed();
    }
  } else if (event === 'listener.changed') {
    handleListenerChanged(data);
  } else if (REPORT_EVENTS.has(event)) {
    handleReportEvent(event, data);
  } else if (DECISION_EVENTS.has(event)) {
    handleDecisionEvent(event, data);
  } else if (LIFECYCLE_EVENTS.has(event)) {
    handleLifecycleEvent(event, data);
  } else if (event === 'cleanup.done') {
    void fallBackFromCleanup();
  } else if (refreshesProjectView(event)) {
    handleProjectViewEvent(event);
  } else if (RECORD_EVENTS.has(event)) {
    handleRecordEvent(event, data);
  } else if (event === 'needs_operator.changed') {
    // The list of what waits is the shell's count and the start page's rows: it follows every
    // change the runtime announces, whoever resolved the item.
    void handleNeedsOperatorChanged();
  } else if (event === 'reset') {
    // The runtime no longer holds the events after the client's position: the scope's resources are
    // read again (`06-event-catalogue.adoc`, `reset`).
    readAfterTheStreamCameBack();
  }
}

/**
 * Pairs this browser with a code and opens the app.
 *
 * The runtime can end the new pairing before the app is read: the browser then stays on the page of
 * the ended pairing, with the reason of this one.
 *
 * @param code the pairing code, as it was typed or as the address carries it
 */
export async function pairBrowser(code: string): Promise<void> {
  const res = await apiClient.pair(code);
  const formerEnd = get(runtimeStore).revokedInfo;
  const read = await apiClient.getStatus().catch(() => null);
  // A machine that was not read is not one that is not set up: the page of the lost connection
  // stands until it was, and it goes on trying.
  const statusOwed = read === null;
  const status = read ?? ({ status: 'ready' } as StatusResponse);
  const onboarded = onboardedOf(status);
  const machineName = machineNameOf(status);
  // Pairing is the main path into the app, so it applies the same landing rule as a reload. A
  // deep link opened with the code keeps its route and its identifiers.
  const requested = matchPath(window.location.pathname);
  const summary = onboarded ? await apiClient.getProjects().catch(() => null) : null;
  if (!apiClient.isPaired()) {
    // What is known of the end before does not explain this one.
    runtimeStore.update((s) => (s.revokedInfo === formerEnd ? { ...s, revokedInfo: null } : s));
    openEnded();
    return;
  }
  const place = readRememberedPlace();

  const firstCall = askedAtFirstCall();
  runtimeStore.update((s) => ({
    ...s,
    isInitialized: true,
    isPaired: true,
    isRevoked: false,
    revokedReason: '',
    revokedInfo: null,
    ...NO_PAIRING_FAILURE,
    firstCall,
    pairedNote: false,
    statusOwed,
    goneNotice: null,
    // The name of the pairing the browser holds: another tab may have replaced this one meanwhile.
    deviceLabel: apiClient.getLabel() ?? res.label,
    machineName,
    isOnboarded: onboarded,
    // An address that is none of the app's opens the page that says so, as at a reload.
    currentRoute: startRouteFor(
      requestedStart(),
      onboarded || statusOwed,
      place,
      factsOf(summary, place),
      false,
    ),
    selectedPlanId: currentAddress()?.planId ?? requested?.planId ?? null,
    selectedEpicId: requested?.epicId ?? null,
    startProjectId: requested?.projectId ?? null,
    startEntryId: requested?.entryId ?? null,
    // A browser that pairs during a drain shows the banner at once, not after the next event.
    ...lifecycleFieldsOf(status, s.drainInfo),
    isOffline: false,
  }));
  subscribeToEvents();
  void refreshReportsCount();
  void refreshDecisionsCount();
  void loadAttention();
  if (firstCall !== null) return;
  // The note is said into a region that already stands in the page: a pairing from the address
  // draws the page only now, and text that arrives with its region is not announced.
  await tick();
  runtimeStore.update((s) => ({ ...s, pairedNote: s.isPaired }));
}

/**
 * How many route applications this store has made. A call that awaits a read before it navigates
 * notes this figure first and writes only while it is unchanged, so a person who picked another
 * destination meanwhile is not moved back by the older answer.
 */
let navigationEpoch = 0;

/** @returns the number of route applications this store has made so far */
export function navigationEpochOf(): number {
  return navigationEpoch;
}

/**
 * How many navigations this store has begun. A call that awaits a read before it navigates takes
 * this figure first: the later of two calls wins, whichever answer arrives first.
 */
let navigationIntent = 0;

/** @returns the intent figure a navigation begins at */
function beginNavigation(): number {
  navigationIntent += 1;
  return navigationIntent;
}

/**
 * Records that the store adopted a route it did not begin — the browser's own back or forward.
 *
 * It is a route application like any other, so a call that waits on a read before it navigates
 * sees it and leaves the adopted route in place.
 */
function noteNavigationAdopted(): void {
  navigationEpoch += 1;
}

/**
 * The project whose id a route's path carries, if any.
 *
 * The designer names the project it shows, the one project page names the selected project, and
 * every other route that carries a project id is a start.
 *
 * @param state the runtime state
 * @returns the project id, or `null` when the route carries none
 */
function projectIdOf(state: RuntimeState): string | null {
  if (state.currentRoute === 'designer') return state.designerProjectId ?? null;
  if (state.currentRoute === 'project') return state.selectedProjectId ?? null;
  return state.startProjectId ?? null;
}

/**
 * The identifiers the store carries, so a route can be written to the address bar and pushed on
 * the caller's stack without collecting them at every call site.
 *
 * @param state the runtime state
 * @returns the identifiers of the route it holds
 */
export function routeParamsOf(state: RuntimeState): RouteParams {
  return {
    projectId: projectIdOf(state) ?? undefined,
    entryId: state.startEntryId ?? undefined,
    planId: state.selectedPlanId ?? undefined,
    epicId: state.selectedEpicId ?? undefined,
    taskId: state.selectedTaskId ?? undefined,
    decisionId: state.selectedDecisionId ?? undefined,
    reportId: state.selectedReportId ?? undefined,
    // A project's onboarding run keeps its own id in the address, so a reload lands on the same run
    // instead of the bare route that asks for a checkout. A run opened by its project has no run id
    // of its own, so the project it was opened for is the id the address carries (PLAN-182 L3-7).
    onboardingId:
      state.currentRoute === 'project-onboarding'
        ? (state.selectedOnboardingId ?? state.selectedProjectId ?? undefined)
        : undefined,
    // The designer's unit and level are its query identifiers beside its project.
    unit: state.currentRoute === 'designer' ? (state.designerUnitId ?? undefined) : undefined,
    level: state.currentRoute === 'designer' ? (state.designerLevel ?? undefined) : undefined,
  };
}

/**
 * Applies a route and its identifiers to the store.
 *
 * @param route the route to show
 * @param params the identifiers it names
 */
function applyRoute(route: AppRoute, params: RouteParams): void {
  navigationEpoch += 1;
  runtimeStore.update((s) => ({
    ...s,
    currentRoute: route,
    goneNotice: null,
    // A tab belongs to the object it was chosen on: a route reached by a push starts without one,
    // so a project never inherits the tab a settings page was left at, and the settings open on
    // their first tab whatever tab a plan was left at.
    objectTab: null,
    // An object opened in place belongs to the address it was opened from: a push to another
    // route never carries it, so the next view cannot show the previous caller's decision.
    openObject: null,
    // A file and a node belong to the plan they were selected in: another plan's Changes tab never
    // opens with the previous plan's file.
    changeFile: null,
    phaseNode: null,
    ...(route === 'start'
      ? {
          startProjectId: params.projectId ?? s.startProjectId ?? null,
          startEntryId: params.entryId ?? null,
          // The kind a push names (`pushRoute`); an address shown again keeps the kind in force.
          ...(params.startKind ? { startKind: params.startKind } : {}),
        }
      : {}),
    // The plan and the task: a task is a level of its own and carries the plan with it.
    ...(route === 'plan' || route === 'task'
      ? {
          selectedPlanId: params.planId ?? s.selectedPlanId ?? null,
          selectedTaskId: params.taskId ?? null,
        }
      : {}),
    ...(route === 'epic' || route === 'decomposition'
      ? { selectedEpicId: params.epicId ?? s.selectedEpicId ?? null }
      : {}),
    // A visit to the reports list clears the plan whose completion report was shown, so it does
    // not outlive the detail.
    ...(route === 'reports' ? { selectedReportDetailPlanId: null } : {}),
    // The decisions route focuses the decision a match opened, if one was named.
    ...(route === 'decisions' || route === 'decision'
      ? { selectedDecisionId: params.decisionId ?? null }
      : {}),
    // One report's own address names the report; the list clears it.
    ...(route === 'report' ? { selectedReportId: params.reportId ?? null } : {}),
    ...(route === 'reports' ? { selectedReportId: null } : {}),
    // The explorer focuses the project a caller named; a plain visit starts from the list.
    ...(route === 'projects' || route === 'project'
      ? { selectedProjectId: params.projectId ?? null }
      : {}),
    // The designer carries the project, unit and level it was opened for; a plain visit clears them.
    ...(route === 'designer'
      ? {
          designerProjectId: params.projectId ?? null,
          designerUnitId: params.unit ?? null,
          designerLevel: params.level ?? null,
        }
      : {}),
  }));
}

/**
 * The address the store holds: the route and its identifiers, and the query fields the address
 * carries for the object it shows.
 *
 * @param state the runtime state
 * @returns the address to write
 */
export function addressOfState(state: RuntimeState): Address {
  return {
    route: state.currentRoute,
    ...routeParamsOf(state),
    // Running work's scope is the lens's own query key, not a path id.
    ...(state.currentRoute === 'overview' && state.lensProject
      ? { project: state.lensProject }
      : {}),
    ...(state.lensMode ? { mode: state.lensMode } : {}),
    ...(state.lensGroup ? { group: state.lensGroup } : {}),
    ...(state.lensFollow ? { follow: true } : {}),
    ...(state.objectTab ? { tab: state.objectTab as Address['tab'] } : {}),
    ...(state.openObject ? { open: state.openObject as Address['open'] } : {}),
    ...(state.phaseNode ? { node: state.phaseNode } : {}),
    ...(state.changeFile ? { file: state.changeFile } : {}),
    ...(state.chatOpen ? { chat: true } : {}),
    ...(state.chatTurn ? { turn: state.chatTurn } : {}),
    // The start page's lens belongs to the start page's address alone.
    ...(state.currentRoute === 'inbox' && state.lens ? { lens: state.lens } : {}),
  };
}

/**
 * Moves to a route and writes the address it names.
 *
 * The writer decides whether the change pushes or replaces: a change of depth or of lens pushes, a
 * sibling in the same column replaces. The addresses do not tell every sibling: a project's column
 * lists its epics beside the plans of no epic, and a plan reads there like the child of the epic
 * beside it. A caller that knows says so with `how`.
 *
 * @param route the route to show
 * @param params the identifiers it names, e.g. a plan's id
 * @param how the intent of a caller that knows it; left out, the two addresses decide
 */
export function pushRoute(route: AppRoute, params: RouteParams = {}, how?: WriteIntent): void {
  // A mounted form with unsaved changes asks first; on Leave the change is repeated. The openers
  // that write more than this push ask at their own head, so nothing of theirs happens before.
  if (!passesLeaveGuards(() => pushRoute(route, params, how))) return;
  pushRouteNow(route, params, how);
}

/**
 * Moves to a route without asking a changed form: the last step of an act that asked where it
 * started and went on after a wait, when the confirmed leave is no longer being repeated.
 *
 * @param route the route to show
 * @param params the identifiers it names
 * @param how the intent of a caller that knows it
 */
function pushRouteNow(route: AppRoute, params: RouteParams = {}, how?: WriteIntent): void {
  applyRoute(route, pushedParams(route, params));
  const next = addressOfState(get(runtimeStore));
  const intent = how ?? intentFor(currentAddress(), next);
  // A change of depth or of lens replaces what the content shows: the focus goes to its heading
  // instead of falling to the page (`navigation.adoc#keys`). A sibling keeps the focus on its row,
  // unless the row left the page with what the change replaced (an epic's row that opens a plan).
  if (writeAddress(next, intent)) {
    void focusOpenedHeading(intent === 'push' ? {} : { onlyIfLost: true });
  }
}

/**
 * Shows a route and writes its path to the address bar.
 *
 * @param route the route to show
 * @param start the identifiers it names
 */
export function navigateTo(route: AppRoute, start: RouteParams = {}): void {
  pushRoute(route, start);
}

/**
 * Shows the designer for a project, unit and level, replacing the address by default.
 *
 * The local selector and a refused route change both converge on what the designer actually shows.
 * Replacing rather than pushing means Back does not walk through refused route changes. Opening a
 * called unit passes `push` so the browser's Back returns to the calling unit.
 *
 * @param projectId the project the designer shows, or `null` for machine scope
 * @param unitId the workflow unit to open, or `null` when none is open
 * @param level the route level to open the unit at, or `null` when the unit opens at its level in force
 * @param intent whether the address write pushes or replaces
 */
export function replaceDesignerRoute(
  projectId: string | null,
  unitId: string | null,
  level: DesignerLevel | null,
  intent: WriteIntent = 'replace',
): void {
  runtimeStore.update((s) => ({
    ...s,
    designerProjectId: projectId,
    designerUnitId: unitId,
    designerLevel: level,
  }));
  writeAddress(
    {
      route: 'designer',
      projectId: projectId ?? undefined,
      unit: unitId ?? undefined,
      level: level ?? undefined,
    },
    intent,
  );
}

/**
 * Shows the designer for a project and keeps the address bar on it without a history entry.
 *
 * The project it already holds keeps its unit and level, so a project selector change does not
 * silently drop the open unit before the new scope's units load.
 *
 * @param projectId the project the designer shows, or `null` for machine scope
 */
export function replaceDesignerProject(projectId: string | null): void {
  const state = get(runtimeStore);
  replaceDesignerRoute(
    projectId,
    state.designerUnitId ?? null,
    state.designerLevel ?? null,
    'replace',
  );
}

/**
 * Takes the route the address bar names; an address that is none of the app's is the page that says
 * so, and stays in the bar.
 *
 * The whole address is read: the selection, the lens's mode and grouping, the tab, the object
 * opened in place, the node, the file and the chat, so a reload and the browser's back return the
 * view exactly as it was.
 *
 * @returns the route taken, or `null` when the path names none
 */
export function adoptRouteFromLocation(): AppRoute | null {
  const match = matchPath(window.location.pathname);
  if (!match) {
    runtimeStore.update((s) => ({ ...s, currentRoute: 'nowhere', goneNotice: null }));
    noteNavigationAdopted();
  } else {
    const address = currentAddress();
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: match.route,
      goneNotice: null,
      // The reports route keeps its plan in the query, so a reload or the browser's back
      // between two reports opens the one the address names.
      selectedReportDetailPlanId:
        match.route === 'reports'
          ? (new URLSearchParams(window.location.search).get('plan') ??
            address?.legacyReportPlanId ??
            null)
          : null,
      // One report's own address names the report; the view resolves its plan from the report.
      selectedReportId: match.reportId ?? null,
      // The decisions route focuses the decision its query or its path names, the same way.
      selectedDecisionId:
        match.decisionId ??
        (match.route === 'decisions'
          ? new URLSearchParams(window.location.search).get('decision')
          : null),
      // The designer keeps the project, unit and level it was opened for the same way.
      ...(match.route === 'designer'
        ? {
            designerProjectId: new URLSearchParams(window.location.search).get('project'),
            designerUnitId: new URLSearchParams(window.location.search).get('unit'),
            designerLevel: address?.level ?? null,
          }
        : { designerProjectId: null, designerUnitId: null, designerLevel: null }),
      selectedOnboardingId:
        match.route === 'project-onboarding'
          ? (match.onboardingId ?? s.selectedOnboardingId ?? null)
          : null,
      selectedPlanId: match.planId ?? s.selectedPlanId ?? null,
      selectedEpicId: match.epicId ?? s.selectedEpicId ?? null,
      selectedTaskId: match.taskId ?? null,
      // The one project page names its project; Running work's scope and the explorer's old
      // `?project=` name the same selection.
      selectedProjectId:
        match.projectId ??
        address?.project ??
        (match.route === 'projects'
          ? new URLSearchParams(window.location.search).get('project')
          : null),
      startProjectId: match.projectId ?? s.startProjectId ?? null,
      startEntryId: match.entryId ?? s.startEntryId ?? null,
      lensMode: address?.mode ?? null,
      lensGroup: address?.group ?? null,
      lensFollow: address?.follow ?? false,
      lensProject: address?.project ?? null,
      lens: address?.lens ?? null,
      objectTab: address?.tab ?? null,
      openObject: address?.open ?? null,
      phaseNode: address?.node ?? null,
      changeFile: address?.file ?? null,
      chatOpen: address?.chat ?? false,
      chatTurn: address?.turn ?? null,
    }));
    // The store adopted a route the browser's own back or forward named: a navigation that was
    // awaiting a read while this happened must see it, so a later return to the same address is
    // not mistaken for no movement at all.
    noteNavigationAdopted();
  }
  return match?.route ?? null;
}

/**
 * How many onboarding reads and steps this page has STARTED, and how many the screen has applied.
 *
 * The order that matters is the order the requests were asked, not the order their answers land: a
 * load asked before a step is older than that step even when its answer arrives later, so the step's
 * newer state is not dropped by a stale read (PLAN-66 residue, D3).
 */
let onboardingRequestSeq = 0;
let onboardingAppliedSeq = 0;
/** The request whose refusal is on screen, so an older answer never clears it. */
let onboardingRefusalSeq = 0;

/** How many steps of this browser are under way: a read asked meanwhile reports their own move. */
let ownOnboardingSteps = 0;

/**
 * Where a reported state comes from: this browser's own step (`own`), a read while the setup is
 * open (`read`), or the read that opens the setup (`opening`).
 */
type OnboardingOrigin = 'own' | 'read' | 'opening';

/**
 * @param state a state the runtime reported
 * @returns whether the state waits for the operator's answer, as its operator envelope says
 */
function isOperatorWait(state: OnboardingState | null | undefined): boolean {
  return state?.operator?.state?.kind === 'operator_wait';
}

/**
 * Whether the line *Answered elsewhere* stands beside a reported state.
 *
 * @param previous the state on screen until now
 * @param next the state the runtime reported
 * @param origin where the report comes from
 * @param shown whether the line stands already
 * @returns whether the line stands from now on
 */
function movedElsewhere(
  previous: OnboardingState | null | undefined,
  next: OnboardingState,
  origin: OnboardingOrigin,
  shown: boolean,
): boolean {
  if (origin !== 'read') return false;
  // The same wait read again changes nothing; a new one replaced a wait nobody answered here. The
  // line that stands stays while the server moves on by itself: only this browser's next step, or
  // the read that opens the setup, takes it away.
  if (previous?.state !== next.state) return shown || isOperatorWait(previous);
  // One state asks for several providers in turn (`providers.credentials`, `providers.failed`):
  // the same id that now names another provider was answered too.
  return shown || (isOperatorWait(previous) && providerAskedOf(previous) !== providerAskedOf(next));
}

/**
 * @param state a state the runtime reported
 * @returns the provider the state asks about, or an empty string where it names none
 */
function providerAskedOf(state: OnboardingState | null | undefined): string {
  const provider = (state as Record<string, unknown> | null | undefined)?.provider_id;
  return typeof provider === 'string' ? provider : '';
}

/** @returns the sequence number of the request that is starting now */
function beginOnboardingRequest(): number {
  onboardingRequestSeq += 1;
  return onboardingRequestSeq;
}

/**
 * @param state the state the runtime reported
 * @param seq the sequence number the request that carried it was asked under
 * @param origin where the report comes from
 * @returns whether the state was applied: a request older than one already applied is dropped
 */
function applyOnboardingState(
  state: OnboardingState,
  seq: number,
  origin: OnboardingOrigin = 'own',
): boolean {
  if (seq < onboardingAppliedSeq) return false;
  onboardingAppliedSeq = seq;
  const activeStep = stepOfState(state.state);
  const completed =
    typeof state.completed_steps === 'number' ? state.completed_steps : Math.max(0, activeStep - 1);
  // A state the runtime reported supersedes the refusal of an act that led here — but only when it
  // was asked after that act, so an older read cannot wipe a newer refusal.
  const clearsRefusal = seq >= onboardingRefusalSeq;
  if (clearsRefusal) onboardingRefusalSeq = 0;
  runtimeStore.update((s) => ({
    ...s,
    onboarding: state,
    currentState: state as unknown as StateRepresentation,
    activeStep,
    completedSteps: completed,
    onboardingRefusal: clearsRefusal ? null : s.onboardingRefusal,
    onboardingMoved: movedElsewhere(s.onboarding, state, origin, s.onboardingMoved ?? false),
    // A step opened from the result stays one until the runtime leaves the steps.
    onboardingChange:
      s.onboardingChange === true && activeStep >= 1 && activeStep <= MACHINE_STEP_COUNT,
    // The runtime serves the settings frame only to an onboarded machine: its own status says so
    // for a `settings.*` state, so the settings view may draw as soon as the state arrives.
    isOnboarded:
      state.state === 'onboard.completed' || (state.state?.startsWith('settings.') ?? false)
        ? true
        : s.isOnboarded,
  }));
  return true;
}

/**
 * The steps the runtime reports as done, 1-based, for the step bar.
 *
 * @param completedSteps the number of the last step the runtime reports as done (`completed_steps`)
 * @returns the step numbers, in order
 */
export function completedStepNumbers(completedSteps: number): number[] {
  const numbers: number[] = [];
  for (let step = 1; step <= Math.min(completedSteps, MACHINE_STEP_COUNT); step++) {
    // A step nothing serves was passed, never recorded: it has no summary to list or to open.
    if (!UNSERVED_STEPS.has(step)) numbers.push(step);
  }
  return numbers;
}

/**
 * Reads the state of the machine's setup.
 *
 * @param options `opening` for the read that opens the setup: what moved while it was not open is
 *   no answer given elsewhere
 * @returns the state, or `null` when it could not be read
 */
export async function loadOnboardingState(
  options: { opening?: boolean } = {},
): Promise<OnboardingState | null> {
  if (!apiClient.isPaired()) return null;
  const seq = beginOnboardingRequest();
  // A read asked while this browser's own step is under way reports that step's move.
  const duringOwnStep = ownOnboardingSteps > 0;
  try {
    const state = await apiClient.getOnboardingState();
    applyOnboardingState(state, seq, readOrigin(options.opening === true, duringOwnStep));
    return state;
  } catch {
    return null;
  }
}

/**
 * @param opening whether the read opens the setup
 * @param duringOwnStep whether a step of this browser was under way when the read was asked
 * @returns where the read's report comes from
 */
function readOrigin(opening: boolean, duringOwnStep: boolean): OnboardingOrigin {
  if (opening) return 'opening';
  return duringOwnStep ? 'own' : 'read';
}

/**
 * The refusals that say the state moved under the step: it was made against an older revision, or
 * it names an act the state the runtime stands in does not offer. The state is read again then.
 */
const STATE_MOVED_CODES: ReadonlySet<string> = new Set(['conflict', 'act_not_available']);

/**
 * Takes one onboarding step and applies the state it answers.
 *
 * A state the runtime reported while the step was in flight is newer than the step's own answer
 * when it was asked after that step; the newer request wins, whichever answer lands first.
 *
 * @param link the link the step names
 * @param body what the step records
 * @returns whether the runtime took the step; `false` for a step it refused
 */
export async function stepOnboarding(
  link: string,
  body: Record<string, unknown> = {},
): Promise<boolean> {
  const seq = beginOnboardingRequest();
  ownOnboardingSteps += 1;
  const changes =
    link.startsWith(CHANGE_LINK) && get(runtimeStore).onboarding?.state === AUTO_RESULT_STATE;
  // The implicit link `step_out` requires a reason; the client sends its own fixed text and never
  // asks the person for one.
  const taken =
    link === STEP_OUT_LINK && body.reason === undefined
      ? { ...body, reason: translate(get(currentLocale), STEP_OUT_REASON_KEY) }
      : body;
  try {
    const next = await apiClient.stepOnboarding(link, taken);
    // Marked before the state is applied, which keeps the mark only for a state of a step.
    if (changes) runtimeStore.update((s) => ({ ...s, onboardingChange: true }));
    applyOnboardingState(next, seq);
    return true;
  } catch (err) {
    // A refused step leaves the state as it is; the refusal is shown, so the operator sees why the
    // act did nothing instead of a screen that silently ignores the click. A newer outcome that
    // already landed supersedes this refusal; an older one does not.
    if (seq < onboardingAppliedSeq) return false;
    const refusedAt = STATE_MOVED_CODES.has(errorCodeOf(err) ?? '')
      ? await rereadOnboardingState()
      : seq;
    if (refusedAt >= onboardingAppliedSeq) {
      onboardingRefusalSeq = refusedAt;
      const fallback = get(t)('onboard.error.step_refused');
      runtimeStore.update((s) => ({
        ...s,
        onboardingRefusal: actFailureReason(err, fallback),
      }));
    }
    return false;
  } finally {
    ownOnboardingSteps -= 1;
  }
}

/**
 * Reads the state again after a step the state had moved under (`conflict`, `act_not_available`): the screen
 * would otherwise keep what the runtime no longer asks, and every further answer would be refused.
 * A read that fails leaves the state as it is; the refusal is shown either way.
 *
 * @returns the sequence number the read was asked under, which the refusal is noted for
 */
async function rereadOnboardingState(): Promise<number> {
  const seq = beginOnboardingRequest();
  try {
    // The step was made against a state that had moved: somebody else answered it.
    applyOnboardingState(await apiClient.getOnboardingState(), seq, 'read');
  } catch {
    // The refusal the caller shows says what to do.
  }
  return seq;
}

/** A caught value as the reason a wrapper shows: its code's sentence without its own full stop. */
function errorMessage(err: unknown): string {
  return actFailureReason(err, '');
}

/**
 * The outcome of storing a rotated or replaced token.
 */
export interface StoreCredentialResult {
  /** `true` when the secret was stored. */
  ok: boolean;
  /** The reason a store failed, for the message; empty when it succeeded. */
  cause: string;
  /** `true` when the secret was stored but its kind could not be recorded. */
  kindFailed: boolean;
  /** `true` when the secret was stored but the settings could not be read back. */
  refreshFailed: boolean;
}

/**
 * Records the token of a credential, either rotated in place or replaced by a new entry.
 *
 * @param key the credential key, e.g. `github`
 * @param secret the new secret; it is written once and never read back
 * @param kind the kind of a replaced entry, or `null` to keep the recorded kind
 * @returns what happened, so the screen can name it
 */
export async function storeCredential(
  key: string,
  secret: string,
  kind: string | null = null,
): Promise<StoreCredentialResult> {
  const revision = get(runtimeStore).machineSettings?.revision ?? 0;
  try {
    await apiClient.setCredential(key, secret);
  } catch (err) {
    return { ok: false, cause: errorMessage(err), kindFailed: false, refreshFailed: false };
  }
  // The secret is stored; a kind change that fails does not undo it.
  if (kind) {
    let applied = false;
    try {
      const result = await apiClient.updateMachineSetting(`credential:${key}`, kind, revision);
      applied = Boolean(result?.applied);
    } catch {
      applied = false;
    }
    const refreshed = await loadMachineSettings();
    return { ok: true, cause: '', kindFailed: !applied, refreshFailed: refreshed === null };
  }
  const refreshed = await loadMachineSettings();
  return { ok: true, cause: '', kindFailed: false, refreshFailed: refreshed === null };
}

/**
 * Starts the automatic run of the machine's setup and applies the state it answers. The start is
 * a step of this browser: a read asked while it is under way reports its own move, and a refused
 * start is said on screen (`onboardingRefusal`).
 */
export async function startOnboardingAuto(): Promise<void> {
  ownOnboardingSteps += 1;
  const seq = beginOnboardingRequest();
  try {
    const next = await apiClient.startOnboardingAuto();
    applyOnboardingState(next, seq);
  } catch (err) {
    // A refused automatic run leaves the state as it is and says why, as a refused step does. A
    // newer outcome that already landed supersedes this refusal.
    if (seq < onboardingAppliedSeq) return;
    onboardingRefusalSeq = seq;
    const fallback = get(t)('onboard.error.step_refused');
    runtimeStore.update((s) => ({ ...s, onboardingRefusal: actFailureReason(err, fallback) }));
  } finally {
    ownOnboardingSteps -= 1;
  }
}

/**
 * Reads the machine's settings into the store, and lets a failed read reach its caller.
 *
 * A page that shows the settings has to tell a read that failed from a machine that has nothing
 * recorded, so this read does not turn its failure into an empty answer.
 *
 * @returns the record the runtime holds
 */
export async function readMachineSettings(): Promise<MachineSettingsRecord> {
  const settings = await apiClient.getMachineSettings();
  runtimeStore.update((s) => ({ ...s, machineSettings: settings }));
  // The speech role follows the remembered consents: a withdrawn one takes its method out of use,
  // so every read of the settings reads the role again. The settings do not wait for it: the role
  // is a second read, and one that stalls must not hold back what was read already.
  void loadMachineSpeech();
  return settings;
}

export async function loadMachineSettings(): Promise<MachineSettingsRecord | null> {
  if (!apiClient.isPaired()) return null;
  try {
    return await readMachineSettings();
  } catch {
    return null;
  }
}

/**
 * Reads the settings another device changed. The change may have withdrawn a method of the speech
 * role, so the role is read again also where the read of the settings fails.
 */
async function readChangedMachineSettings(): Promise<void> {
  if ((await loadMachineSettings()) === null && speechRoleIsAsked()) {
    await loadMachineSpeech();
  }
}

/** The count of the speech role's reads, so that an answer a later read overtook is dropped. */
let speechReads = 0;

/** The number of the latest read of the speech role while it has no answer, else 0. */
let speechReadUnderWay = 0;

/** @returns whether a page of this session uses the speech role, held or still to be read */
function speechRoleIsAsked(): boolean {
  return get(runtimeStore).machineSpeech !== undefined || speechReads > 0;
}

/**
 * Forgets the speech role with the pairing it was read over: the next one may allow other methods.
 * The answer of a read still under way is dropped.
 */
function forgetMachineSpeech(): void {
  speechReads += 1;
  forgetProjectMethods();
  runtimeStore.update((s) => ({ ...s, machineSpeech: undefined }));
}

/**
 * Reads the speech role of the machine's answer into the store. A read that fails leaves the role
 * the store holds: the settings stay readable without it. Only the answer of the latest read is
 * taken, so an older one that arrives late never puts back what a withdrawal took out.
 */
async function loadMachineSpeech(): Promise<void> {
  const read = ++speechReads;
  speechReadUnderWay = read;
  try {
    const speech = await apiClient.getMachineSpeech();
    if (read !== speechReads) return;
    runtimeStore.update((s) => ({ ...s, machineSpeech: speech }));
  } catch {
    // The role stays as it was read last.
  } finally {
    if (speechReadUnderWay === read) speechReadUnderWay = 0;
  }
}

/**
 * Reads the speech role for a page with a field that can be dictated into, unless the store holds
 * it or a read is under way. The events keep it up to date from then on.
 */
export async function ensureMachineSpeech(): Promise<void> {
  // A read whose answer will be dropped does not count as one under way.
  const isRead = speechReadUnderWay > 0 && speechReadUnderWay === speechReads;
  if (get(runtimeStore).machineSpeech || isRead || !apiClient.isPaired()) return;
  await loadMachineSpeech();
}

/** The method each consent of the speech role lets send what is dictated. */
const METHOD_OF_SPEECH_CONSENT: Readonly<Record<string, string>> = {
  transcribe_browser: 'browser',
  transcribe_provider: 'provider',
};

/**
 * Takes the method of a withdrawn speech consent out of use in the role the store holds, before
 * the role is read again: the withdrawal is committed, and a read that then fails must not leave
 * the method listed as in use. The consent to look for a local model has no such method: a model
 * checked once stays usable.
 *
 * @param kind the kind of the withdrawn consent
 */
function markSpeechConsentWithdrawn(kind: string): void {
  const withdrawn = METHOD_OF_SPEECH_CONSENT[kind];
  if (!withdrawn) return;
  // A read under way may have been answered before the withdrawal: its answer is dropped.
  speechReads += 1;
  runtimeStore.update((s) =>
    s.machineSpeech
      ? {
          ...s,
          machineSpeech: {
            ...s.machineSpeech,
            methods: s.machineSpeech.methods.map((method) =>
              method.method === withdrawn && method.allowed
                ? { ...method, available: false, reason: 'consent_missing' as const }
                : method,
            ),
          },
        }
      : s,
  );
}

/**
 * The result of writing one machine setting, with the wire code of a refusal the store read.
 *
 * The client's own result type stays the wire shape; a refusal is the store's finding, because only
 * the store catches the throw and reads its code.
 */
export interface MachineSettingsWriteResult extends MachineSettingsUpdateResult {
  /** The wire code of a refusal the client read, when the runtime answered with one. */
  errorCode?: string;
}

export async function updateMachineSetting(
  key: string,
  value: string | null,
  revision?: number,
): Promise<MachineSettingsWriteResult> {
  // The caller may name the revision its edit was aimed at, so a refresh between the read and the
  // write cannot turn another client's change into an overwrite.
  const target = revision ?? get(runtimeStore).machineSettings?.revision ?? 0;
  try {
    const result = await apiClient.updateMachineSetting(key, value, target);
    await loadMachineSettings();
    return result;
  } catch (err: unknown) {
    // A refusal keeps its wire code, so the page can name the rule the value missed instead of
    // showing the generic failure. Nothing was applied.
    return { applied: false, conflict: false, revision: target, errorCode: errorCodeOf(err) };
  }
}

/**
 * Withdraws one remembered consent, the record of that id: a kind is remembered once per project,
 * and the other projects keep theirs.
 *
 * @param consentId the id the runtime names the record by
 * @param kind the kind of the record, for what the app holds about a speech method
 * @returns whether the runtime withdrew it
 */
export async function withdrawConsent(consentId: string, kind: string): Promise<boolean> {
  try {
    await apiClient.withdrawConsent(consentId);
    markSpeechConsentWithdrawn(kind);
    await loadMachineSettings();
    return true;
  } catch (err: unknown) {
    // A 404 means the record is already gone (another client withdrew it): the withdrawal is
    // achieved, so the settings are read again and their current list is shown.
    if ((err as { status?: number } | null)?.status === 404) {
      markSpeechConsentWithdrawn(kind);
      await loadMachineSettings();
      return true;
    }
    return false;
  }
}

/**
 * Opens a plan, or a task of it.
 *
 * @param planId the plan
 * @param taskId the task to open in it, if one
 * @param how `replace` from a row that stands beside the open object in one column; left out, the
 *   addresses decide (`pushRoute`)
 */
export function openPlanView(planId: string, taskId?: string | null, how?: WriteIntent): void {
  if (!passesLeaveGuards(() => openPlanView(planId, taskId, how))) return;
  runtimeStore.update((s) => ({
    ...s,
    selectedPlanEnded: null,
    // A fresh open starts on the part the process is at then: only a tab return writes the memory
    // back (`plan-view-interaction.adoc#defaults`).
    rememberedNode: null,
  }));
  // The plan the operator selected is the object the remembered place keeps.
  writeRememberedPlace({ ...readRememberedPlace(), planId, epicId: null });
  // A task is a level of its own and takes the path; a plan without a task keeps the plan path.
  if (taskId) {
    pushRoute('task', { planId, taskId }, how);
    return;
  }
  pushRoute('plan', { planId }, how);
}

/**
 * Opens a task of the open plan as the next level: the plan becomes a list column and the task its
 * object column (`plan-view-interaction.adoc#layout`).
 *
 * A task is a level, so the change pushes. Selecting it ends the follow mode and the node a part
 * selected earlier, together with the view's memory of that node: the task's address names no
 * `node=` and no `tab=` of the plan (`plan-view-interaction.adoc#addresses`).
 *
 * @param planId the plan the task belongs to
 * @param taskId the task to open
 */
export function openTaskLevel(planId: string, taskId: string): void {
  if (!passesLeaveGuards(() => openTaskLevel(planId, taskId))) return;
  runtimeStore.update((s) => ({
    ...s,
    phaseNode: null,
    rememberedNode: null,
    lensFollow: false,
  }));
  pushRoute('task', { planId, taskId });
}

/**
 * Returns from a task to its plan: the plan is the object column again with its tabs (a push, so
 * the history's back re-opens the task). A node a caller names is selected on that plan, so the
 * plan's address carries it (`plan-view-interaction.adoc#addresses`).
 *
 * @param planId the plan to show
 * @param nodeId the part to select on the plan, or nothing to keep its default
 */
export function closeTaskLevel(planId: string, nodeId?: string | null): void {
  if (!passesLeaveGuards(() => closeTaskLevel(planId, nodeId))) return;
  pushRoute('plan', { planId });
  if (nodeId) {
    selectPlanNode(nodeId);
  }
}

/**
 * Opens an ended plan's view with how it ended, so the head can say so.
 *
 * @param info the ended plan as Ended Work named it
 */
export function openEndedPlanView(info: EndedPlanInfo): void {
  if (!passesLeaveGuards(() => openEndedPlanView(info))) return;
  runtimeStore.update((s) => ({ ...s, selectedPlanEnded: info }));
  pushRoute('plan', { planId: info.plan_id });
}

/**
 * Opens an epic.
 *
 * @param epicId the epic
 * @param how `replace` from a row that stands beside the open object in one column; left out, the
 *   addresses decide (`pushRoute`)
 */
export function openEpicView(epicId: string, how?: WriteIntent): void {
  if (!passesLeaveGuards(() => openEpicView(epicId, how))) return;
  writeRememberedPlace({ ...readRememberedPlace(), epicId, planId: null });
  pushRoute('epic', { epicId }, how);
}

/**
 * Selects a tab of the object column, and writes it into the address by a replace.
 *
 * A tab is not a level: switching it leaves the history where it is, so Back leaves the object
 * rather than walking through its tabs (`navigation.adoc#url`). The store follows the address, so
 * the tab survives a reload of the same object.
 *
 * @param tab the tab to show
 */
export function selectObjectTab(tab: ObjectTab): void {
  const current = currentAddress();
  // The return to Process restores the remembered node in the store as well as in the address:
  // the layout re-writes the address from the store on every update, so a node only in the
  // address would be erased again when a push had cleared `phaseNode`. Another tab clears the
  // node from the store for the same reason in the other direction: a node left in the store
  // would be written back into the address of Intent or Changes, which name no node
  // (`plan-view-interaction.adoc#addresses`); `rememberedNode` keeps it for the return to Process.
  const rememberedNode = tab === 'process' && current ? rememberedNodeOf(current) : null;
  let nodePatch: { phaseNode?: string | null } = {};
  if (tab !== 'process') {
    nodePatch = { phaseNode: null };
  } else if (rememberedNode) {
    nodePatch = { phaseNode: rememberedNode };
  }
  runtimeStore.update((s) => ({ ...s, objectTab: tab, ...nodePatch }));
  if (!current) {
    return;
  }
  const next = switchTab(current, tab);
  // The Changes tab writes the file it shows, so a return to it carries `file=` in the address
  // rather than only in the view's memory (`plan-view-interaction.adoc#addresses`).
  if (tab === 'changes') {
    const remembered = get(runtimeStore).changeFile;
    if (remembered) next.file = remembered;
  }
  // The Process tab writes the node it shows back the same way, so a return to it carries `node=`.
  if (rememberedNode) {
    next.node = rememberedNode;
  }
  writeAddress(next, 'replace');
}

/**
 * Shows or hides the chat column and writes `?chat=open` (with optional `turn=`) by replacing the
 * current history entry.
 *
 * @param open whether the chat column is shown
 * @param turnId optional turn id to focus while the chat is open
 */
export function setChatOpen(open: boolean, turnId: string | null = null): void {
  runtimeStore.update((s) => ({
    ...s,
    chatOpen: open,
    chatTurn: open ? (turnId ?? s.chatTurn ?? null) : null,
  }));
  const current = currentAddress();
  if (!current) {
    return;
  }
  writeAddress(addressOfState(get(runtimeStore)), 'replace');
}

/**
 * Sets or clears `?turn=` in the address bar without pushing a history entry.
 *
 * @param turnId the turn id to focus, or `null` to clear it
 */
export function setChatTurn(turnId: string | null): void {
  runtimeStore.update((s) => ({
    ...s,
    chatTurn: s.chatOpen ? turnId : null,
  }));
  const current = currentAddress();
  if (!current) {
    return;
  }
  writeAddress(addressOfState(get(runtimeStore)), 'replace');
}

/**
 * @param address the address of the open object
 * @returns the node remembered for the plan the address names, or `null` for another object
 */
function rememberedNodeOf(address: Address): string | null {
  const remembered = get(runtimeStore).rememberedNode;
  if (!remembered || address.route !== 'plan' || address.planId !== remembered.planId) {
    return null;
  }
  return remembered.nodeId;
}

/**
 * @param nodes the process tree
 * @param nodeId the node's own id
 * @param parentPath the already resolved path of the parent level, or `''` for the root level
 * @returns the ids from the plan's first level down to that node, joined by `/`, or `null` when the
 *   tree does not show it
 */
function nodePathIn(nodes: ProcessNode[], nodeId: string, parentPath = ''): string | null {
  for (const node of nodes) {
    // A part left out of the plan can be selected and addressed too (`plan-view-interaction.adoc`).
    // An engine's node id already carries the path of its ancestors (`phases.execute/execute.x`):
    // prepending the parent id again would duplicate it. A flat id (`execute`, `land`) still joins.
    let ownPath = node.node_id;
    if (parentPath !== '' && !node.node_id.startsWith(`${parentPath}/`)) {
      ownPath = `${parentPath}/${node.node_id}`;
    }
    if (node.node_id === nodeId) return ownPath;
    const below = nodePathIn(node.sub_nodes ?? [], nodeId, ownPath);
    if (below !== null) return below;
  }
  return null;
}

/**
 * Selects a node of the plan's process, or drops the node when a caller passes `null`, and writes
 * it into the address on the Process tab.
 *
 * A node is a selection inside the tab, so it replaces the entry rather than pushing one: Back
 * leaves the plan rather than walking through its nodes (`navigation.adoc#url`). The node is also
 * remembered for the open plan, so a return to Process from Intent or Changes writes it back.
 *
 * The address names the node by its path — the ids from the plan down, joined by `/`
 * (`navigation.adoc#addr-node`) — which the store keeps as the same value, so the layout's own
 * rewrite of the address never shortens it back to the bare id. Selecting a node also ends the
 * follow mode in the address, never only in the store.
 *
 * A node belongs to the plan, whichever level of that plan is shown: the memory is kept from the
 * task level too, where the caller pushes the plan's own address with the node it selected.
 *
 * A load whose address names a node on another tab (`tab=intent&node=…`) records the node without
 * leaving that tab: such a caller passes `keepTab`, and only the store and its memory change, so
 * the address keeps the tab it was opened on.
 *
 * @param nodeId the node's id, or `null` when nothing is selected
 * @param options `keepTab` leaves the address and its tab as they are
 */
export function selectPlanNode(nodeId: string | null, options: { keepTab?: boolean } = {}): void {
  const current = currentAddress();
  const planId =
    current?.route === 'plan' || current?.route === 'task' ? (current.planId ?? null) : null;
  const state = get(runtimeStore);
  const path =
    nodeId === null ? null : (nodePathIn(state.currentProcessTree?.nodes ?? [], nodeId) ?? nodeId);
  runtimeStore.update((s) => ({
    ...s,
    phaseNode: path,
    rememberedNode: path && planId ? { planId, nodeId: path } : null,
    // Selecting a part of the tree ends the follow mode: the selection is the operator's own
    // (`navigation.adoc#url`).
    lensFollow: nodeId ? false : s.lensFollow,
  }));
  if (current?.route !== 'plan' || options.keepTab) {
    return;
  }
  const address: Address = switchTab(current, 'process');
  // The selection is the operator's own, so the address stops following the running task even
  // where `switchTab` would have kept the key.
  delete address.follow;
  if (path) {
    address.node = path;
  }
  writeAddress(address, 'replace');
}

/**
 * Opens one file of the plan's changes, or drops the file when a caller passes `null`, and writes
 * the file into the address beside the tab.
 *
 * A file is a selection inside the tab, so it replaces the entry rather than pushing one: Back
 * leaves the plan rather than walking through the files of its change (`navigation.adoc#url`).
 *
 * @param path the file's path, or `null` to show the list alone
 */
export function selectPlanChangeFile(path: string | null): void {
  runtimeStore.update((s) => ({ ...s, changeFile: path }));
  const current = currentAddress();
  if (current === null) {
    return;
  }
  if (current.route !== 'plan') {
    return;
  }
  const address: Address = switchTab(current, 'changes');
  if (path) {
    address.file = path;
  }
  writeAddress(address, 'replace');
}

/**
 * Opens a plan's completion report in one step, on the reports route.
 *
 * @param planId the plan whose completion report to show
 */
export function openCompletionReport(planId: string): void {
  if (!passesLeaveGuards(() => openCompletionReport(planId))) return;
  // The act knows the plan, not the report's id: the report's own address is written once the view
  // has resolved that id from the report record. The store keeps the plan across the push, which
  // a plain visit to the list clears.
  pushRoute('reports');
  runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: planId }));
}

/**
 * Opens the project explorer at one project, its detail one step away.
 *
 * @param projectId the project to show
 */
export function openProjectInExplorer(projectId: string): void {
  pushRoute('project', { projectId });
}

export function openEpicDecomposition(epicId: string, projectId?: string): void {
  if (!passesLeaveGuards(() => openEpicDecomposition(epicId, projectId))) return;
  if (projectId) {
    runtimeStore.update((s) => ({ ...s, selectedProjectId: projectId }));
  }
  pushRoute('decomposition', { epicId });
}

/**
 * Opens the project onboarding route, at the run the explorer selected.
 *
 * @param onboardingId the being-added run's onboarding id or checkout path; `null` for a new run
 * @param projectId the project, once the run has reached its enrolment
 */
export function openProjectOnboarding(
  onboardingId: string | null = null,
  projectId: string | null = null,
): void {
  if (!passesLeaveGuards(() => openProjectOnboarding(onboardingId, projectId))) return;
  runtimeStore.update((s) => ({
    ...s,
    selectedOnboardingId: onboardingId,
    selectedProjectId: projectId,
  }));
  // The address names the run from the selection (`routeParamsOf`), so one write carries it.
  pushRoute('project-onboarding');
}

/** The state that shows what the automatic run decided, each step open to a change. */
const AUTO_RESULT_STATE = 'auto.result';

/** The start of the id of the link that opens one step of the automatic run's result again. */
const CHANGE_LINK = 'change:';

/** The id of the link that leads from another state of the machine to the settings' own. */
const SETTINGS_LINK = 'settings';

/** The id of the implicit link that leaves a later run without recording anything. */
const STEP_OUT_LINK = 'step_out';

/** The catalogue key of the fixed reason a step out carries, because the link requires one. */
const STEP_OUT_REASON_KEY = 'onboard.step_out.reason';

/**
 * @param state a state of the machine's setup
 * @param aspect the aspect, as the settings record or the link names it
 * @returns the id of the link the state offers to run the aspect again, or `null`
 */
function reconfigureLinkOf(state: OnboardingState, aspect: string): string | null {
  const offered = state.links ?? {};
  const id = reconfigureNamesOf(aspect)
    .map((name) => `reconfigure:${name}`)
    .find((link) => Object.hasOwn(offered, link));
  return id ?? null;
}

/**
 * Takes one link of the machine's setup for {@link openMachineAspect}.
 *
 * @param link the link's id
 * @returns `state`: the state the runtime stands in afterwards, or `null` when it is the one it
 *   stood in before; `answered`: whether the runtime took the link, and did not refuse it
 */
async function takeSetupLink(
  link: string,
): Promise<{ state: OnboardingState | null; answered: boolean }> {
  const before = get(runtimeStore).onboarding?.state;
  // A refusal of this link is told from one that stood before it.
  runtimeStore.update((s) => (s.onboardingRefusal ? { ...s, onboardingRefusal: null } : s));
  await stepOnboarding(link, {});
  const after = get(runtimeStore);
  const state = after.onboarding && after.onboarding.state !== before ? after.onboarding : null;
  return { state, answered: !after.onboardingRefusal };
}

/** The most links one `Change` takes: out of a later run, to the settings, into the aspect. */
const MOST_SETUP_LINKS = 5;

/**
 * The link that leads from a state towards the settings' own state, where the aspect's link is
 * offered, and that decides nothing: `settings` where the state offers it, and the implicit
 * `step_out` of another aspect's later run. No other link is ever taken for the person: a consent
 * is not answered, a stored token not confirmed, a withdrawal not kept (`machine-settings.adoc`,
 * The Aspects).
 *
 * @param state a state of the machine's setup
 * @returns the link's id, or `null` when the state offers no such way
 */
function wayToSettingsOf(state: OnboardingState): string | null {
  const offered = state.links ?? {};
  if (Object.hasOwn(offered, SETTINGS_LINK)) return SETTINGS_LINK;
  return Object.hasOwn(offered, STEP_OUT_LINK) ? STEP_OUT_LINK : null;
}

/**
 * @param state a state of the machine's setup
 * @returns whether the runtime is at work in it and waits for nobody, as its operator envelope says
 */
function isAtWork(state: OnboardingState): boolean {
  const kind = state.operator?.state?.kind;
  return kind === 'working' || kind === 'job';
}

/** How a `Change` ended: the later run opened, the runtime is at work, or no way led there. */
type AspectRun = 'opened' | 'working' | 'closed';

/**
 * Brings the runtime to the later run of one aspect: the aspect's link is sent where the state
 * offers it, and the state it answers says whether the run opened; a state that leads to the
 * settings by itself (`settings`) is left that way; a state of the aspect's own family on a machine
 * that is set up is its later run already, and nothing is sent; and out of another aspect's later
 * run its implicit `step_out` is taken ({@link wayToSettingsOf}; the terminal's rule,
 * `AspectRunSource`). A state that offers none of them stays as it is.
 *
 * @param aspect the aspect
 * @returns how the `Change` ended
 */
async function runAspectAgain(aspect: string): Promise<AspectRun> {
  let state = await loadOnboardingState({ opening: true });
  let taken = 0;
  while (state) {
    const next = await nextTowardsAspect(state, aspect, taken < MOST_SETUP_LINKS);
    if (typeof next === 'string') return next;
    state = next;
    taken += 1;
  }
  return 'closed';
}

/**
 * One move of {@link runAspectAgain}.
 *
 * @param state the state the runtime stands in
 * @param aspect the aspect
 * @param mayTake whether one more link may be taken
 * @returns how the `Change` ended, or the state to go on from (`null` when the link changed nothing)
 */
async function nextTowardsAspect(
  state: OnboardingState,
  aspect: string,
  mayTake: boolean,
): Promise<AspectRun | OnboardingState | null> {
  const current = get(runtimeStore);
  // A change opened from the automatic run's result is a later run too, although the machine is
  // not set up before the result is accepted.
  const onboarded = current.isOnboarded || current.onboardingChange === true;
  const own = reconfigureLinkOf(state, aspect);
  const leads = own === null && Object.hasOwn(state.links ?? {}, SETTINGS_LINK);
  const servesTheAspect = (candidate: OnboardingState | null | undefined): boolean =>
    candidate !== null &&
    candidate !== undefined &&
    servesLaterRun(candidate) &&
    candidate.aspect === familyOfAspect(aspect);
  // A state of the family that offers the settings is a status after a run, or a consent on the
  // way into one: the aspect is asked for from the settings, which answer its first state.
  if (
    own === null &&
    !leads &&
    (isLaterRunOf(onboarded, state.state, aspect) || servesTheAspect(state))
  ) {
    return 'opened';
  }
  const link = own ?? wayToSettingsOf(state);
  if (link === null) return isAtWork(state) ? 'working' : 'closed';
  if (!mayTake) return 'closed';
  const step = await takeSetupLink(link);
  // The aspect's own link, taken by the runtime, is judged by the state it answered and never
  // sent again; a refused one goes on from the state the runtime moved to meanwhile.
  if (own === null || !step.answered) return step.state;
  // The state the store holds now, not the one this step answered: a read that another client's
  // move answered meanwhile may have replaced it, and the page shows that one.
  const standsIn = get(runtimeStore).onboarding;
  return isLaterRunAnsweredFor(onboarded, standsIn?.state, aspect) || servesTheAspect(standsIn)
    ? 'opened'
    : 'closed';
}

/** The `Change` under way, so that a second one neither sends a link twice nor crosses the first. */
let aspectOpening: { aspect: string; opened: Promise<boolean> } | null = null;

/**
 * Runs one aspect of the machine's setup again, for a `Change` of the machine settings: the link
 * `reconfigure:<aspect>` the settings offer is sent, and the onboarding's route shows the state the
 * runtime answers (`machine-settings.adoc`, The Aspects). The address names no step: the later run
 * is the runtime's state, so a reload shows it again.
 *
 * Where the step cannot be opened — no state offers the link or a way to it that decides nothing,
 * the runtime refuses it, is at work or cannot be read — the onboarding's route says so and offers
 * to try again (`onboardingUnopened`, `onboardingUnopenedWorking`).
 *
 * While one `Change` is under way the store names its aspect (`onboardingOpening`), so the
 * settings show which one runs and why the others wait. A second one of the same aspect is that
 * one; one of another aspect is refused. A person who left the page the `Change` started on stays
 * where they went, and nothing of the `Change` is left on screen.
 *
 * @param aspect the aspect, as the settings record names it (`aspects[].aspect`) or as the link
 *   does (`reconfigure:<aspect>`)
 * @returns whether the runtime stands in the aspect's later run
 */
export async function openMachineAspect(aspect: string): Promise<boolean> {
  // A changed form asks before the runtime is stepped: staying leaves the runtime where it stands.
  if (!passesLeaveGuards(() => void openMachineAspect(aspect))) return false;
  // Made again after Leave, the forms that were asked stay changed until the page goes.
  return openMachineAspectAsked(aspect, leaveIsRepeated());
}

/**
 * {@link openMachineAspect} for a caller that asked the changed forms itself (`passesLeaveGuards`), so
 * that what it shows while the step is opened also holds for the act made again after Leave.
 *
 * @param aspect the aspect, as {@link openMachineAspect} takes it
 * @param left whether changed forms the person gave up are still on the page: the route then opens
 *   without asking them again. A view that puts its forms back on Leave leaves it out, so a form
 *   changed while the runtime answers is asked before the page goes.
 * @returns whether the aspect's later run opened
 */
export function openMachineAspectAsked(aspect: string, left = false): Promise<boolean> {
  if (aspectOpening !== null) {
    return aspectOpening.aspect === aspect ? aspectOpening.opened : Promise.resolve(false);
  }
  runtimeStore.update((s) => ({ ...s, onboardingOpening: aspect }));
  const opened = openAspectFrom(aspect, {
    route: get(runtimeStore).currentRoute,
    tab: get(runtimeStore).objectTab,
    epoch: navigationEpochOf(),
    left,
  }).finally(() => {
    aspectOpening = null;
    runtimeStore.update((s) => ({ ...s, onboardingOpening: null }));
  });
  aspectOpening = { aspect, opened };
  return opened;
}

/**
 * @param aspect the aspect
 * @param startedOn the visit the `Change` was asked on: its route and tab, the count of route
 *   changes then, so that a person who left the page and came back to it counts as gone too, and
 *   whether the person gave up the page's changed forms for it (`left`)
 * @returns whether the runtime stands in the aspect's later run
 */
async function openAspectFrom(
  aspect: string,
  startedOn: { route: AppRoute; tab: string | null | undefined; epoch: number; left: boolean },
): Promise<boolean> {
  const run = await runAspectAgain(aspect);
  const opened = run === 'opened';
  // The page says that the step did not open; the refusal's own line would say it twice. A
  // refusal on the way to a step that did open is no longer true of what the page shows, and one
  // of a `Change` the person left belongs to no page.
  runtimeStore.update((s) => (s.onboardingRefusal ? { ...s, onboardingRefusal: null } : s));
  const now = get(runtimeStore);
  const stayed =
    now.currentRoute === startedOn.route &&
    now.objectTab === startedOn.tab &&
    navigationEpochOf() === startedOn.epoch &&
    // A question on screen is the person deciding where to go: the step opens nothing under it.
    !leaveQuestionStands();
  if (stayed) {
    runtimeStore.update((s) => ({
      ...s,
      onboardingUnopened: opened ? null : aspect,
      onboardingUnopenedWorking: run === 'working',
      // A `Change` made on the onboarding's own route (a step that did not open, tried again)
      // keeps the tab the first one started on.
      onboardingReturnTab:
        startedOn.route === 'settings' ? (startedOn.tab ?? null) : (s.onboardingReturnTab ?? null),
    }));
    // Forms the person gave up where the act started are not asked again; a form that was changed
    // while the runtime answered is asked now, before the page goes.
    if (startedOn.left) pushRouteNow('onboarding');
    else pushRoute('onboarding');
  }
  return opened;
}
