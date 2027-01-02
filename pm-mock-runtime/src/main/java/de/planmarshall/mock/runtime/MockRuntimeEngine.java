/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


import org.jspecify.annotations.Nullable;

import de.cuioss.tools.logging.CuiLogger;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.changes.PlanChangeCapturedEvent;
import de.planmarshall.api.changes.PlanChangeFile;
import de.planmarshall.api.changes.PlanChangesAnswer;
import de.planmarshall.api.changes.PlanChangesCaptured;
import de.planmarshall.api.changes.PlanChangesNotCaptured;
import de.planmarshall.api.changes.PlanChangesUnavailable;
import de.planmarshall.api.chat.ChatOrigin;
import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatScopeKind;
import de.planmarshall.api.chat.ChatSubject;
import de.planmarshall.api.chat.ChatSubjectKind;
import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.chat.ProposalKind;
import de.planmarshall.api.chat.QueuedRevision;
import de.planmarshall.api.control.ActionAvailability;
import de.planmarshall.api.control.ArchiveCheck;
import de.planmarshall.api.control.DecompositionCheck;
import de.planmarshall.api.control.DecompositionPlan;
import de.planmarshall.api.control.DecompositionResource;
import de.planmarshall.api.control.DecompositionWorkstream;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.control.EpicWaitReason;
import de.planmarshall.api.control.HoldChangedEvent;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.HoldResolutionRequest;
import de.planmarshall.api.control.HoldResolutionResult;
import de.planmarshall.api.control.PlanAction;
import de.planmarshall.api.control.PlanActionRequest;
import de.planmarshall.api.control.PlanSettingsRecord;
import de.planmarshall.api.control.PlanSettingsUpdateRequest;
import de.planmarshall.api.control.PlanSettingsUpdateResult;
import de.planmarshall.api.control.PlanSettingsValue;
import de.planmarshall.api.control.ReviewDisposition;
import de.planmarshall.api.control.ReviewItemResource;
import de.planmarshall.api.control.ReviewResource;
import de.planmarshall.api.control.WorkActions;
import de.planmarshall.api.control.WorkRow;
import de.planmarshall.api.decision.DecisionAnswerRequest;
import de.planmarshall.api.decision.DecisionEnvelope;
import de.planmarshall.api.decision.DecisionInterpretation;
import de.planmarshall.api.decision.DecisionRoutes;
import de.planmarshall.api.decision.DecisionScope;
import de.planmarshall.api.decision.InterpretationType;
import de.planmarshall.api.decomposition.CheckSeverity;
import de.planmarshall.api.decomposition.DecompositionCheckFinding;
import de.planmarshall.api.decomposition.DecompositionCommitResult;
import de.planmarshall.api.decomposition.DecompositionInstructRequest;
import de.planmarshall.api.decomposition.DecompositionState;
import de.planmarshall.api.decomposition.DecompositionValidator;
import de.planmarshall.api.decomposition.EpicDecomposition;
import de.planmarshall.api.decomposition.InstructAction;
import de.planmarshall.api.decomposition.StagedPlanRecord;
import de.planmarshall.api.decomposition.WorkstreamRecord;
import de.planmarshall.api.designer.UnitPlacingResult;
import de.planmarshall.api.designer.WorkflowUnit;
import de.planmarshall.api.designer.WorkflowValidationRequest;
import de.planmarshall.api.entry.DeviceListResource;
import de.planmarshall.api.entry.DevicePairedEvent;
import de.planmarshall.api.entry.DeviceRenamedEvent;
import de.planmarshall.api.entry.DeviceRevokedEvent;
import de.planmarshall.api.entry.ListenerChangedEvent;
import de.planmarshall.api.entry.ListenerKind;
import de.planmarshall.api.entry.ListenerResource;
import de.planmarshall.api.entry.ListenerState;
import de.planmarshall.api.entry.PairedDeviceResource;
import de.planmarshall.api.entry.PairingCode;
import de.planmarshall.api.entry.PairingRedemptionResponse;
import de.planmarshall.api.entry.PairingRequest;
import de.planmarshall.api.entry.PairingResource;
import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.entry.RuntimeEntryResource;
import de.planmarshall.api.entry.WebCredentialResource;
import de.planmarshall.api.event.EventEnvelope;
import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventScope;
import de.planmarshall.api.event.EventScopeKind;
import de.planmarshall.api.event.StreamClosedEvent;
import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.intent.EpicIntentResource;
import de.planmarshall.api.intent.OutlineResource;
import de.planmarshall.api.intent.PlanIntentResource;
import de.planmarshall.api.interaction.OperatorLink;
import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.interaction.OperatorText;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.ConsentRecord;
import de.planmarshall.api.onboarding.DocumentsMode;
import de.planmarshall.api.onboarding.MachineOnboardingState;
import de.planmarshall.api.onboarding.MachineSettingsUpdateRequest;
import de.planmarshall.api.onboarding.MachineSettingsUpdateResult;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.onboarding.PlanDefaults;
import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.ActivityChangedEvent;
import de.planmarshall.api.overview.ChangeSize;
import de.planmarshall.api.overview.DiskState;
import de.planmarshall.api.overview.FindKind;
import de.planmarshall.api.overview.FindMatch;
import de.planmarshall.api.overview.FindPage;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.PlanWaitChangedEvent;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.api.process.EpicProcess;
import de.planmarshall.api.process.EpicProcessPlan;
import de.planmarshall.api.process.ProcessTokens;
import de.planmarshall.api.project.BeingAddedProject;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.FavouritesUpdateRequest;
import de.planmarshall.api.project.ProjectChangedEvent;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.project.ProjectReadiness;
import de.planmarshall.api.project.ProjectReleaseResult;
import de.planmarshall.api.project.ReleaseWaitStatus;
import de.planmarshall.api.report.ChangeMapRecord;
import de.planmarshall.api.report.DecisionRecord;
import de.planmarshall.api.report.DeliverableSummary;
import de.planmarshall.api.report.OwnCallRecord;
import de.planmarshall.api.report.PlanCompletionReport;
import de.planmarshall.api.report.ReadReportsRequest;
import de.planmarshall.api.report.ReadReportsResponse;
import de.planmarshall.api.report.ReplanningRecord;
import de.planmarshall.api.report.ReportFrom;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportKind;
import de.planmarshall.api.report.ReportReadEvent;
import de.planmarshall.api.report.ReportSentEvent;
import de.planmarshall.api.report.ReportUnreadEvent;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.api.report.TokenBreakdownItem;
import de.planmarshall.api.report.TokenComponentRecord;
import de.planmarshall.api.report.TokenUsageRecord;
import de.planmarshall.api.report.TokenWasteRecord;
import de.planmarshall.api.report.UnreadReportsResponse;
import de.planmarshall.api.resource.AcceptEditRequest;
import de.planmarshall.api.resource.AcceptEditResult;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.CredentialStatusResource;
import de.planmarshall.api.resource.EnrolRequest;
import de.planmarshall.api.resource.EnrolResult;
import de.planmarshall.api.resource.StoreDigestComparison;
import de.planmarshall.api.resource.UnenrolResult;
import de.planmarshall.api.source.git.ChangedFile;
import de.planmarshall.api.source.git.LocalChangesCaptureRequest;
import de.planmarshall.api.source.git.LocalChangesCaptureResult;
import de.planmarshall.api.source.git.LocalChangesPreview;
import de.planmarshall.api.source.git.PrAdoptRequest;
import de.planmarshall.api.source.git.PrAdoptResult;
import de.planmarshall.api.source.git.PullRequestObservation;
import de.planmarshall.api.source.git.RateLimitStatus;
import de.planmarshall.api.source.git.ScreeningOutcome;
import de.planmarshall.api.source.git.SourceLane;
import de.planmarshall.api.source.lesson.LessonClaimRequest;
import de.planmarshall.api.source.lesson.LessonClaimResult;
import de.planmarshall.api.source.lesson.LessonPremiseCheckResult;
import de.planmarshall.api.source.lesson.LessonPremiseEvidence;
import de.planmarshall.api.source.lesson.LessonReleaseResult;
import de.planmarshall.api.source.lesson.LessonRetirementNotice;
import de.planmarshall.api.source.lesson.PremiseEvidenceKind;
import de.planmarshall.api.source.lesson.UnclaimedLessonSummary;
import de.planmarshall.api.speech.SpeechMethod;
import de.planmarshall.api.speech.SpeechRole;
import de.planmarshall.api.start.ConfinedRoot;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryOpenRequest;
import de.planmarshall.api.start.EntryResource;
import de.planmarshall.api.start.IntakeDraft;
import de.planmarshall.api.start.PlanStartResult;
import de.planmarshall.api.start.RecipeParameter;
import de.planmarshall.api.start.RecipeRef;
import de.planmarshall.api.start.SourceInput;
import de.planmarshall.api.start.StartEpicRequest;
import de.planmarshall.api.start.StartPlanRequest;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.api.system.CleanupDecidedEvent;
import de.planmarshall.api.system.CleanupDurations;
import de.planmarshall.api.system.CleanupItemEntry;
import de.planmarshall.api.system.CleanupJob;
import de.planmarshall.api.system.CleanupJobState;
import de.planmarshall.api.system.CleanupKeptItem;
import de.planmarshall.api.system.CleanupProjectItem;
import de.planmarshall.api.system.CleanupResidue;
import de.planmarshall.api.system.CleanupSummary;
import de.planmarshall.api.system.ModelMetric;
import de.planmarshall.api.system.RuntimeDrainingEvent;
import de.planmarshall.api.system.RuntimeLifecycleState;
import de.planmarshall.api.system.RuntimeMetrics;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.api.system.SystemWindow;
import de.planmarshall.api.system.WorkMetrics;
import de.planmarshall.api.system.WorkerMetric;
import de.planmarshall.api.system.WorkerState;
import de.planmarshall.api.web.PairedDevice;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.http.MockCatalogueRoutes;
import de.planmarshall.mock.http.MockConfigRoutes;
import de.planmarshall.mock.http.MockEventStream;
import de.planmarshall.mock.http.MockHttpRequest;
import de.planmarshall.mock.http.MockHttpResponse;
import de.planmarshall.mock.junit5.MockRuntimeLogMessages;
import de.planmarshall.mock.scenario.CatalogueMembers;
import de.planmarshall.mock.scenario.LinkDefinition;
import de.planmarshall.mock.scenario.PlanWaits;
import de.planmarshall.mock.scenario.RouteDefinition;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.ScenarioRegistry;
import de.planmarshall.mock.scenario.ScenarioValidationException;
import de.planmarshall.mock.scenario.StateDefinition;

/**
 * The core state machine and request dispatcher for the mock runtime.
 */
// S6539: one dispatcher answers every route of the mock, so it names the wire types of all of them.
@SuppressWarnings({"java:S1075", "java:S6539"})
public final class MockRuntimeEngine implements AutoCloseable, ChatFacts {

    private static final CuiLogger LOGGER = new CuiLogger(MockRuntimeEngine.class);
    private static final String SETTINGS_PATH = "/settings";
    private static final String SCOPE_KEY = "scope";

    private static final String PATH_RELEASE = "/release";
    private static final String KEY_ERROR = "error";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_STATE = "state";
    private static final String KEY_SCENARIO = "scenario";

    /* The wire and fixture spellings the engine compares against are named once here, each keeping its exact spelling. */
    private static final String KEY_TASK_ID = "task_id";
    private static final String PATH_PROJECT_ONBOARDINGS = "/api/v1/project-onboardings";
    private static final String PATH_SYSTEM = "/api/v1/system";
    private static final String PATH_WEB = "/api/v1/web";
    private static final String SEGMENT_DECISIONS_ROOT = "/decisions";
    private static final String PATH_CONTROL_EPICS = "facts.runtime.control.epics.";
    private static final String LESSON_OLD_STORE_FILE = "src/main/java/de/planmarshall/store/OldStore.java";
    private static final String MESSAGE_NO_LESSON = "No lesson carries that id in ";
    private static final String MESSAGE_NO_DECOMPOSITION = "No decomposition for epic: ";
    private static final String WORKSTREAM_FIRST = "WS-1";
    private static final String WORKSTREAM_NEW_WORK = "New work";
    private static final String CONST_PM_API = "pm-api";
    private static final String CONST_PM_RELAY = "pm-relay";
    private static final String CONST_RELAY_DOCS = "relay-docs";
    private static final String ACTION_CHAT = "chat";
    private static final String ROLE_PLANNER = "planner";
    private static final String ROLE_IMPLEMENTER = "implementer";
    private static final String ROLE_REVIEWER = "reviewer";
    private static final String MODEL_CODEX_GPT_5 = "codex:gpt-5";
    private static final String MODEL_CLAUDE_OPUS_45 = "claude:opus-4.5";
    private static final String MODEL_CLAUDE_SONNET_45 = "claude:sonnet-4.5";
    private static final String QUERY_PROJECT_PREFIX = "project=";
    private static final String KEY_DEVICE = "device";
    private static final String KEY_DRAINING_BY = "draining_by";
    private static final String KEY_CAN_WITHDRAW = "can_withdraw";
    private static final String KEY_JSONRPC = "jsonrpc";
    private static final String LINK_DELETE = "delete";
    private static final String LINK_REMIND = "remind";
    private static final String LINK_IGNORE = "ignore";
    private static final String RUNTIME_VERSION = "0.10.0";
    private static final String LIFECYCLE_UPGRADING = "upgrading";
    private static final String KEY_KEPT_COUNT = "kept_count";
    private static final String KEY_JOB_ID = "job_id";
    private static final String EVENT_CLEANUP_DECIDED = "cleanup.decided";

    /** The cleanup item kinds the delete counts report separately. */
    private static final String CLEANUP_KIND_PLAN = "plan";
    private static final String CLEANUP_KIND_EPIC = "epic";

    /** The default sweep coordinates every cleanup fixture carries. */
    private static final String SWEEP_TODAY = "today 03:00";
    private static final String SWEEP_TOMORROW = "tomorrow 03:00";

    /** The member the cleanup resources report the freed size under. */
    private static final String FIELD_FREED_BYTES = "freed_bytes";

    /** The fixture member the cleanup residues are read from. */
    private static final String FIXTURE_RESIDUE = "residue";

    /** The fixture member the items kept for good are read from. */
    private static final String FIXTURE_KEPT = "kept";

    /** The fixture members the cleanup job and its sweep durations are read from. */
    private static final String FIXTURE_JOB = "job";
    private static final String FIXTURE_DURATIONS = "durations";

    /** The prefix that names a fixture member inside the operator facts, for failure messages. */
    private static final String PATH_FACTS = "facts.";
    private static final String KEY_STATUS = "status";
    /** The event a drain re-emits as its list shrinks. */
    private static final String EVENT_RUNTIME_DRAINING = "runtime.draining";
    /** What a drain still runs, by name, in the status and the live event alike. */
    private static final String KEY_REMAINING_ITEMS = "remaining_items";
    /** The number of items a drain still runs, its list's own length. */
    private static final String KEY_REMAINING_WORK_COUNT = "remaining_work_count";
    /** The drain a {@code runtime.draining} event belongs to; an event of an earlier drain is stale. */
    private static final String KEY_DRAIN_GENERATION = "drain_generation";
    private static final String KEY_LIFECYCLE_STATE = "lifecycle_state";
    /** What follows a stop: {@code exit}, the default, or {@code restart}. */
    private static final String KEY_THEN = "then";
    private static final String THEN_EXIT = "exit";
    private static final String THEN_RESTART = "restart";
    private static final String EVENT_RUNTIME_STOPPING = "runtime.stopping";
    /** The lifecycle state, and the stop's status, of a runtime that stops now. */
    private static final String LIFECYCLE_STOPPING = "stopping";
    /** The lifecycle state, and the stop's status, of a runtime that drains first. */
    private static final String LIFECYCLE_DRAINING = "draining";
    /** The outcome of a decision closed because it was withdrawn. */
    private static final String OUTCOME_WITHDRAWN = "withdrawn";
    /** The decision a withdrawn question is asked anew as. */
    private static final String DECISION_ASKED_ANEW = "Q-009";
    private static final String KEY_REVISION = "revision";
    private static final String KEY_LOOPBACK = "loopback";
    private static final String KEY_DEVICE_ID = "device_id";
    private static final String KEY_LABEL = "label";
    private static final String KEY_PAIRED_BY = "paired_by";
    private static final String KEY_MOCK_DEVICE_1 = "mock-device-1";
    private static final String PATH_DEVICES = "/api/v1/web/devices";
    private static final String PATH_DEVICES_SLASH = "/api/v1/web/devices/";
    private static final String METHOD_DELETE = "DELETE";
    /** The withdrawal of the operator's stop, as the request key of an operator link. */
    private static final String WITHDRAW_STOP = METHOD_DELETE + " /api/v1/operator/runtime/stop";
    private static final String EVENT_STREAM_CLOSED = "stream.closed";
    private static final String KEY_REASON = "reason";
    private static final String CONST_FIX_RELAY = "fix-relay";
    private static final String CONST_RELAY_HARDENING = "relay-hardening";
    private static final String CONST_PM_MCP_CLIENTS = "pm-mcp-clients";
    private static final String CONST_OUTCOME = "outcome";
    private static final String CONST_TIME_11_20 = "2026-10-16T11:20:00Z";
    private static final String CONST_RELAY_TOKEN_STORE = "relay-token-store";
    private static final String CONST_TIME_11_21 = "2026-10-16T11:21:00Z";
    private static final String CONST_RELAY_AUTH_V2 = "relay-auth-v2";
    private static final String CONST_DOCS_TYPO = "docs-typo";
    private static final String CONST_PM_MCP_CORE = "pm-mcp-core";
    private static final String PATH_REPORTS_PREFIX = "/api/v1/reports/";
    private static final String KEY_TERMINAL = "terminal";
    private static final String KEY_COUNT = "count";
    private static final String CONST_PLAN_MARSHALL = "plan-marshall";
    private static final String STEP_IDENTITY = "Identity";
    private static final String SUFFIX_ABANDON = "/abandon";
    private static final String PATH_ENTRIES_PREFIX = "/api/v1/entries/";
    private static final String SEGMENT_EVENTS = "/events";
    private static final String SEGMENT_LINKS = "/links/";
    private static final String ACTION_ACCEPT = "accept-edit";
    private static final String ACTION_REBASELINE = "rebaseline";
    private static final String ACTION_RETRY_NOW = "retry_now";
    private static final String ACTION_RECYCLE_WORKER = "recycle_worker";
    private static final String ACTION_PAUSE = "pause";
    private static final String ACTION_ABANDON = "abandon";
    private static final String ACTION_COMMON_FILES = "common_files";
    private static final String ACTION_ARCHIVE = "archive";
    private static final String ACTION_START = "start";
    private static final String ACTION_CANCEL = "cancel";
    private static final String ACTION_NEXT = "next";
    private static final String ACTION_AUTO = "auto";
    private static final Set<String> PLAN_CONTROL_ACTIONS = Set.of(
            PlanAction.PAUSE.value(), PlanAction.START.value(),
            PlanAction.CANCEL.value(), PlanAction.ABANDON.value());
    private static final Set<String> EPIC_FLAT_ACTIONS = Set.of(ACTION_AUTO, ACTION_CANCEL);
    private static final String ACTION_RETRY = "retry";
    private static final String ACTION_ABORT = "abort";
    private static final String ACTION_OBSERVE_NOW = "observe_now";
    private static final String ACTION_CANCEL_RUN = "cancel_run";
    private static final String KEY_OBSERVED_CHANGES = "observed_changes";
    private static final String PATH_OBSERVED_CHANGES = "facts.runtime.control.observed_changes";
    private static final String SEGMENT_PROJECT_ENTRIES = "/entries";
    private static final String SEGMENT_PROJECT_FILES = "/files";
    private static final String PATH_EPICS = "/api/v1/epics";
    private static final String PATH_IDENTITY_MARK = "/api/v1/identity-mark";
    private static final String PATH_IDENTITY_PROPOSAL = PATH_IDENTITY_MARK + "/proposal";
    private static final String SEGMENT_MARK = "/mark";
    /** The reads that name a project or an epic for display, so a chosen mark is written into them. */
    private static final List<Pattern> MARKED_READS = List.of(
            Pattern.compile("/api/v1/(explorer|find|machine/needs-operator|system/cleanup)"),
            Pattern.compile("/api/v1/projects(/[^/]+(/ended)?)?"),
            Pattern.compile("/api/v1/epics(/[^/]+(/process)?)?"),
            Pattern.compile("/api/v1/plans/[^/]+/process"),
            Pattern.compile("/api/v1/(reports|decisions)(/[^/]+)?"));
    private static final String MESSAGE_MARK_UNUSABLE =
            "A mark needs two letters and a known colour, and a glyph only from the set";
    private static final String PROJECT_ROUTE_PREFIX = ScenarioLoader.PROJECT_ROUTE_PREFIX;
    private static final String SEGMENT_ENDED = ScenarioLoader.SEGMENT_ENDED;
    private static final String KEY_ITEMS = "items";
    private static final String KEY_NEEDS_OPERATOR = "needs_operator";
    private static final String REBASE_ONTO_MAIN = "Rebase onto main";
    private static final String DECISION_REBASE = "rebase";
    private static final String KEY_PLANS = "plans";
    private static final String KEY_EPICS = "epics";
    /** What the subject of a plan's decision begins with. */
    private static final String SUBJECT_PLAN = "plan ";
    private static final String KEY_ID = "id";
    private static final String KEY_KIND = "kind";
    private static final String KEY_PROVIDER = "provider";
    private static final String KEY_PROVIDER_ID = "provider_id";
    private static final String KEY_PROVIDERS = "providers";
    private static final String PROVIDER_NAME_GITHUB = "GitHub";
    private static final String PROVIDER_NAME_SONAR = "SonarCloud";
    private static final String CONST_SONAR = "sonar";
    private static final String KEY_TOKEN_STORED = "token_stored";
    private static final String STATE_PROVIDERS_SELECT = "providers.select";
    private static final String STATE_PROVIDERS_CREDENTIALS = "providers.credentials";
    private static final String KEY_EXPIRES_IN_DAYS = "expires_in_days";
    private static final String KEY_EXPIRED = "expired";
    private static final String PATH_PLANS = "/api/v1/plans";
    private static final String KEY_PROJECT = "project";
    private static final String KEY_EPIC_TITLE = "epic_title";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_PULL_REQUEST = "pull_request_number";
    private static final String ERR_PROJECT_NOT_ENROLLED = "project_not_enrolled";
    private static final String ERR_SCOPE_NOT_FOUND = "scope_not_found";
    private static final String ERR_TARGET_NOT_FOUND = "target_not_found";
    private static final String KEY_PROJECT_ID = "project_id";
    private static final String KEY_NODE_ID = "node_id";
    private static final String KEY_LEVEL = "level";
    private static final String KEY_PROJECT_IDS = "project_ids";
    private static final String KEY_DELETED = "deleted";
    private static final String KEY_TITLE = "title";
    private static final String KEY_LOCK_SINCE = "since";
    private static final String KEY_PHASE = "phase";
    private static final String KEY_ACTIVITY = "activity";
    private static final String PHASE_EXECUTE = "execute";
    private static final String KEY_EVENT = "event";
    private static final String KEY_AUTO_START = "auto_start";
    private static final String PATH_CONTROL_CHATS = "facts.runtime.control.chats";
    private static final String KEY_PILOT = "pilot";
    /** The build environment a run was captured with (`captured_at`, `source`, `variables`). */
    private static final String KEY_CAPTURED_AT = "captured_at";
    private static final String KEY_SOURCE = "source";
    private static final String KEY_VARIABLES = "variables";
    private static final String SOURCE_TERMINAL = "terminal";
    private static final String KEY_READY = "ready";
    private static final String KEY_REMEMBER = "remember";
    private static final String KEY_ASPECTS = "aspects";
    /** The member of an aspect that carries the figures and names its value is written from. */
    private static final String KEY_ASPECT_VALUES = "values";
    private static final String KEY_ASPECT_ACTS = "acts";
    private static final String STATE_SETTINGS_CHOOSE = "settings.choose";
    private static final String ACT_STEWARD = "steward";
    private static final String LINK_RECONFIGURE_STEWARD = "reconfigure:" + ACT_STEWARD;

    /**
     * The mark of a scenario state that is a later run's version of a state of the catalogue: the
     * scenario keys it {@code <state id>@later…}, and the mock serves it under the catalogue's id
     * alone, because the catalogue has no state of a later run's own: {@code reconfigure:<aspect>}
     * calls the aspect's sub-workflow with {@code onboard_run: reconfigure}.
     */
    private static final String LATER_RUN_MARK = "@later";
    private static final String STATE_LANGUAGE_LATER = "language.choose" + LATER_RUN_MARK;
    private static final String STATE_STORE_CONFIRM_MOVE = "store.confirm-move" + LATER_RUN_MARK;
    private static final String STATE_STORE_MOVE = "store.move" + LATER_RUN_MARK;
    private static final String STATE_STORE_RECORD = "store.record" + LATER_RUN_MARK;
    private static final String STATE_VERIFY_PROVIDERS = "settings.verify-providers";
    private static final String STATE_PROVIDERS_VERIFIED = "providers.verified";
    private static final String LINK_VERIFY_PROVIDERS = "verify_providers";
    private static final String STORE_OS = "os";
    private static final String STATE_PROVIDERS_LATER = STATE_PROVIDERS_SELECT + LATER_RUN_MARK;
    private static final String STATE_HARNESS_CHOOSE_LATER = "harness.choose" + LATER_RUN_MARK;
    private static final String STATE_MODELS_LATER = "catalogue.select" + LATER_RUN_MARK;
    private static final String STATE_ROLES_LATER = "roles.review" + LATER_RUN_MARK;
    private static final String STATE_STORE_CHOOSE_LATER = "store.choose" + LATER_RUN_MARK;
    private static final String STATE_DEFAULTS_REVIEW_LATER = "defaults.review" + LATER_RUN_MARK;
    /** The implicit link of a later run's operator wait that returns to the settings. */
    private static final String LINK_STEP_OUT = "step_out";
    /** The most characters the reason of a {@code step_out} has: its link declares {@code text[1..2000]}. */
    private static final int STEP_OUT_REASON_LENGTH = 2000;
    /** The relation of the link a state sends its values through, as the scenario declares it. */
    private static final String REL_SUBMIT = "submit";
    private static final String KEY_VALUE_NAME = "name";
    private static final String STORE_NAME_KEYCHAIN = "macOS Keychain";
    private static final String STORE_NAME_FILES = "Files in ~/.plan-marshall-mcp/credentials/";
    private static final String CONST_GITHUB_PM_PREFIX = "https://github.com/plan-marshall/";
    private static final String CONST_TIME_10_14 = "2026-10-14T10:00:00Z";
    private static final String CONST_PROJECTS = "projects";
    private static final String PATH_PROJECTS = "/api/v1/projects";
    private static final String CONST_LEGACY_PORTAL = "legacy-portal";
    private static final String CONST_UNENROLLED = "unenrolled";
    /** How a kept item came to be kept: left out of a delete ({@code cleanup-texts.adoc#texts-kept}). */
    private static final String KEPT_EXCLUDE = "exclude";
    private static final String ACTOR_CONSOLE = "the console";
    private static final String ACTOR_WEB_APP = "the web app";
    private static final String ACTOR_IPAD_WEB_APP = "the web app (iPad)";
    private static final String KEPT_AT_2_OCT = "2 Oct";
    private static final String ITEM_TOKEN_USAGE = "token-usage";
    private static final String ITEM_RELAY_AUTH = "relay-auth";
    private static final String KIND_READ_REPORTS = "read_reports";
    private static final String KEY_ANSWER = "answer";
    private static final Set<String> DECISION_ACTS = Set.of(KEY_ANSWER, "interpret", "withdraw");
    /** How a refusal names the decision it is about, before its id. */
    private static final String DECISION_NAMED = "Decision ";
    private static final String ACTION_WAIVE = "waive";
    private static final String ACTION_DECLINE = "decline";
    private static final String ACTION_LATER = "later";
    /** The acts a waiver request is answered with: the one definition the handler and its tests read. */
    public static final Set<String> WAIVER_ACTIONS = Set.of(ACTION_WAIVE, ACTION_DECLINE, ACTION_LATER);
    /** How a kept item came to be kept: the job was ignored. */
    private static final String KEPT_IGNORE = "ignore";
    private static final String PATH_ENROL = "/api/v1/enrol";
    private static final String SEGMENT_ENROL = "/enrol";
    private static final String SEGMENT_STORES_DIGEST = "/stores/digest";
    private static final String SEGMENT_STORES_ACCEPT_EDIT = "/stores/accept-edit";
    private static final String SEGMENT_ENROLMENT_DIGEST = "/enrolment/digest";
    private static final String SEGMENT_ENROLMENT_ACCEPT_EDIT = "/enrolment/accept-edit";
    /** The state fact naming the projects whose enrolment file fails its integrity check. */
    private static final String FACT_ENROLMENT_TAMPERED = "enrolment_tampered";
    private static final long ENROLMENT_RECORDED_SIZE = 512L;
    private static final long ENROLMENT_CURRENT_SIZE = 540L;
    private static final String KEY_CURRENT_SHA256 = "current_sha256";
    private static final String KEY_STORE_PATH_QUERY = "path";
    private static final String ENROL_STORE_PATH = ".plan/marshal.json";
    private static final String ENROL_RECORDED_SHA256 =
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    private static final String ENROL_CURRENT_SHA256 =
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824";
    private static final String CONST_DECISION = "decision";
    private static final String DECISION_OPENED = EventName.DECISION_OPENED.wire();
    private static final String DECISION_ANSWERED = EventName.DECISION_ANSWERED.wire();
    private static final String DECISION_CLOSED = EventName.DECISION_CLOSED.wire();
    private static final String SETTINGS_CHANGED = EventName.SETTINGS_CHANGED.wire();
    private static final String PATH_CONNECTION_STATUS = "/api/v1/status/connection";
    private static final String PATH_STATUS = "/api/v1/status";
    private static final String PATH_LAN_LISTENER = "/api/v1/web/listeners/lan";
    private static final String PATH_CREDENTIALS = "/api/v1/credentials/";
    private static final String EVENT_DEVICE_PAIRED = "device.paired";
    private static final String EVENT_LISTENER_CHANGED = "listener.changed";
    private static final String ERR_CLI_ONLY = "cli_only";
    private static final String ERR_WEB_LISTENER_CONFLICT = "web_listener_conflict";
    private static final String FIELD_ENABLED = "enabled";
    private static final String FIELD_OVERLAP_MAX_FILES = "overlap_max_files";
    private static final String FIELD_ONBOARDED = "onboarded";
    private static final String CONST_LAN_HOST = "mbp-oliver.local";
    private static final String CONST_LAN_FINGERPRINT = "4F:1A:9C:6D:2B:88:71:03:C5:9E:44:AF:20:DB:16:E2:07";
    private static final int DEFAULT_LAN_PORT = 7421;
    private static final String KEY_LANDING = "landing";
    private static final String KEY_METHOD = "method";
    private static final String KEY_ADDRESS = "address";
    private static final String KEY_LINKS = "links";
    private static final String KEY_HREF = "href";
    private static final String KEY_PARAMS = "params";
    private static final String KEY_ASKING = "asking";
    private static final String KEY_POSTURE = "posture";
    private static final String KEY_INTERFACE = "interface";
    private static final String KEY_MODEL = "model";
    private static final String KEY_CURRENT = "current";
    private static final String KEY_VERIFY = "verify";
    /** The later run's submit link: the one that records the answer. */
    private static final String LINK_SET = "set";
    private static final String KEY_DOCUMENTS_MODE = "documents_mode";
    private static final String KEY_LANGUAGE_INTERFACE = "language_interface";
    private static final String KEY_LANGUAGE_MODEL = "language_model";
    private static final String LANGUAGE_CODE_GERMAN = "de";
    private static final String LANGUAGE_CODE_ENGLISH = "en";
    /** The model-language choice that follows the interface language. */
    private static final String LANGUAGE_CODE_SAME = "same";
    private static final String KEY_CLEANUP_DURATIONS = "cleanup_durations";
    private static final String KEY_PLAN_DEFAULTS = "plan_defaults";
    /** The epic a plan belongs to, as the plan view reads it. */
    private static final String KEY_EPIC_ID = "epic_id";
    private static final String KEY_REMIND_AFTER_DAYS = "remind_after_days";
    private static final String STATE_ONBOARD_COMPLETED = "onboard.completed";
    /** The step of a project's setup that chooses its identity, and the one that enrols it. */
    private static final int IDENTITY_STEP = 2;
    private static final int ENROLMENT_STEP = 3;
    private static final String LINK_ENROL = "enrol";
    private static final String LINK_BACK = "back";
    private static final String PROJECT_SETUP_IDENTITY = "project.identity";
    private static final String PROJECT_SETUP_COMPLETED = "project.completed";
    private static final String PROJECT_SETUP_READY_SUFFIX = " is ready";
    private static final String STATE_ONBOARD_SUMMARY = "onboard.summary";
    /** The state a finished phase node carries; a plan state of that name is read as ended too. */
    private static final String STATE_DONE = "done";
    /** The engine-only fixture data a state's operator facts carry beside its domain facts. */
    private static final String FIXTURE_RUNTIME = "runtime";
    private static final String FIXTURE_DEVICES = "devices";
    /** The remembered consents a scenario starts with beside the machine's own two. */
    private static final String FIXTURE_CONSENTS = "consents";
    private static final String KEY_GRANTED_AT = "granted_at";
    private static final String KEY_SCRIPT_COUNT = "script_count";
    private static final String FIXTURE_WEB = "web";
    private static final String FIXTURE_ONBOARD = "onboard";
    private static final String FIXTURE_SUMMARY = "summary";
    private static final String FIXTURE_LAN_CONFLICT = "lan_conflict";
    /** The runtime snapshot representation a system state shows. */
    private static final String FIXTURE_SNAPSHOT = "snapshot";
    /** The disks a system view of the state shows. */
    private static final String FIXTURE_DISKS = "disks";
    /** The state-specific route overrides a state's runtime fixture may carry ("METHOD /path"). */
    private static final String FIXTURE_ROUTES = "routes";
    /**
     * The state a case scenario's fixture is merged onto: a state declares only what differs from it,
     * and the engine applies this state's {@code facts.runtime} below the state's own.
     */
    public static final String BASE_FIXTURE_STATE = "running_work.active";
    private static final String FIXTURE_CONTROL = "control";
    private static final String KNOWS_DESCRIPTION = "chat.knows.description";
    private static final String KNOWS_TASKS = "chat.knows.tasks";
    private static final String KNOWS_PHASE = "chat.knows.phase";
    private static final String KNOWS_VERSION = "chat.knows.version";
    private static final String KNOWS_ROWS = "chat.knows.rows";
    private static final String KNOWS_ITEMS = "chat.knows.items";
    private static final String KNOWS_SOURCES = "chat.knows.sources";
    private static final String KNOWS_ARG_COUNT = "count";
    private static final String KNOWS_ARG_PHASE = "phase";
    private static final String KNOWS_ARG_VERSION = "version";
    private static final String ACTIVITY_RUNNING = "running";
    private static final String ACTIVITY_PAUSING = "pausing";
    private static final String ACTIVITY_PAUSED = "paused";
    private static final String KEY_PHASE_STATE = "phase_state";
    private static final String KEY_CURRENT_PHASE = "current_phase";
    private static final String KEY_NEW_PHASE = "new_phase";
    private static final String KEY_INSTANCE_VERSION = "instance_version";
    private static final String KEY_TOKENS_SO_FAR = "tokens_so_far";
    private static final String KEY_TASKS_TOTAL = "tasks_total";
    private static final String STATE_ENDED = "ended";
    private static final String STATE_MERGED = "merged";
    private static final String STATE_WAITING_FOR_YOU = "waiting_for_you";
    /** The row status of a plan the epic has not started yet. */
    private static final String STATUS_STAGED = "staged";
    /** The row status of a plan an epic's cancel ended with the epic. */
    private static final String STATUS_CANCELLED = "cancelled";
    private static final String STATUS_ABORTED = "aborted";
    private static final String HOLD_KIND_CONDITION = "condition";
    private static final String HOLD_KIND_INTEGRITY = "integrity_hold";
    /** When the mock reminds of a postponed cleanup again. */
    private static final String CLEANUP_REMIND_AT = "2026-10-19T03:00:00Z";
    /** The steps of the machine's onboarding, the {@code of} of its {@code progress.changed}. */
    private static final int ONBOARDING_STEPS = OnboardingAspect.FIRST_RUN_STEPS;
    private static final Map<String, Object> MACHINE_SCOPE = new EventScope(EventScopeKind.MACHINE, null, null).toMap();
    /** The status of a project onboarding the operator abandoned. */
    private static final String STATUS_ABANDONED = "abandoned";
    private static final String STATUS_SHIPPED = "shipped";
    /** The row status a row whose plan merged carries; it names shipped work, as {@code merged} does. */
    private static final String STATUS_COMPLETED = "completed";
    /** The row status of a plan whose landing failed. */
    private static final String STATUS_FAILED = "failed";
    /** The outcome a recipe reports when it found nothing to change. */
    private static final String OUTCOME_NO_CHANGE = "no change";
    /** The word `released`: a plan's outcome and a released project's readiness. */
    private static final String WORD_RELEASED = "released";
    private static final String STATUS_LANDED = "landed";
    private static final String STATUS_RETURNED = "returned";
    private static final String STATUS_HANDED_BACK = "handed back";
    private static final String STATUS_HELD = "held";
    /** The row status a plan waits in for the operator, with the spaces the queue row carries. */
    private static final String STATUS_WAITING_FOR_YOU = "waiting for you";
    /** The row statuses and outcomes that name a plan that has ended, whatever word they carry. */
    static final Set<String> TERMINAL_ROW_STATUSES = Set.of(STATUS_SHIPPED, STATUS_FAILED, STATE_MERGED,
            STATUS_COMPLETED, STATUS_LANDED, STATUS_CANCELLED, STATUS_ABANDONED, STATUS_RETURNED,
            STATUS_HANDED_BACK, OUTCOME_NO_CHANGE, WORD_RELEASED, STATUS_ABORTED);
    /** The member an epic's {@code next} answer names the plan it started with. */
    private static final String FIELD_STARTED_PLAN = "started_plan";
    /** The member an epic's {@code next} answer names the rows it could not start with. */
    private static final String FIELD_NOT_STARTED = "not_started";
    private static final String FIELD_WAIT_REASON = "wait_reason";
    private static final String FIELD_WAIT_PLAN_ID = "wait_plan_id";
    private static final String KEY_NODES = "nodes";
    private static final String KEY_SUB_NODES = "sub_nodes";
    private static final String KEY_LEAF_TASKS = "leaf_tasks";
    private static final String KEY_CHANNEL = "channel";
    private static final String CHANNEL_WEB = "web";
    private static final String CHANNEL_CLI = "cli";
    /** The member the chat registry marks its own announcements with; it never reaches the wire. */
    private static final String INTERNAL_KEY = CatalogueEvents.INTERNAL_KEY;
    /** The mock's own ordering of its plan action publications; it never reaches the wire. */
    private static final String ACTION_SEQ_KEY = "$action_seq";
    /** The body member a harness step names its chosen harnesses with. */
    private static final String KEY_CHOSEN_HARNESSES = "harnesses";
    private static final String KEY_VARIANT = "variant";
    /** The fact and body member that names the default harness. */
    private static final String KEY_DEFAULT_HARNESS = "default";
    private static final String FIXTURE_DECISIONS = "decisions";
    private static final String FIXTURE_DECOMPOSITIONS = "decompositions";
    private static final String FIXTURE_PLAN_CHANGES = "plan_changes";
    private static final String FIXTURE_CONTENTS = "contents";
    /** The member a {@code plan.change_captured} payload uses to carry the capture it announces. */
    private static final String FIELD_CAPTURE = "capture";
    /** The prefix every message about an announcement carries, so the words are spelled once. */
    private static final String ANNOUNCEMENT_OF = "the announcement of ";
    private static final String SUFFIX_PLAN_CHANGES = "/changes";
    private static final String SUFFIX_PLAN_CHANGES_FILE = "/changes/file";
    private static final String QUERY_PATH = "path";
    /** The word of a commit: the query member of the changes routes, and the act that commits a decomposition. */
    private static final String COMMIT = "commit";
    private static final String FIXTURE_COMMIT_CHANGES = "commit_changes";
    private static final String PATH_RUNTIME_FACTS = PATH_FACTS + "runtime.";
    private static final String PATH_PLAN_CHANGES = PATH_RUNTIME_FACTS + FIXTURE_PLAN_CHANGES;
    private static final String PATH_DECISIONS = PATH_RUNTIME_FACTS + FIXTURE_DECISIONS;
    private static final String PATH_PLAN_CHANGES_CONTENTS = PATH_PLAN_CHANGES + "." + FIXTURE_CONTENTS;
    private static final String FIXTURE_REPORTS = "reports";
    private static final String FIXTURE_COMPLETION_REPORTS = "completion_reports";
    private static final String PATH_COMPLETION_REPORTS = PATH_RUNTIME_FACTS + FIXTURE_COMPLETION_REPORTS;
    /** The member of a completion report and of an epic's resource that says where the time went. */
    private static final String FIXTURE_PROJECTS = "projects";
    private static final String PATH_PROJECT_PLANS = "facts.runtime.projects.plans";
    private static final String PATH_PROJECT_EPICS = "facts.runtime.projects.epics";
    private static final String FIXTURE_BEING_ADDED = "being_added";
    private static final String FIXTURE_IDENTITY_MARKS = "identity_marks";
    private static final String FIELD_VERSION = "version";
    private static final String FIELD_MACHINE = "machine";
    private static final String FIELD_LISTENER = "listener";
    private static final String FIELD_STEPS = "steps";
    private static final String FIELD_COMPLETED = "completed";
    private static final String FIELD_LAN = "lan";
    private static final String FIELD_LAN_PORT = "lan_port";
    private static final String FIELD_LAN_FINGERPRINT = "lan_fingerprint";
    private static final String STATE_SETTINGS_PREFIX = "settings.";
    private static final String ERR_LOOPBACK_ONLY = "loopback_only";
    private static final String FIELD_SCOPE_KIND = "kind";
    private static final String CONSENT_PREFIX = "consent:";
    private static final String KEY_CONSENT_ID = "consent_id";
    private static final String PATH_CONSENTS_SLASH = MachineApiPaths.CONSENTS + "/";
    /**
     * The consents of projects a state remembers beside the machine's own ({@code facts.runtime.project_consents}):
     * they are added to the list, which {@code facts.runtime.consents} replaces.
     */
    private static final String FIXTURE_PROJECT_CONSENTS = "project_consents";
    private static final String PATH_PROJECT_CONSENTS = "facts.runtime.project_consents";
    private static final String PATH_CONSENTS = "facts.runtime.consents";
    private static final String SEEDED_GRANTED_AT = "2026-10-12T09:00:00Z";
    /** The word for a consent that was remembered, in a summary and in a settings change. */
    private static final String VALUE_REMEMBERED = "remembered";
    private static final String CREDENTIAL_PREFIX = "credential:";
    private static final String CONST_CLAUDE = "claude";
    /** The provider key the mock's fixtures record a credential for. */
    private static final String CONST_GITHUB = "github";
    private static final String CONST_SONNET = "sonnet-4.5";
    private static final String PREFIX_PROJECTS = "/api/v1/projects/";
    private static final String PATH_RECIPES = "/api/v1/recipes";
    private static final String PATH_INTAKE_DRAFT = "/api/v1/intake/draft";
    private static final String SUFFIX_PLANS_START = "/plans/start";
    private static final String SUFFIX_EPICS_START = "/epics/start";
    private static final String SUFFIX_PR_OBSERVE = "/sources/pr/observe";
    private static final String SUFFIX_PR_ADOPT = "/sources/pr/adopt";
    private static final String SUFFIX_LOCAL_PREVIEW = "/sources/local-changes/preview";
    private static final String SUFFIX_LOCAL_CAPTURE = "/sources/local-changes/capture";
    private static final String SEGMENT_EPICS = "/epics/";
    private static final String PATH_DECOMPOSITION = "/decomposition";
    private static final String SUFFIX_DECOMPOSITION_CHECK = "/decomposition/check";
    private static final String SUFFIX_DECOMPOSITION_INSTRUCT = "/decomposition/instruct";
    private static final String SUFFIX_DECOMPOSITION_COMMIT = "/decomposition/commit";
    private static final String MESSAGE_PLAN_NOT_FOUND = "Plan not found: ";
    private static final String MESSAGE_CLEANUP_JOB_NOT_FOUND = "Cleanup job not found: ";
    private static final String ERR_PROJECT_NOT_READY = "project_not_ready";
    /**
     * The catalogue's code of a refused start: the state does not offer the act. The refusal's own
     * cause (project_not_ready, confirmation_required, preview_stale and the others) stays in the
     * body's {@code reason}, which the clients read.
     */
    private static final String ERR_START_REFUSED = ApiErrorCode.ACT_NOT_AVAILABLE.wire();
    /** The catalogue's code of a request body or parameter that violates the endpoint's schema. */
    private static final String ERR_INVALID_ARGUMENTS = "invalid_arguments";
    private static final String ERR_CONFIRMATION_REQUIRED = "confirmation_required";
    private static final String ERR_RATE_LIMITED = "rate_limited";
    private static final String ERR_NOT_OPEN = "not_open";
    private static final String ERR_HEAD_NOT_WRITABLE = "head_not_writable";
    private static final String ERR_SCREENING_FLAGGED = "screening_flagged";
    private static final String ERR_UNSCREENED = "unscreened";
    private static final String ERR_LANDING_FILES = "landing_files";
    private static final String KEY_PR_REFERENCE = "pr_url";
    private static final String KEY_PLAN_ID = "plan_id";
    private static final String ERR_PREVIEW_STALE = "preview_stale";
    private static final String ERR_NO_LOCAL_CHANGES = "no_local_changes";
    private static final String CONST_LANDING_PR = "pr";
    private static final String CONST_LANDING_FILES = "landing.files";
    private static final Pattern DIGITS = Pattern.compile("(\\d+)");
    private static final String KEY_RECIPES = "recipes";
    private static final String SEGMENT_LESSON_SOURCES = "/sources/lessons";
    private static final String KEY_LESSONS = "lessons";
    private static final String KEY_LESSON_ID = "lesson_id";
    private static final String ACTION_LESSON_RELEASE = "/actions/lesson_release";
    private static final String REASON_LESSON_CLAIMED_ELSEWHERE = "lesson_claimed_elsewhere";
    private static final String UPSTREAM_LESSON = "les-0007";
    private static final String REASON_LESSON_RETIRED = "lesson_retired";
    private static final String REASON_LESSON_PREMISE_BROKEN = "lesson_premise_broken";
    private static final String PATH_PLANS_PREFIX = "/api/v1/plans/";
    private static final String SEGMENT_ACTIONS = "/actions";
    private static final String SEGMENT_TOKENS = "/tokens";
    private static final String SEGMENT_HOLDS = "/holds";
    private static final String SEGMENT_HOLDS_PATH = "/holds/";
    private static final String SEGMENT_DECOMPOSITION = "/decomposition";
    private static final String SEGMENT_REGISTERS = "/registers/";
    private static final String PATH_EPICS_PREFIX = "/api/v1/epics/";
    private static final String SUFFIX_INTENT = "/intent";
    private static final String SUFFIX_OUTLINE = "/outline";
    private static final String FIXTURE_PLAN_INTENT = "/api/v1/plans/fix-relay/intent";
    private static final String FIXTURE_PLAN_OUTLINE = "/api/v1/plans/fix-relay/outline";
    private static final String FIXTURE_EPIC_INTENT = "/api/v1/epics/relay-hardening/intent";
    private static final String SEGMENT_DECISIONS = "/decisions/";
    private static final String SUFFIX_PROCESS = "/process";
    private static final String SEGMENT_TASKS = "/tasks/";
    private static final String SUFFIX_ACTIVITY = "/activity";
    /** The activity route every task without a route of its own is answered from. */
    private static final String TEMPLATE_ACTIVITY_PATH = "/api/v1/plans/fix-relay/tasks/TASK-003/activity";
    /** The most entries one page of a task's activity holds, and its default. */
    private static final int ACTIVITY_PAGE_LIMIT = 200;
    private static final String QUERY_CURSOR = "cursor";
    private static final String KEY_ENTRIES = "entries";
    private static final String KEY_NEXT_CURSOR = "next_cursor";
    private static final String CONST_DOMAIN = "domain";
    private static final String CONST_STANDARD = "standard";
    private static final String CONST_COVERAGE = "coverage";
    private static final String CONST_MODULES = "modules";
    private static final String CONST_ALL_MODULES = "all 9";
    private static final DateTimeFormatter RECIPE_ID_TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm-ss");
    private static final String PATH_WORKFLOWS = "/api/v1/workflows";
    private static final String SEGMENT_SETUP = "/setup";
    private static final String METHOD_POST = "POST";
    private static final String KEY_STEP = "step";
    private static final String KEY_TOTAL_STEPS = "total_steps";
    private static final String PATH_SYSTEM_CLEANUP = "/api/v1/system/cleanup/";
    private static final String SEGMENT_DELETE = "/delete";
    private static final String SEGMENT_REMIND = "/remind";
    private static final String SEGMENT_IGNORE = "/ignore";
    private static final String SEGMENT_WORKFLOWS = "/workflows";
    private static final String SEGMENT_CATALOGUE = "/catalogue";
    private static final String SEGMENT_VALIDATE = "/validate";
    private static final String ERR_UNIT_NAME_INVALID = "unit_name_invalid";
    private static final String ERR_UNIT_NOT_DESIGNABLE = "unit_not_designable";
    private static final String ERR_NO_PROJECT_TO_COMPOSE = "no_project_to_compose";
    private static final String ERR_CONFLICT = "conflict";
    private static final String ERR_UNIT_INVALID = "unit_invalid";
    private static final String FIELD_UNIT = "unit";
    private static final String FIELD_TEXT = "text";
    private static final String FIELD_FINDINGS = "findings";
    private static final String FIELD_DIGEST = "digest";
    private static final String FIELD_AUTHOR = "author";
    private static final String FIELD_RELEASE = "release";
    private static final String FIELD_UNIT_KIND = "unit_kind";
    private static final Pattern UNIT_NAME = Pattern.compile("^[a-z][a-z0-9_.-]*$");

    private final ScenarioRegistry registry;
    private final String runtimeToken;
    private final String deviceSecret;
    private final ScheduledExecutorService scheduler;

    /** The bounded ring buffer capacity per stream scope ({@code 05-mock-runtime.adoc}). */
    private static final int EVENT_BUFFER_CAPACITY = 64;
    private static final String STREAM_MACHINE = "machine";
    private static final String STREAM_REPORTS = "reports";
    private static final String STREAM_PLAN_PREFIX = "plan:";
    private static final String STREAM_EPIC_PREFIX = "epic:";
    private static final String STREAM_ENTRY_PREFIX = "entry:";
    private static final String STREAM_WORKSPACE_PREFIX = "workspace:";
    private static final String STREAM_ACTIVITY_PREFIX = "activity:";

    /** Open streams and the subscription scope each one asked for. */
    private final Map<MockEventStream, String> activeStreams = new ConcurrentHashMap<>();
    /**
     * Whether the stream-only hook refuses new event streams; set under {@link #eventLock},
     * cleared by reset and scenario switch.
     */
    private volatile boolean streamDropped;
    private final Object eventLock = new Object();
    private final Map<String, Deque<BufferedEvent>> eventBuffers = new HashMap<>();
    private final Map<String, Long> streamSequences = new HashMap<>();
    /** Frames broadcast between stream registration and the end of its replay, in arrival order. */
    private final Map<MockEventStream, List<FramedEvent>> pendingFrames = new ConcurrentHashMap<>();
    private final Set<MockEventStream> readyStreams = ConcurrentHashMap.newKeySet();
    private final Map<MockEventStream, ReplayPlan> replayPlans = new ConcurrentHashMap<>();
    /** The current state's own scheduled events and its auto transition; guarded by the engine monitor. */
    private final List<ScheduledFuture<?>> pendingTasks = new ArrayList<>();
    /** Whether the jump that is entering a state holds its auto transition; guarded by the engine monitor. */
    private boolean autoMoveHeld;
    /** The scheduled shrink steps of the running drain, and nothing else; guarded by {@link #systemLock}. */
    private final List<ScheduledFuture<?>> drainTasks = new ArrayList<>();

    /**
     * One buffered event of a stream scope, replayable after a {@code Last-Event-ID}.
     *
     * @param id    the id within the stream scope
     * @param event the catalogue name
     * @param json  the serialized envelope
     */
    private record BufferedEvent(long id, String event, String json) {
    }

    /**
     * The replay a new stream owes before live delivery starts.
     *
     * @param events the buffered events after {@code Last-Event-ID}
     * @param reset  {@code true} when the id is stale and a {@code reset} is owed instead
     */
    private record ReplayPlan(List<BufferedEvent> events, boolean reset) {
    }

    /**
     * The running work a scenario's fixture lists for a project.
     *
     * @param plans the rows of its running plans
     * @param epics the rows of its running epics
     */
    private record ProjectWork(List<Map<String, Object>> plans, List<Map<String, Object>> epics) {

        /** The work of a project that lists none. */
        private static final ProjectWork NONE = new ProjectWork(List.of(), List.of());
    }

    /**
     * A plan a start flow created in this run, so its process view stays retrievable.
     *
     * @param title     the plan's title
     * @param projectId the project the start named
     */
    private record StartedPlan(String title, String projectId) {
    }

    /**
     * An epic a start flow created in this run, so find matches and views see it.
     *
     * @param title     the epic's title
     * @param projectId the project the start named, if any
     */
    private record StartedEpic(String title, @Nullable String projectId, Instant startedAt) {
    }

    private final AtomicReference<Scenario> currentScenario = new AtomicReference<>();
    private final AtomicReference<String> currentStateId = new AtomicReference<>();
    /**
     * The state whose operator fixture seeds the engine's domain state: the scenario's start state
     * until a jump enters another state, then the state the jump entered (UC-S-01).
     */
    private final AtomicReference<String> fixtureStateId = new AtomicReference<>();
    /**
     * The operator links offered by the states entered so far, as {@code METHOD href} to the state id
     * that offered it. A request that matches no link of the current state but one of these, offered by
     * a state left meanwhile, is an act against a state left meanwhile, answered {@code act_not_available}
     * (409) as the real runtime answers it.
     */
    private final Map<String, String> offeredOperatorLinks = new ConcurrentHashMap<>();
    /**
     * The operator acts recorded since the last reset: every state-changing request an operator
     * client sent, in arrival order, with the state it was sent in. {@code GET /mock/acts} serves
     * them so a dialogue test can prove the act arrived at the runtime rather than only on the
     * screen (CLI-CC-S-01, CLI-CC-P-07).
     */
    private final List<Map<String, Object>> operatorActs = new CopyOnWriteArrayList<>();
    /**
     * Whether a decision act's request body is kept in the act log: off unless the mock was started
     * for a dialogue test, so a developer's mock never exposes free-text answers through
     * {@code /mock/acts}.
     */
    private final boolean recordActBodies;
    private final DesignerRegistry designer = new DesignerRegistry();
    private final Object devicesLock = new Object();
    private final List<PairedDevice> pairedDevices = new ArrayList<>();
    private final Map<String, PairingVerb> devicePairedBy = new LinkedHashMap<>();
    private final Object reportsLock = new Object();
    /** Held by an act on the reading of reports until its event is out, so the events keep the order of the acts. */
    private final Object reportsActLock = new Object();
    private final List<ReportItem> mockReports = new ArrayList<>();
    private final Map<String, PlanCompletionReport> completionReports = new ConcurrentHashMap<>();
    private final Object planChangesLock = new Object();
    /** The answer of a plan's changes, guarded by {@link #planChangesLock}. */
    private final Map<String, PlanChangesAnswer> planChanges = new LinkedHashMap<>();
    /** One file's hunks per plan and path, guarded by {@link #planChangesLock}. */
    private final Map<String, Map<String, PlanChangeFile>> planChangeFiles = new LinkedHashMap<>();
    /** What a plan's routes answer per commit, by plan and by the commit's id, guarded by {@link #planChangesLock}. */
    private final Map<String, Map<String, ScenarioLoader.DecodedCapture>> planCommitChanges = new LinkedHashMap<>();
    /**
     * The figures of each plan's last successful capture, guarded by {@link #planChangesLock}: a capture
     * that turns unavailable keeps them, because the tab stays present on them.
     */
    private final Map<String, ChangeSize> planChangeSizes = new LinkedHashMap<>();
    private final Object decisionsLock = new Object();
    /** The open decisions by their path: an id is unique within its scope only. */
    private final Map<String, DecisionEnvelope> openDecisions = new LinkedHashMap<>();
    /**
     * The open decisions an act or a {@code /mock/broadcast} of {@code decision.opened} created rather
     * than a state's fixture; a jump that re-seeds the decisions tells the live clients that these are
     * gone. Guarded by {@link #decisionsLock}.
     */
    private final Set<String> operatorCreatedDecisions = new LinkedHashSet<>();
    /**
     * Guards the runtime lifecycle, the drain and the cleanup stores.
     * <p>
     * Lock order: the engine monitor before {@code systemLock}, in every path. A scenario switch, a
     * reset and a jump hold the engine monitor and take {@code systemLock} to re-seed the system; no
     * path takes the engine monitor while it holds {@code systemLock}, which is why the drain's own
     * scheduled steps are kept in {@link #drainTasks} under this lock rather than among the state's
     * tasks under the monitor.
     */
    private final Object systemLock = new Object();
    private volatile RuntimeLifecycleState lifecycleState = RuntimeLifecycleState.RUNNING;
    private volatile @Nullable String drainingBy;
    private volatile boolean canWithdrawStop;
    /** What follows the running drain once its last item ends: {@code exit} or {@code restart}. */
    private volatile String drainThen = THEN_EXIT;
    /** What a drain still runs, by name; the status and the live event carry the same list. */
    private final AtomicReference<List<String>> drainRemainingItems = new AtomicReference<>(List.of());
    /** The drain the scheduled shrink callbacks belong to; a withdraw or a new drain moves it on. */
    private final AtomicLong drainGeneration = new AtomicLong();
    /** The snapshot representation the seeding state shows, or {@code null} for the engine default. */
    private @Nullable Map<String, Object> systemSnapshotFixture;
    /** The disks the seeding state declares, empty when it declares none; guarded by {@link #systemLock}. */
    private List<DiskState> systemDisks = List.of();
    private @Nullable CleanupJob activeCleanupJob;
    private final List<CleanupKeptItem> keptItems = new ArrayList<>();
    /**
     * The project of a kept item, by the item's id; an item of the machine or an unenrolled project
     * has none. The contract's kept item names no project: {@code project_id} is served by the mock
     * only, so the kept list can name it ({@code cleanup.adoc#kept}).
     */
    private final Map<String, String> keptProjects = new LinkedHashMap<>();
    /**
     * The durations in force: the one value the machine settings save, the cleanup resource serves
     * and a reminder counts by.
     */
    private final AtomicReference<CleanupDurations> cleanupDurations =
            new AtomicReference<>(CleanupDurations.defaults());
    private final List<CleanupResidue> cleanupResidues = new ArrayList<>();
    /** The decision taken on the current cleanup job, and who took it (act_not_available/conflict answers name both). */
    private @Nullable String cleanupDecision;
    private @Nullable String cleanupDecisionWho;

    /** The build environment the terminal client last sent with a project onboarding. */
    private Map<String, String> lastBuildEnvironment = Map.of();
    private final Object projectsLock = new Object();
    private final List<EnrolledProject> enrolledProjects = new ArrayList<>();

    /**
     * The running plans and epics the scenario's fixture lists for a project, by project id: the
     * rows its counts name. A project that was not seeded by the fixture has no entry, and neither
     * has one that was released. Read without a lock, since the started epics are told from the
     * listed ones under the control lock.
     */
    private final Map<String, ProjectWork> projectWork = new ConcurrentHashMap<>();
    private final List<String> favouriteProjectIds = new ArrayList<>();
    private final List<BeingAddedProject> beingAddedProjects = new ArrayList<>();
    /** The build environment each being-added run was opened with, by the run's entry id. */
    private final Map<String, Map<String, String>> entryBuildEnvironments = new ConcurrentHashMap<>();
    private final Map<String, String> projectSetupStates = new ConcurrentHashMap<>();
    /** The names projects were given in the run, by the id of the project. */
    private final Map<String, String> projectNames = new ConcurrentHashMap<>();
    private final Object storeLock = new Object();
    private final Map<String, MockStore> mockStores = new LinkedHashMap<>();
    /** The enrolment files whose HMAC sidecar no longer matches, by project; guarded by {@link #storeLock}. */
    private final Map<String, MockStore> tamperedEnrolments = new LinkedHashMap<>();
    /**
     * The enrolment files whose edit the operator accepted, re-baselined to the accepted file, by
     * project; kept apart from {@link #tamperedEnrolments} so the digest read reports the accepted
     * baseline while the project is served again. Guarded by {@link #storeLock}.
     */
    private final Map<String, MockStore> acceptedEnrolments = new LinkedHashMap<>();
    private final StartRegistry startRegistry;
    private final Object startLock = new Object();
    private final Set<String> startedPlanIds = new LinkedHashSet<>();
    private final Map<String, StartedPlan> startedPlans = new ConcurrentHashMap<>();
    private final Set<String> startedEpicIds = new LinkedHashSet<>();
    private final Map<String, StartedEpic> startedEpics = new ConcurrentHashMap<>();
    private int intakeDraftCounter;
    private final Object lessonSourceLock = new Object();
    private final Map<String, List<LessonSeed>> lessonSourceSeeds = new LinkedHashMap<>();
    private int gitSourceCounter;
    private final Map<String, String> localChangePreviews = new ConcurrentHashMap<>();
    private final Set<String> capturedProjects = ConcurrentHashMap.newKeySet();
    private volatile boolean lanListenerOn = true;

    /** Whether {@code PUT /api/v1/web} closed web access ({@code enabled: false}); the status follows. */
    private volatile boolean webAccessClosed;

    /** The step of the upgrade that runs, with the values of the event {@code runtime.upgrading}. */
    private volatile @Nullable String upgradeStep;
    private static final Pattern LANGUAGE_TAG = Pattern.compile("[a-z]{2}(?:-[A-Za-z0-9]{2,4}){0,2}");
    private volatile int lanListenerPort = DEFAULT_LAN_PORT;
    private volatile int webPort = 7420;
    private volatile @Nullable String currentPairingCode;
    /** The verb the open code was issued for; a scenario's own code stands for one of {@code web pair}. */
    private PairingVerb currentPairingVerb = PairedDeviceResource.DEFAULT_PAIRED_BY;
    /** Whether a request asked for the open code and so named its verb; a code of the scenario has none yet. */
    private boolean pairingVerbAsked;
    private long pairingCounter;
    private volatile boolean closed;

    private final Object onboardingLock = new Object();
    private int machineSettingsRevision = 1;
    private String machineDocumentsMode = "ask";
    /** The interface and model language the machine recorded (UC-ONB-3); English until recorded. */
    private String machineLanguageInterface = LANGUAGE_CODE_ENGLISH;
    private String machineLanguageModel = LANGUAGE_CODE_ENGLISH;
    private final RoleAnswers roleAnswers = new RoleAnswers();
    private Map<String, Object> machinePlanDefaults = new LinkedHashMap<>();
    private final List<Map<String, Object>> machineRememberedConsents = new ArrayList<>();
    /** The number the id of the next remembered consent is made of; never reused within a run. */
    private final AtomicLong consentSequence = new AtomicLong();
    /** The ids the seeded fixture declares for its remembered consents: no generated id repeats one. */
    private final Set<String> reservedConsentIds = ConcurrentHashMap.newKeySet();
    private final List<Map<String, Object>> machineCredentials = new ArrayList<>();
    private volatile boolean onboardingAuto;

    /**
     * Whether the later run in progress was opened by a {@code change:<aspect>} link of the automatic
     * run's result. The aspect returns to {@code auto.result} then, and to the settings otherwise
     * (State Catalogue § {@code onboard.next}).
     */
    private volatile boolean onboardingChangeFromResult;

    /** The credential store a later run of the store aspect chose. */
    private String machineCredentialStore = STORE_OS;
    /** The store the tokens move from, while a later run asks for the move or makes it. */
    private String storeMoveFrom = STORE_OS;
    /** The store the tokens move to, while a later run asks for the move or makes it. */
    private String storeMoveTo = STORE_OS;
    /** The credential a provider check was asked for; {@code null} for the check the scenario declares. */
    private @Nullable String verifiedCredential;
    /** The harnesses a harness step recorded; empty until one answers. */
    private final Set<String> machineHarnesses = new LinkedHashSet<>();
    /** The harness a harness step made the default; {@code null} until one answers. */
    private @Nullable String machineHarnessDefault;
    /**
     * The providers a check found ready, each in the variant it was checked in, guarded by
     * {@code onboardingLock}: another provider beside one, or another variant, is not verified by it.
     */
    private final Set<ProviderChoice> machineVerifiedProviders = new HashSet<>();
    /** The models the later runs recorded. */
    private final RecordedChoices recordedChoices = new RecordedChoices();

    /** One provider the machine uses with the variant chosen for it, where one was named. */
    private record ProviderChoice(String provider, @Nullable String variant) {
    }
    /** The providers the machine uses with their variants, guarded by {@code onboardingLock}. */
    private List<ProviderChoice> machineProviders = List.of(new ProviderChoice(CONST_GITHUB, "gh"));
    /** Whether a later run chose the providers: until then the settings draw the scenario's picture. */
    private boolean machineProvidersChosen;
    /** Whether a later run submitted the plan defaults, so absent keys are unset rather than unasked. */
    private boolean machineDefaultsChosen;

    /** How many items of what waits one page of {@code GET /api/v1/machine/needs-operator} serves. */
    private static final int NEEDS_PAGE_SIZE = 20;

    /** The wire name of the operator channel, in the fixtures that report it. */
    private static final String OPERATOR_FIELD = "operator";

    /** The configuration values written through {@code PUT}/{@code DELETE /api/v1/config/{level}/{key}}. */
    private final MockConfigRoutes configRoutes = new MockConfigRoutes();
    private final MockCatalogueRoutes catalogueRoutes = new MockCatalogueRoutes();
    /**
     * The identity marks the current state declares and those chosen since it was seeded. A chosen
     * project mark is checked and written under {@link #projectsLock}, an epic's under
     * {@link #controlLock}.
     */
    private final MockIdentityMarks identityMarks = new MockIdentityMarks();
    /**
     * The marks of the epic starts that are creating their epic, one for every start under way. A
     * start holds its mark from the check until the mark is kept or the creation is refused, so the
     * check and the write are one step for every other writer of an epic's mark, and it releases the
     * one it holds and no other; guarded by {@link #controlLock}.
     */
    private final List<HeldEpicMark> heldEpicMarks = new ArrayList<>();
    /** The epics a {@code scope.ended} event ended in the current state. */
    private final Set<String> epicsEndedByEvent = ConcurrentHashMap.newKeySet();

    private final Object controlLock = new Object();
    /** Serializes plan-end progress recording with internal activity delivery so no stale activity lands after end. */
    private final Object activityDeliveryLock = new Object();
    private final Map<String, String> controlPlanStates = new LinkedHashMap<>();
    private final Map<String, String> controlPlanPausePoints = new LinkedHashMap<>();
    /** The state a control act gave a plan, overlaid onto its process reads. */
    private final Map<String, String> controlPlanOverrides = new LinkedHashMap<>();
    /** The sequence of the newest plan control act, so a late publication cannot win over it. */
    private final Map<String, Integer> controlPlanActionSeq = new LinkedHashMap<>();
    private final Map<String, String> controlPlanEpics = new LinkedHashMap<>();
    private final Map<String, String> controlEpicStates = new LinkedHashMap<>();
    private final Map<String, Boolean> controlEpicAuto = new LinkedHashMap<>();
    private final Map<String, Integer> controlEpicScope = new LinkedHashMap<>();
    private final Map<String, Integer> controlEpicRunning = new LinkedHashMap<>();
    private final Map<String, Integer> controlEpicOverlap = new LinkedHashMap<>();
    private final Map<String, HoldRecord> controlHolds = new LinkedHashMap<>();
    /** The keys of the overdue holds whose awaited object an observation finds changed. */
    private final Set<String> controlObservedChanges = new HashSet<>();
    private final Map<String, Integer> controlSettingsRevisions = new LinkedHashMap<>();
    private final Map<String, Map<String, PlanSettingsValue>> controlSettings = new LinkedHashMap<>();
    private final Map<String, EpicResource> controlEpics = new LinkedHashMap<>();
    /** A row's status once an epic's act moved it, by epic and plan; the epic's row is the seed. */
    private final Map<String, Map<String, String>> controlEpicRowStates = new LinkedHashMap<>();
    private final Map<String, ReviewResource> controlReviews = new LinkedHashMap<>();
    private final Map<String, ArchiveCheck> controlArchiveChecks = new LinkedHashMap<>();

    /** The plan's queued revision, by plan id, as {@code plan.revision_queued} announces it. */
    private final Map<String, QueuedRevision> planQueuedRevisions = new LinkedHashMap<>();
    /** How many instance versions the revisions of chats moved each plan on by, by plan id. */
    private final Map<String, Integer> planAppliedVersions = new LinkedHashMap<>();
    /** The chat and the turn the last version of each plan came from, by plan id. */
    private final Map<String, ChatOrigin> planRevisionOrigins = new LinkedHashMap<>();
    /** The phase each plan entered while the runtime runs, by plan id. */
    private final Map<String, String> planPhases = new LinkedHashMap<>();
    /** The activity each plan reports while the runtime runs, by plan id. */
    private final Map<String, String> planActivities = new LinkedHashMap<>();

    private final Object decompositionLock = new Object();
    private final Map<String, EpicDecomposition> decompositions = new LinkedHashMap<>();
    /** Lock-free snapshot of staged plan counts per epic so {@code epicKnows} avoids {@code decompositionLock}. */
    private final ConcurrentHashMap<String, Integer> decompositionRowCounts = new ConcurrentHashMap<>();

    /** Every chat of the mock, on the routes {@link de.planmarshall.api.chat.ChatRoutes} builds. */
    private final ChatRegistry chatRegistry;

    /** The speech role: its methods, the walk that allows them, and the transcription route. */
    private final SpeechRegistry speechRegistry;

    /** The one timing seam scenario events and a chat's reply are played through. */
    private final EventTiming eventTiming;

    /**
     * Creates an engine that keeps no decision body in its act log.
     *
     * @param registry     the scenario registry
     * @param scenario     the initial scenario
     * @param runtimeToken the accepted runtime token on the Unix domain socket
     * @param deviceSecret the accepted device secret on the web port
     */
    public MockRuntimeEngine(ScenarioRegistry registry, Scenario scenario, String runtimeToken, String deviceSecret) {
        this(registry, scenario, runtimeToken, deviceSecret, false);
    }

    /**
     * @param registry     the scenario registry
     * @param scenario     the initial scenario
     * @param runtimeToken the accepted runtime token on the Unix domain socket
     * @param deviceSecret the accepted device secret on the web port
     * @param recordActBodies whether {@code /mock/acts} records decision request bodies
     */
    public MockRuntimeEngine(ScenarioRegistry registry, Scenario scenario, String runtimeToken, String deviceSecret,
            boolean recordActBodies) {
        this(registry, scenario, runtimeToken, deviceSecret, recordActBodies, MockTiming.REALISTIC, null);
    }

    /**
     * @param registry        the scenario registry
     * @param scenario        the initial scenario
     * @param runtimeToken    the accepted runtime token on the Unix domain socket
     * @param deviceSecret    the accepted device secret on the web port
     * @param recordActBodies whether {@code /mock/acts} records decision request bodies
     * @param timing          how scenario events and a chat's reply are played
     * @param scheduler       the single-threaded scheduler of the states' timed events, their auto
     *                        transitions and the drain's steps, or {@code null} for the engine's own; a
     *                        test that supplies its own can hold the timed events until it lets them
     *                        run instead of waiting for their delay. The engine shuts it down on close.
     */
    public MockRuntimeEngine(ScenarioRegistry registry, Scenario scenario, String runtimeToken, String deviceSecret,
            boolean recordActBodies, MockTiming timing, @Nullable ScheduledExecutorService scheduler) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.runtimeToken = Objects.requireNonNull(runtimeToken, "runtimeToken");
        this.deviceSecret = Objects.requireNonNull(deviceSecret, "deviceSecret");
        this.recordActBodies = recordActBodies;
        this.scheduler = scheduler != null ? scheduler
                : Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("mock-engine-scheduler").factory());
        this.eventTiming = new EventTiming(timing, this.scheduler);
        this.startRegistry = new StartRegistry(event -> {
            recordStartEvent(event);
            broadcastEvent(event.name(), event.data());
        });
        this.chatRegistry = new ChatRegistry(event -> broadcastEvent(event.name(), scopedPayload(event)),
                startRegistry::isEpicEntry, eventTiming, this::applyChatProposal, this);
        this.speechRegistry = new SpeechRegistry(new SpeechRegistry.ConsentLedger() {
            @Override
            public boolean remembered(ConsentKind kind, @Nullable String provider) {
                return isConsentRemembered(kind, provider);
            }

            @Override
            public void remember(ConsentKind kind, @Nullable String provider, String channel) {
                rememberConsent(kind, provider, channel);
            }
        }, project -> configRoutes.projectValue(project, SpeechRole.CONFIG_KEY_METHODS), timing);
        setScenario(scenario);
    }

    /**
     * The hook through which a proposal applied in a chat changes its subject's resource: an entry's
     * description replaces the entry's description, a change to an epic's staged rows or to its
     * decomposition draft moves the epic's decomposition on by one revision, and a change to one item of
     * a register decides or rewrites that item of the epic's review. A follow-up plan of ended
     * work is not applied here: {@link #openFollowUp(ChatSubject, String)} opens its start before the
     * proposal is read. A plan's revision is accepted and queued, never applied here. A proposal its
     * subject's resource cannot take (an entry no longer open, no decomposition of the epic) changes
     * nothing and is logged as {@link MockRuntimeLogMessages.WARN#CHAT_PROPOSAL_NOT_APPLIED}.
     *
     * @param applied the applied proposal
     */
    private void applyChatProposal(ChatRegistry.AppliedProposal applied) {
        var subject = applied.subject();
        boolean changed;
        if (subject.kind() == ChatSubjectKind.ENTRY && applied.kind() == ProposalKind.DESCRIPTION) {
            changed = startRegistry.applyDescription(subject.id(), applied.after());
        } else if (subject.kind() == ChatSubjectKind.EPIC
                && (applied.kind() == ProposalKind.ROWS || applied.kind() == ProposalKind.DRAFT)) {
            changed = applyEpicDecompositionChange(subject, applied.kind(), applied.after(), applied.origin());
        } else if (subject.kind() == ChatSubjectKind.EPIC && applied.kind() == ProposalKind.ITEM) {
            changed = applyReviewItemChange(subject.id(), applied.below(), applied.after());
        } else {
            changed = true;
        }
        if (!changed) {
            LOGGER.warn(MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED, applied.kind().wireValue(),
                    subject.kind().wireValue(), subject.id());
        }
    }

    /**
     * Applies what the chat about one item of a register proposed to that item of the epic's review: the
     * disposition it names decides the item. A text that is no disposition of a review changes nothing.
     *
     * @param epicId the epic
     * @param below  the register and the item, as the chat's address names them below the epic
     * @param after  the disposition after the change
     * @return whether the review holds the item and took the change
     */
    private boolean applyReviewItemChange(String epicId, @Nullable String below, @Nullable String after) {
        var separator = below == null ? -1 : below.indexOf('/');
        if (below == null || separator < 1 || after == null || after.isBlank()) {
            return false;
        }
        var disposition = ReviewDisposition.fromValue(after.strip());
        if (disposition == null) {
            return false;
        }
        var key = reviewKey(epicId, below.substring(0, separator));
        var itemId = below.substring(separator + 1);
        synchronized (controlLock) {
            var review = controlReviews.get(key);
            var item = review == null ? null : review.item(itemId);
            if (review == null || item == null) {
                return false;
            }
            var changed = changedInChat(item, disposition);
            var items = review.items().stream()
                    .map(held -> held.itemId().equals(itemId) ? changed : held).toList();
            var decided = review.decided() + decidedCount(changed) - decidedCount(item);
            controlReviews.put(key, new ReviewResource(review.reviewId(), review.epicId(), review.register(), items,
                    decided, review.total(), review.state(), review.draftedPlan(), review.readBack()));
            return true;
        }
    }

    /**
     * @param item        an item of a review
     * @param disposition the disposition a chat's proposal gave it
     * @return the item with that disposition and everything else as it was
     */
    private static ReviewItemResource changedInChat(ReviewItemResource item, ReviewDisposition disposition) {
        return new ReviewItemResource(item.itemId(), item.register(), item.statement(), item.rules(), item.origin(),
                item.trust(), disposition, item.proposal(), item.version());
    }

    /**
     * @param item an item of a review
     * @return what the item adds to the review's count of decided items
     */
    private static int decidedCount(ReviewItemResource item) {
        return item.disposition() == ReviewDisposition.OPEN ? 0 : 1;
    }

    @Override
    public @Nullable String openFollowUp(ChatSubject subject, @Nullable String after) {
        var entryId = startRegistry.openFollowUp(subject.id(), after);
        if (entryId == null) {
            LOGGER.warn(MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED,
                    ProposalKind.FOLLOW_UP.wireValue(), subject.kind().wireValue(), subject.id());
        }
        return entryId;
    }

    private boolean applyEpicDecompositionChange(ChatSubject subject, ProposalKind kind, @Nullable String after,
            ChatOrigin origin) {
        if (after == null || after.isBlank()) {
            return false;
        }
        synchronized (decompositionLock) {
            var current = decompositions.get(subject.id());
            var updated = current == null ? null : applyEpicChatChange(current, kind, after.strip());
            if (updated == null) {
                return false;
            }
            setDecomposition(subject.id(), changedInChat(current, updated, origin));
            return true;
        }
    }

    /**
     * Records the origin of a chat's change on the rows it changed ({@code state-catalogue.adoc#chat-origin}): a
     * row the draft did not hold, one that differs from the row it held, and one that stands in another
     * workstream. A row the change left as it was keeps what it carried.
     *
     * @param before the draft before the change
     * @param after  the draft after it
     * @param origin the chat and the turn of the accepted proposal
     * @return the draft after the change, its changed rows carrying the origin
     */
    private static EpicDecomposition changedInChat(EpicDecomposition before, EpicDecomposition after,
            ChatOrigin origin) {
        var workstreamOf = new HashMap<String, String>();
        for (var workstream : before.workstreams()) {
            workstream.stagedPlans().forEach(plan -> workstreamOf.put(plan.planId(), workstream.id()));
        }
        var workstreams = new ArrayList<WorkstreamRecord>();
        for (var workstream : after.workstreams()) {
            var plans = new ArrayList<StagedPlanRecord>();
            for (var plan : workstream.stagedPlans()) {
                var unchanged = plan.equals(before.plan(plan.planId()))
                        && workstream.id().equals(workstreamOf.get(plan.planId()));
                plans.add(unchanged ? plan : new StagedPlanRecord(plan.planId(), plan.title(), plan.objective(),
                        plan.expectedSurface(), plan.dependencies(), plan.status(), origin));
            }
            workstreams.add(new WorkstreamRecord(workstream.id(), workstream.name(), workstream.description(),
                    workstream.order(), plans));
        }
        return new EpicDecomposition(after.epicId(), after.status(), after.revision(), workstreams, after.findings());
    }

    private void setDecomposition(String epicId, EpicDecomposition cut) {
        decompositions.put(epicId, cut);
        var rowCount = cut.workstreams().stream().mapToInt(w -> w.stagedPlans().size()).sum();
        decompositionRowCounts.put(epicId, rowCount);
    }

    private void clearDecompositions() {
        decompositions.clear();
        decompositionRowCounts.clear();
    }

    private static @Nullable EpicDecomposition applyEpicChatChange(EpicDecomposition cut, ProposalKind kind,
            String after) {
        if (kind == ProposalKind.ROWS) {
            return applyEpicRowsChange(cut, after);
        }
        return applyEpicDraftChange(cut, after);
    }

    private static @Nullable EpicDecomposition applyEpicRowsChange(EpicDecomposition cut, String after) {
        var requestedIds = Arrays.stream(after.split("[,\\s]+"))
                .map(String::strip)
                .filter(token -> !token.isEmpty())
                .toList();
        var byPlanId = stagedPlansById(cut);
        var matchedIds = requestedIds.stream().filter(byPlanId::containsKey).distinct().toList();
        var allPlanIdTokens = looksLikePlanIdList(after, requestedIds);
        if (allPlanIdTokens && (matchedIds.isEmpty() || matchedIds.size() < requestedIds.stream().distinct().count())
                || matchedIds.stream().anyMatch(id -> {
            var target = byPlanId.get(id);
            return target.isLocked() || target.isDropped();
        })) {
            return null;
        }
        if (matchedIds.isEmpty()) {
            var openId = firstOpenPlanId(cut);
            var changed = openId != null
                    ? applyRewrite(cut, openId, after)
                    : applyAdd(cut, new DecompositionInstructRequest(null, after, InstructAction.ADD));
            return new EpicDecomposition(changed.epicId(), changed.status(), cut.revision() + 1,
                    changed.workstreams(), DecompositionValidator.validate(changed.workstreams()));
        }
        return reorderMatchedRows(cut, byPlanId, matchedIds);
    }

    private static Map<String, StagedPlanRecord> stagedPlansById(EpicDecomposition cut) {
        var byPlanId = new LinkedHashMap<String, StagedPlanRecord>();
        for (var workstream : cut.workstreams()) {
            for (var plan : workstream.stagedPlans()) {
                byPlanId.put(plan.planId(), plan);
            }
        }
        return byPlanId;
    }

    private static boolean looksLikePlanIdList(String after, List<String> requestedIds) {
        if (requestedIds.isEmpty() || !requestedIds.stream().allMatch(MockRuntimeEngine::isIdentifierToken)) {
            return false;
        }
        if (after.indexOf(',') >= 0) {
            var commaParts = Arrays.stream(after.split(",", -1))
                    .map(String::strip)
                    .filter(part -> !part.isEmpty())
                    .count();
            return commaParts == requestedIds.size();
        }
        return requestedIds.stream().allMatch(token -> token.indexOf('-') >= 0 || token.indexOf('_') >= 0);
    }

    private static boolean isIdentifierToken(String token) {
        if (token.isEmpty() || token.startsWith("-") || token.endsWith("-")
                || token.startsWith("_") || token.endsWith("_") || token.contains("--")) {
            return false;
        }
        for (var i = 0; i < token.length(); i++) {
            var ch = token.charAt(i);
            var allowed = (ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '-' || ch == '_';
            if (!allowed) {
                return false;
            }
        }
        return true;
    }

    private static EpicDecomposition reorderMatchedRows(EpicDecomposition cut, Map<String, StagedPlanRecord> byPlanId,
            List<String> matchedIds) {
        var matchedSet = Set.copyOf(matchedIds);
        var firstTarget = matchedIds.getFirst();
        var updated = new ArrayList<WorkstreamRecord>();
        for (var workstream : cut.workstreams()) {
            var plans = new ArrayList<StagedPlanRecord>();
            var inserted = false;
            for (var plan : workstream.stagedPlans()) {
                if (plan.planId().equals(firstTarget)) {
                    for (var id : matchedIds) {
                        var candidate = byPlanId.get(id);
                        plans.add(new StagedPlanRecord(candidate.planId(), candidate.title(), candidate.objective(),
                                candidate.expectedSurface(), candidate.dependencies(),
                                StagedPlanRecord.STATUS_CHANGED, candidate.origin()));
                    }
                    inserted = true;
                } else if (!matchedSet.contains(plan.planId())) {
                    plans.add(plan);
                }
            }
            if (!inserted) {
                plans.removeIf(plan -> matchedSet.contains(plan.planId()));
            }
            updated.add(new WorkstreamRecord(workstream.id(), workstream.name(), workstream.description(),
                    workstream.order(), plans));
        }
        return new EpicDecomposition(cut.epicId(), DecompositionState.READ_BACK, cut.revision() + 1,
                updated, DecompositionValidator.validate(updated));
    }

    private static EpicDecomposition applyEpicDraftChange(EpicDecomposition cut, String after) {
        var workstreams = new ArrayList<WorkstreamRecord>();
        var splitDone = false;
        var nextOrder = 1;
        for (var workstream : cut.workstreams()) {
            if (!splitDone && workstream.stagedPlans().size() >= 2) {
                var head = workstream.stagedPlans().subList(0, 1);
                var tail = workstream.stagedPlans().subList(1, workstream.stagedPlans().size());
                workstreams.add(new WorkstreamRecord(workstream.id(), workstream.name(), workstream.description(),
                        nextOrder++, head));
                workstreams.add(new WorkstreamRecord(nextWorkstreamId(cut.workstreams(), workstreams),
                        workstream.name() + " (split)", after, nextOrder++, tail));
                splitDone = true;
            } else {
                workstreams.add(new WorkstreamRecord(workstream.id(), workstream.name(), workstream.description(),
                        nextOrder++, workstream.stagedPlans()));
            }
        }
        if (!splitDone) {
            workstreams.add(new WorkstreamRecord(nextWorkstreamId(cut.workstreams(), workstreams),
                    WORKSTREAM_NEW_WORK, after, nextOrder, List.of()));
        }
        return new EpicDecomposition(cut.epicId(), DecompositionState.READ_BACK, cut.revision() + 1,
                workstreams, DecompositionValidator.validate(workstreams));
    }

    private static String nextWorkstreamId(List<WorkstreamRecord> existing, List<WorkstreamRecord> current) {
        var used = new HashSet<String>();
        existing.forEach(ws -> used.add(ws.id()));
        current.forEach(ws -> used.add(ws.id()));
        var index = used.size() + 1;
        String candidate;
        do {
            candidate = "WS-" + index++;
        } while (used.contains(candidate));
        return candidate;
    }

    /**
     * @return how scenario events and a chat's reply are played
     */
    public MockTiming timing() {
        return eventTiming.timing();
    }

    @Override
    public List<MessageText> knows(ChatSubject subject, ChatScopeKind scope) {
        if (scope == ChatScopeKind.ARCHIVE) {
            return List.of();
        }
        return switch (subject.kind()) {
            case PLAN -> planKnows(subject.id());
            case EPIC -> epicKnows(subject.id());
            case ENTRY -> entryKnows(subject.id());
            default -> List.of();
        };
    }

    private List<MessageText> epicKnows(String epicId) {
        EpicResource epic;
        int rows = 0;
        synchronized (controlLock) {
            epic = controlEpics.get(epicId);
            if (epic != null) {
                rows = epic.workstreams().stream().mapToInt(w -> w.rows().size()).sum();
            }
        }
        if (rows == 0) {
            rows = decompositionRowCounts.getOrDefault(epicId, 0);
        }
        var items = epic == null ? 0 : epic.findings().open() + epic.watches().open();
        return List.of(
                MessageText.of(KNOWS_DESCRIPTION),
                new MessageText(KNOWS_ROWS, Map.of(KNOWS_ARG_COUNT, rows)),
                new MessageText(KNOWS_ITEMS, Map.of(KNOWS_ARG_COUNT, items)));
    }

    private List<MessageText> entryKnows(String entryId) {
        return List.of(
                MessageText.of(KNOWS_DESCRIPTION),
                new MessageText(KNOWS_SOURCES, Map.of(KNOWS_ARG_COUNT, startRegistry.sourceCount(entryId))));
    }

    /**
     * What the role of a plan's chat is given of the plan, rendered from the scenario's plan detail
     * ({@code state-catalogue.adoc#chat-context}, The Context Summary): the description, the tasks'
     * count, the phase and the instance version, the version being the one the chats moved the plan on
     * to.
     *
     * @param planId the plan's id
     * @return the items, in order; empty where the scenario serves no such plan
     */
    private List<MessageText> planKnows(String planId) {
        var plan = planDetail(planId);
        if (plan == null) {
            return List.of();
        }
        var knows = new ArrayList<MessageText>();
        knows.add(MessageText.of(KNOWS_DESCRIPTION));
        var tasks = tasksTotal(plan);
        if (tasks != null) {
            knows.add(new MessageText(KNOWS_TASKS, Map.of(KNOWS_ARG_COUNT, tasks)));
        }
        var phase = planPhase(planId, plan);
        if (phase != null) {
            knows.add(new MessageText(KNOWS_PHASE, Map.of(KNOWS_ARG_PHASE, phase)));
        }
        knows.add(new MessageText(KNOWS_VERSION, Map.of(KNOWS_ARG_VERSION, instanceVersion(planId))));
        return knows;
    }

    @Override
    public int instanceVersion(String planId) {
        synchronized (controlLock) {
            return baseInstanceVersion(planId) + planAppliedVersions.getOrDefault(planId, 0);
        }
    }

    @Override
    public boolean revisionWindowOpen(String planId) {
        synchronized (controlLock) {
            if (STATE_ENDED.equals(controlPlanStates.get(planId))
                    || STATE_ENDED.equals(planActivities.get(planId))) {
                return false;
            }
        }
        var plan = planDetail(planId);
        if (plan == null) {
            // The scenario serves no detail of the plan: the mock cannot show the window closed.
            return true;
        }
        var state = JsonTree.string(plan, KEY_PHASE_STATE);
        if (state == null) {
            state = JsonTree.string(plan, KEY_STATE);
        }
        if (STATE_DONE.equals(state) || STATE_ENDED.equals(state) || STATE_MERGED.equals(state)) {
            return false;
        }
        // The window is Phase 5 and finalize before the merge; sanity-check, between them, is outside
        // it (08-dynamic-re-planning.adoc of the engine).
        var phase = planPhase(planId, plan);
        return PHASE_EXECUTE.equals(phase) || "finalize".equals(phase);
    }

    @Override
    public String activity(String planId) {
        synchronized (controlLock) {
            var tracked = planActivities.get(planId);
            if (tracked != null) {
                return tracked;
            }
            return controlPlanStates.getOrDefault(planId, ACTIVITY_RUNNING);
        }
    }

    @Override
    public @Nullable String planFor(ChatSubject subject) {
        if (subject.kind() == ChatSubjectKind.PLAN) {
            return subject.id();
        }
        if (subject.kind() != ChatSubjectKind.DECISION) {
            return null;
        }
        var slash = subject.id().indexOf('/');
        if (slash <= 0 || slash == subject.id().length() - 1) {
            return null;
        }
        var candidate = subject.id().substring(0, slash);
        var questionId = subject.id().substring(slash + 1);
        synchronized (decisionsLock) {
            var asked = openDecisions.values().stream()
                    .filter(open -> open.id().equals(questionId) && scopeIdOf(open).equals(candidate)).toList();
            if (!asked.isEmpty()) {
                return asked.stream().anyMatch(open -> open.scope() == DecisionScope.PLAN) ? candidate : null;
            }
        }
        synchronized (controlLock) {
            if (controlEpics.containsKey(candidate)) {
                return null;
            }
        }
        if (startRegistry.find(candidate) != null) {
            return null;
        }
        // Only a decision about a plan names one: machine/, project/, epic/ and entry/ decisions do not.
        return planDetail(candidate) == null ? null : candidate;
    }

    @Override
    public boolean offersAct(ChatSubject subject, String act) {
        synchronized (controlLock) {
            var actions = switch (subject.kind()) {
                case PLAN -> buildPlanActions(subject.id()).actions();
                case EPIC -> buildEpicActions(subject.id()).actions();
                default -> List.<ActionAvailability>of();
            };
            return actions.stream().anyMatch(action -> act.equals(action.action()) && action.available());
        }
    }

    @Override
    public @Nullable QueuedRevision queuedRevision(String planId) {
        synchronized (controlLock) {
            return planQueuedRevisions.get(planId);
        }
    }

    @Override
    public void queueRevision(String planId, QueuedRevision revision) {
        synchronized (controlLock) {
            planQueuedRevisions.put(planId, revision);
        }
    }

    @Override
    public void revisionChatEnded(String planId) {
        synchronized (controlLock) {
            planQueuedRevisions.computeIfPresent(planId, (id, queued) -> new QueuedRevision(queued.chatId(),
                    queued.turnId(), queued.subject(), false, queued.applies()));
        }
    }

    @Override
    public boolean applyRevision(String planId, int expectedVersion, ChatOrigin origin) {
        synchronized (controlLock) {
            if (baseInstanceVersion(planId) + planAppliedVersions.getOrDefault(planId, 0) != expectedVersion) {
                return false;
            }
            planQueuedRevisions.remove(planId);
            planAppliedVersions.merge(planId, 1, Integer::sum);
            planRevisionOrigins.put(planId, origin);
            return true;
        }
    }

    @Override
    public void clearRevision(String planId) {
        synchronized (controlLock) {
            planQueuedRevisions.remove(planId);
        }
    }

    @Override
    public @Nullable Integer pullRequestNumber(String planId) {
        var detail = planDetail(planId);
        return detail == null ? null : JsonTree.integer(detail, KEY_PULL_REQUEST);
    }

    /**
     * @param planId the plan's id
     * @return the plan's detail as the scenario serves it, its version without the chats' revisions, or
     *         {@code null} when the scenario serves no such plan
     */
    private @Nullable Map<String, Object> planDetail(String planId) {
        var route = activeRoute("GET", PATH_PLANS_PREFIX + planId + SUFFIX_PROCESS);
        if (route != null && route.representation() instanceof Map<?, ?> representation) {
            return orderedMap(representation);
        }
        return planSummary(planId);
    }

    /**
     * @param planId the plan's id
     * @return the instance version the scenario's plan detail names, without the chats' revisions
     */
    private int baseInstanceVersion(String planId) {
        var plan = planDetail(planId);
        var version = plan == null ? null : JsonTree.integer(plan, KEY_INSTANCE_VERSION);
        return version != null ? version : 1;
    }

    /**
     * @param plan the plan's detail
     * @return the number of tasks the plan's detail names, or {@code null} where it names none
     */
    private static @Nullable Integer tasksTotal(Map<String, Object> plan) {
        var tokens = JsonTree.asObject(plan.get(KEY_TOKENS_SO_FAR));
        var total = tokens == null ? null : JsonTree.integer(tokens, KEY_TASKS_TOTAL);
        if (total != null) {
            return total;
        }
        var counted = countLeafTasks(rowsOf(plan, KEY_NODES));
        return counted == 0 ? null : counted;
    }

    /**
     * @param nodes the plan's process nodes
     * @return the number of leaf tasks they hold, at every depth
     */
    private static int countLeafTasks(List<?> nodes) {
        var count = 0;
        for (var raw : nodes) {
            var node = JsonTree.asObject(raw);
            if (node == null) {
                continue;
            }
            count += rowsOf(node, KEY_LEAF_TASKS).size();
            count += countLeafTasks(rowsOf(node, KEY_SUB_NODES));
        }
        return count;
    }

    /**
     * @param planId the plan's id
     * @param plan   the plan's detail
     * @return the plan's current phase, the one it entered while the runtime runs where it did, else
     *         the one the scenario's detail names
     */
    private @Nullable String planPhase(String planId, Map<String, Object> plan) {
        synchronized (controlLock) {
            var entered = planPhases.get(planId);
            if (entered != null) {
                return entered;
            }
        }
        var phase = JsonTree.string(plan, KEY_PHASE);
        return phase != null ? phase : JsonTree.string(plan, KEY_CURRENT_PHASE);
    }

    /**
     * Patches a plan's representation with what its chats moved on and with the size of its change:
     * its instance version, the {@code queued_revision} waiting for its boundary, the origin of the
     * version a chat's revision made ({@code state-catalogue.adoc#chat-proposal-states},
     * {@code #chat-origin}), and the {@code change} of the capture the changes route serves.
     * <p>
     * The size follows the served capture rather than the scenario's static figure, so a broadcast
     * capture that replaced the list also moved the head's line: the list and the size stay one
     * measurement ({@code plan-view.adoc}, Change So Far).
     *
     * @param planId         the plan's id
     * @param representation the representation the scenario serves
     * @return the representation to answer
     */
    private Map<String, Object> withPlanOverlay(String planId, Map<?, ?> representation) {
        var copy = orderedMap(representation);
        synchronized (controlLock) {
            copy.put(KEY_INSTANCE_VERSION, baseInstanceVersion(planId) + planAppliedVersions.getOrDefault(planId, 0));
            var phase = planPhases.get(planId);
            if (phase != null) {
                copy.put(KEY_PHASE, phase);
                copy.put(KEY_CURRENT_PHASE, phase);
            }
            var activity = planActivities.get(planId);
            if (activity != null) {
                copy.put(KEY_ACTIVITY, activity);
            }
            var override = controlPlanOverrides.get(planId);
            // A later end transition (an epic's cancel with its plans) wins over an earlier pause/start
            // override, also for a static process route whose fixture still says running.
            var recordedEnded = STATE_ENDED.equals(controlPlanStates.get(planId))
                    || STATE_ENDED.equals(planActivities.get(planId));
            if (recordedEnded) {
                copy.put(KEY_PHASE_STATE, STATE_ENDED);
            } else if (override != null && !STATE_ENDED.equals(copy.get(KEY_PHASE_STATE))) {
                copy.put(KEY_PHASE_STATE, override);
            }
            var queued = planQueuedRevisions.get(planId);
            if (queued != null) {
                copy.put("queued_revision", queued.toMap());
            }
            var origin = planRevisionOrigins.get(planId);
            if (origin != null) {
                copy.put("origin", origin.toMap());
            }
        }
        applyServedChange(planId, copy);
        return copy;
    }

    /** The member a plan's representation carries the size of its change in. */
    private static final String FIELD_CHANGE = "change";

    /**
     * Writes the size of the capture the changes route serves onto a plan's representation: the
     * capture's own totals where the plan is captured, no size where its changes were never captured,
     * and the figures of its last capture where that capture is gone — the tab stays present then and
     * says its reason (`plan-view.adoc`, The Changes; Absent). A cut list answers the listed files
     * only, so its plan's whole size is the declared one the seed kept.
     *
     * @param planId the plan's id
     * @param copy   the representation to patch
     */
    private void applyServedChange(String planId, Map<String, Object> copy) {
        synchronized (planChangesLock) {
            var answer = planChanges.get(planId);
            if (answer instanceof PlanChangesCaptured captured) {
                copy.put(FIELD_CHANGE, sizeOf(captured, planChangeSizes.get(planId)).toMap());
                return;
            }
            if (answer instanceof PlanChangesUnavailable) {
                var last = planChangeSizes.get(planId);
                if (last != null) {
                    copy.put(FIELD_CHANGE, last.toMap());
                    return;
                }
                // A state that declares a size for a gone capture states the plan's last figures: keep
                // them for the reads that follow, so a synthesized route carries them too.
                var declared = JsonTree.asObject(copy.get(FIELD_CHANGE));
                if (declared != null) {
                    try {
                        planChangeSizes.put(planId, ChangeSize.fromMap(declared));
                    } catch (IllegalArgumentException _) {
                        // A size the codec refuses is no measurement: the copy keeps what it serves.
                    }
                }
                return;
            }
            if (answer instanceof PlanChangesNotCaptured) {
                copy.remove(FIELD_CHANGE);
            }
        }
    }

    /**
     * Patches the plan rows of an overview with the {@code queued_revision} each plan waits for.
     *
     * @param rows the plan rows of a project or of an epic
     * @return the rows to answer
     */
    private List<Object> withQueuedRevisions(List<?> rows) {
        var result = new ArrayList<Object>(rows.size());
        for (var row : rows) {
            var map = JsonTree.asObject(row);
            if (map == null) {
                result.add(row);
                continue;
            }
            var planId = JsonTree.string(map, "id");
            if (planId == null) {
                planId = JsonTree.string(map, KEY_PLAN_ID);
            }
            var copy = orderedMap(map);
            synchronized (controlLock) {
                var queued = planId == null ? null : planQueuedRevisions.get(planId);
                if (queued != null) {
                    copy.put("queued_revision", queued.toMap());
                }
            }
            if (planId != null) {
                // The row's size follows the capture the changes route serves, as the plan's own
                // representation does: a carried capture moves both figures together.
                applyServedChange(planId, copy);
            }
            result.add(copy);
        }
        return result;
    }

    /**
     * Replaces the worker writing the reply of a chat: the reply is announced again and restarts from
     * the working line. The seam {@code /mock/inject} plays a replaced worker through.
     *
     * @param subject what the chat is about
     * @return {@code true} if a reply was being written and restarts
     */
    public boolean replaceChatWorker(ChatSubject subject) {
        return chatRegistry.replaceWorker(subject);
    }

    /**
     * Switches the active scenario by name.
     *
     * @param nameOrPath scenario name or path
     * @return the newly activated scenario
     */
    public synchronized Scenario switchScenario(String nameOrPath) {
        var scenario = registry.resolve(nameOrPath);
        setScenario(scenario);
        return scenario;
    }

    /**
     * The scenario loader refuses a state whose representation is no JSON object, and the engine reads
     * every current state as one; a scenario handed to the engine already built gets the same check,
     * so a runtime never starts in a state a later act would fail on.
     */
    private static void requireObjectRepresentations(Scenario scenario) {
        for (var entry : scenario.states().entrySet()) {
            if (JsonTree.asObject(entry.getValue().representation()) == null) {
                throw new IllegalStateException("The state " + entry.getKey() + " of the scenario "
                        + scenario.name() + " has no object representation");
            }
        }
    }

    private synchronized void setScenario(Scenario scenario) {
        // Validate the candidate's fixtures before anything is cleared, so a failed switch leaves
        // the active scenario and every stateful fixture untouched.
        requireObjectRepresentations(scenario);
        validateScenarioStart(scenario);
        this.currentScenario.set(scenario);
        this.currentStateId.set(scenario.start());
        this.fixtureStateId.set(scenario.start());
        this.currentPairingCode = scenario.pairingCode();
        this.currentPairingVerb = PairedDeviceResource.DEFAULT_PAIRED_BY;
        this.pairingVerbAsked = false;
        this.pairingCounter = 0;
        offeredOperatorLinks.clear();
        operatorActs.clear();
        configRoutes.clear();
        catalogueRoutes.clear();
        seedStateFixtures();
        // The reset goes first: it clears every ring buffer, and under ordered timing the start state
        // plays its events inline, so a reset after them would throw them away. The previous state's
        // scheduled events are cancelled before it, so none of them lands after the reset.
        streamDropped = false;
        cancelPendingTasks();
        broadcastReset();
        transitionTo(scenario.start());
    }

    /**
     * Validates a scenario's start state before any store is cleared or the active scenario is
     * replaced: the runtime fixture, the ended work, the state facts and the designer seed.
     *
     * @param scenario the candidate or active scenario
     */
    private void validateScenarioStart(Scenario scenario) {
        requireObjectRepresentations(scenario);
        validateRuntimeFixture(scenario);
        StartRegistry.validateEndedWork(scenario, scenario.start());
        validateStateFacts(scenario, scenario.start());
        DesignerRegistry.validateSeed(scenario, scenario.start());
    }

    /**
     * Resets the active scenario back to its start state.
     */
    public synchronized void reset() {
        validateScenarioStart(currentScenario.get());
        offeredOperatorLinks.clear();
        operatorActs.clear();
        configRoutes.clear();
        catalogueRoutes.clear();
        this.currentPairingCode = currentScenario.get().pairingCode();
        this.currentPairingVerb = PairedDeviceResource.DEFAULT_PAIRED_BY;
        this.pairingVerbAsked = false;
        this.pairingCounter = 0;
        this.fixtureStateId.set(currentScenario.get().start());
        seedStateFixtures();
        // As in a scenario switch, the start state is current before it is entered: a client reads
        // everything again after the reset, so no wait is announced as changed.
        this.currentStateId.set(currentScenario.get().start());
        // The reset goes first, as in a scenario switch: the start state's ordered events must survive it.
        streamDropped = false;
        cancelPendingTasks();
        broadcastReset();
        transitionTo(currentScenario.get().start());
    }

    /**
     * Seeds every engine-owned domain store from the current fixture state, so the state's operator
     * facts reach the resources that are served from the engine rather than from a scenario route
     * (UC-S-01).
     */
    private void seedStateFixtures() {
        initDefaultDevices();
        initDefaultReports();
        initDefaultDecisions();
        initDefaultSystem();
        initDefaultProjects();
        identityMarks.seed(readIdentityMarkSeed(startRuntimeFixture()));
        epicsEndedByEvent.clear();
        initDefaultEnrolment();
        initDefaultControl();
        initDefaultOnboarding();
        initDefaultStart();
        initDefaultChats();
        initDefaultDecomposition();
        initDefaultPlanChanges();
        initDefaultLessonSource();
        designer.init(currentScenario.get(), fixtureStateId.get());
        var speechFixture = runtimeFixtureOf(currentScenario.get(), SpeechRegistry.STATE_CHOOSE);
        var speech = speechFixture != null ? JsonTree.asObject(speechFixture.get(SpeechRole.MEMBER)) : null;
        speechRegistry.init(speech);
        var narrowed = speech != null ? JsonTree.asObject(speech.get(CONST_PROJECTS)) : null;
        if (narrowed != null) {
            narrowed.forEach((project, methods) -> configRoutes.seedProjectValue(project,
                    SpeechRole.CONFIG_KEY_METHODS, methods));
        }
        var start = startRuntimeFixture();
        if (start == null || !start.containsKey(FIXTURE_CONSENTS)) {
            // A state that declares its remembered consents says all of them (initDefaultOnboarding).
            seedSpeechConsents();
        }
    }

    /**
     * Remembers the consent of every speech method the scenario allows from the start, so the
     * settings list it and a withdrawal has something to take away. The revision of the settings
     * stays the one the scenario starts with.
     */
    private void seedSpeechConsents() {
        var role = speechRegistry.role();
        synchronized (onboardingLock) {
            for (var method : role.allowed()) {
                var consent = rememberedConsent(method.consentKind().wireValue(), KEY_TERMINAL,
                        "2026-10-12T09:20:00Z");
                var provider = role.method(method).providerId();
                if (provider != null) {
                    consent.put(KEY_PROVIDER, provider);
                }
                machineRememberedConsents.add(consent);
            }
        }
    }

    /**
     * Seeds a plan's changes from the fixture's {@code plan_changes}: each plan's answer, and the
     * hunks of each file a capture answers. The fixture is the mock's served data — no diff is
     * computed here, and a plan the fixture does not name answers {@code not_captured} as any other
     * plan before its first capture.
     */
    private void initDefaultPlanChanges() {
        synchronized (planChangesLock) {
            planChanges.clear();
            planChangeFiles.clear();
            planCommitChanges.clear();
            planChangeSizes.clear();
            for (var entry : fixtureObjects(startRuntimeFixture(), FIXTURE_PLAN_CHANGES,
                    PATH_PLAN_CHANGES)) {
                seedPlanChanges(entry);
            }
        }
    }

    /**
     * Decodes one plan's changes fixture into the served answer and its files; call under the lock.
     * Only a captured answer carries files: a refusal answers no hunks, whatever the fixture holds.
     *
     * @param entry the fixture entry
     */
    private void seedPlanChanges(Map<String, Object> entry) {
        var answer = readFixture(() -> PlanChangesAnswer.fromMap(entry), PATH_PLAN_CHANGES);
        planChanges.put(answer.planId(), answer);
        var files = new LinkedHashMap<String, PlanChangeFile>();
        if (answer instanceof PlanChangesCaptured captured) {
            planChangeSizes.put(answer.planId(), sizeOf(captured, declaredChangeOf(answer.planId())));
            for (var content : fixtureObjects(entry, FIXTURE_CONTENTS, PATH_PLAN_CHANGES_CONTENTS)) {
                var file = readFixture(() -> PlanChangeFile.fromMap(content), PATH_PLAN_CHANGES_CONTENTS);
                files.put(file.path(), file);
            }
        } else {
            planChangeSizes.remove(answer.planId());
        }
        planChangeFiles.put(answer.planId(), files);
        // The load held the commits to their list; here they are read the same way and kept.
        planCommitChanges.put(answer.planId(), entry.containsKey(FIXTURE_COMMIT_CHANGES)
                ? ScenarioLoader.readCapture(entry, PATH_PLAN_CHANGES).commits()
                : Map.of());
    }

    private void initDefaultDevices() {
        synchronized (devicesLock) {
            pairedDevices.clear();
            devicePairedBy.clear();
            if (!seedDevicesFromStateFixture() && !seedDevicesFromFixture()) {
                pairedDevices.add(new PairedDevice("dev-1", "Firefox on mbp-oliver", KEY_LOOPBACK,
                        Instant.parse("2026-05-12T10:00:00Z"), Instant.parse("2026-10-16T14:02:00Z")));
                // The browser of this machine: the one device web open paired, which the entry reuses.
                devicePairedBy.put("dev-1", PairingVerb.OPEN);
                pairedDevices.add(new PairedDevice("dev-2", "Safari on iPad", "network",
                        Instant.parse("2026-05-20T10:00:00Z"), Instant.parse("2026-10-13T10:00:00Z")));
                pairedDevices.add(new PairedDevice("dev-3", "Chrome on build-box", KEY_LOOPBACK,
                        Instant.parse("2026-06-02T10:00:00Z"), Instant.parse("2026-09-08T10:00:00Z")));
            }
            seedListenerFromStatus();
        }
    }

    /**
     * Seeds the paired devices from a fixture the start state carries under its operator state's
     * {@code facts.runtime.devices}, so a consolidated scenario can show a different device list per
     * state. The state on start is the one a legacy alias resolves to, so a case that starts at its
     * own state receives its own fixture.
     *
     * @return {@code true} when the state fixture seeded the devices
     */
    private boolean seedDevicesFromStateFixture() {
        var fixtureState = fixtureStateId.get();
        var runtime = stateRuntimeFixture(fixtureState);
        if (runtime == null || !runtime.containsKey(FIXTURE_DEVICES)) {
            return false;
        }
        if (!(runtime.get(FIXTURE_DEVICES) instanceof List<?> devices)) {
            throw new IllegalStateException("facts.runtime.devices in state '"
                    + fixtureState + "' is no array");
        }
        try {
            var list = DeviceListResource.fromTree(devices);
            for (var device : list.devices()) {
                pairedDevices.add(new PairedDevice(
                        device.deviceId(),
                        device.label(),
                        device.pairedFrom(),
                        device.createdAt(),
                        device.lastUsedAt()));
                devicePairedBy.put(device.deviceId(), device.pairedBy());
            }
            return true;
            // A malformed device fixture fails the state load, whichever way the reader refuses it.
        } catch (IOException e) {
            throw new IllegalStateException("Malformed facts.runtime.devices in state '"
                    + fixtureState + "'", e);
        }
    }

    /**
     * Seeds the paired devices from a scenario's {@code GET /api/v1/web/devices} fixture, so a case
     * scenario starts with the devices it shows. The route is a fixture: the live list is served by
     * {@link #handleListDevices}.
     *
     * @return {@code true} when a fixture seeded the devices
     */
    private boolean seedDevicesFromFixture() {
        var route = currentScenario.get().route("GET", PATH_DEVICES);
        if (route == null) {
            return false;
        }
        try {
            var list = DeviceListResource.fromTree(route.representation());
            for (var device : list.devices()) {
                pairedDevices.add(new PairedDevice(
                        device.deviceId(),
                        device.label(),
                        device.pairedFrom(),
                        device.createdAt(),
                        device.lastUsedAt()));
                devicePairedBy.put(device.deviceId(), device.pairedBy());
            }
            return true;
        } catch (IOException _) {
            pairedDevices.clear();
            devicePairedBy.clear();
            return false;
        }
    }

    /**
     * Seeds the LAN listener's live state from the scenario's {@code GET /api/v1/status} fixture: a
     * {@code web} object with {@code lan} and {@code lan_port}. A scenario without a {@code web}
     * object keeps the default of an open listener on {@link #DEFAULT_LAN_PORT}.
     */
    private void seedListenerFromStatus() {
        webAccessClosed = false;
        var runtime = stateRuntimeFixture(fixtureStateId.get());
        var web = runtime != null ? JsonTree.asObject(runtime.get(FIXTURE_WEB)) : null;
        if (web == null) {
            var route = currentScenario.get().route("GET", PATH_STATUS);
            web = route != null ? JsonTree.object(JsonTree.asObject(route.representation()), FIXTURE_WEB) : null;
        }
        if (web == null) {
            lanListenerOn = true;
            lanListenerPort = DEFAULT_LAN_PORT;
            return;
        }
        lanListenerOn = !Boolean.FALSE.equals(web.get(FIELD_LAN));
        var port = JsonTree.integer(web, FIELD_LAN_PORT);
        lanListenerPort = port != null && port > 0 ? port : DEFAULT_LAN_PORT;
    }

    /**
     * @param stateId a state of the active scenario
     * @return the engine-only fixture data the state's operator facts carry under {@code runtime},
     *         or {@code null} when the state or the fixture is absent
     */
    private @Nullable Map<String, Object> stateRuntimeFixture(@Nullable String stateId) {
        if (stateId == null) {
            return null;
        }
        return runtimeFixtureOf(currentScenario.get(), stateId);
    }

    /**
     * @param scenario a scenario
     * @param stateId  a state of the scenario
     * @return the engine-only fixture data the state's operator facts carry under {@code runtime},
     *         or {@code null} when the state or the fixture is absent
     */
    private static @Nullable Map<String, Object> runtimeFixtureOf(Scenario scenario, @Nullable String stateId) {
        if (stateId == null) {
            return null;
        }
        var state = scenario.state(stateId);
        if (state == null) {
            return null;
        }
        var representation = JsonTree.asObject(state.representation());
        if (representation == null) {
            return null;
        }
        var facts = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (facts == null) {
            return null;
        }
        return JsonTree.asObject(facts.get(FIXTURE_RUNTIME));
    }

    /**
     * @return the engine-only fixture data of the current state, or {@code null}
     */
    private @Nullable Map<String, Object> currentRuntimeFixture() {
        return stateRuntimeFixture(currentStateId.get());
    }

    /**
     * The engine-only fixture of the state that seeds the engine, merged over the scenario's base
     * fixture so a case state declares only what differs. The base is the {@code running_work.active}
     * state of the consolidated running-work scenario; a scenario that has no such state is seeded
     * by its own fixture state alone.
     *
     * @return the merged fixture, or {@code null} when neither the state nor the base carries one
     */
    private @Nullable Map<String, Object> startRuntimeFixture() {
        return mergedRuntimeFixture(currentScenario.get(), fixtureStateId.get());
    }

    /**
     * Merges the start state's fixture of a scenario over that scenario's base fixture, without
     * touching the engine state, so a candidate scenario can be validated before it is activated.
     *
     * @param scenario the candidate scenario
     * @return the merged fixture, or {@code null} when neither state carries one
     */
    private static @Nullable Map<String, Object> startRuntimeFixtureOf(Scenario scenario) {
        return mergedRuntimeFixture(scenario, scenario.start());
    }

    /**
     * @param scenario the scenario
     * @param stateId  the state whose fixture seeds the engine
     * @return that state's runtime fixture merged over the scenario's base fixture, or {@code null}
     *         when neither carries one
     */
    private static @Nullable Map<String, Object> mergedRuntimeFixture(Scenario scenario,
            @Nullable String stateId) {
        var base = runtimeFixtureOf(scenario, BASE_FIXTURE_STATE);
        var own = runtimeFixtureOf(scenario, stateId);
        if (base == null || own == null || own == base) {
            return own != null ? own : base;
        }
        var merged = new LinkedHashMap<String, Object>(base);
        own.forEach((key, value) -> {
            if (FIXTURE_CONTROL.equals(key) && value instanceof Map<?, ?> ownControl
                    && merged.get(key) instanceof Map<?, ?> baseControl) {
                var control = new LinkedHashMap<String, Object>();
                baseControl.forEach((baseKey, baseValue) -> control.put(String.valueOf(baseKey), baseValue));
                ownControl.forEach((ownKey, ownValue) -> control.put(String.valueOf(ownKey), ownValue));
                merged.put(key, control);
            } else {
                merged.put(key, value);
            }
        });
        return merged;
    }

    /**
     * @param method the HTTP method
     * @param path   the request path
     * @return the route the current state declares for the path first, the scenario route otherwise
     */
    private @Nullable RouteDefinition activeRoute(String method, String path) {
        var runtime = currentRuntimeFixture();
        if (runtime != null && runtime.get(FIXTURE_ROUTES) instanceof Map<?, ?> overrides) {
            var override = overrides.get(method.toUpperCase(Locale.ROOT) + " " + path);
            if (override instanceof Map<?, ?> representation) {
                return RouteDefinition.of(representation);
            }
        }
        return currentScenario.get().route(method, path);
    }

    /**
     * @param fixture the runtime fixture, may be {@code null}
     * @param key     the fixture member
     * @return the member's array of objects, empty when the member is absent
     * @throws IllegalStateException when the member is present but is not an array of objects
     */
    private static List<Map<String, Object>> fixtureObjects(@Nullable Map<String, Object> fixture, String key) {
        return fixtureObjects(fixture, key, "facts.runtime." + key);
    }

    private static List<Map<String, Object>> fixtureObjects(@Nullable Map<String, Object> fixture, String key,
            String path) {
        if (fixture == null || !fixture.containsKey(key)) {
            return List.of();
        }
        if (!(fixture.get(key) instanceof List<?> list)) {
            throw new IllegalStateException(path + " must be an array");
        }
        var result = new ArrayList<Map<String, Object>>(list.size());
        for (var element : list) {
            var map = JsonTree.asObject(element);
            if (map == null) {
                throw new IllegalStateException(path + " must be an array of objects");
            }
            result.add(map);
        }
        return result;
    }

    /**
     * @param fixture the runtime fixture, may be {@code null}
     * @param key     the fixture member
     * @return the member's object, or {@code null} when the member is absent
     * @throws IllegalStateException when the member is present but is not an object
     */
    private static @Nullable Map<String, Object> fixtureObject(@Nullable Map<String, Object> fixture, String key) {
        return fixtureObject(fixture, key, "facts.runtime." + key);
    }

    private static @Nullable Map<String, Object> fixtureObject(@Nullable Map<String, Object> fixture, String key,
            String path) {
        if (fixture == null || !fixture.containsKey(key)) {
            return null;
        }
        var map = JsonTree.asObject(fixture.get(key));
        if (map == null) {
            throw new IllegalStateException(path + " must be an object");
        }
        return map;
    }

    /**
     * The status route of the current scenario with what the scenario's state implies. The scenario, its
     * route, the state and where its run came from are one fact: a step and a switch write them under the
     * engine's monitor, so they are read under it, and one answer never mixes two of them.
     *
     * @param found the representation the request found, served where the scenario it was switched to
     *              meanwhile declares no status
     * @return the status, still without the live members
     */
    synchronized Map<String, Object> statusOfTheScenario(Map<?, ?> found) {
        var route = activeRoute("GET", PATH_STATUS);
        var served = route != null && route.representation() instanceof Map<?, ?> current ? current : found;
        var status = new LinkedHashMap<String, Object>();
        for (var entry : served.entrySet()) {
            if (FIXTURE_WEB.equals(entry.getKey()) && entry.getValue() instanceof Map<?, ?> webMap) {
                status.put(FIXTURE_WEB, mergedWeb(webMap, null));
            } else {
                status.put(String.valueOf(entry.getKey()), entry.getValue());
            }
        }
        applyStateRuntimeToStatus(status);
        return status;
    }

    /**
     * Overlays the current state's fixture on the {@code GET /api/v1/status} representation: the
     * status and version of the case, the machine's onboarding progress, whether it completed, and
     * the enabled listeners. A state whose fixture names none keeps what the scenario route says. Called
     * under the engine's monitor ({@link #statusOfTheScenario}).
     *
     * @param status the status representation to complete
     */
    private void applyStateRuntimeToStatus(Map<String, Object> status) {
        if (!StandardScenarios.ONBOARDING.equals(currentScenario.get().name())) {
            // The legacy scenarios declare their status in the route; only the consolidated
            // onboarding scenario derives it from the state it is in.
            return;
        }
        var stateId = currentStateId.get();
        var runtime = stateRuntimeFixture(stateId);
        applyRuntimeMembers(status, runtime);
        applyOnboardingProgress(status, stateId, runtime);
    }

    /**
     * Copies the fixture's status, version, machine, listener, projects, and web members to the
     * status representation. A {@code web} member of {@code null} removes the route's web object.
     *
     * @param status  the status representation to complete
     * @param runtime the state's runtime fixture, may be {@code null}
     */
    private void applyRuntimeMembers(Map<String, Object> status, @Nullable Map<String, Object> runtime) {
        if (runtime == null) {
            return;
        }
        copyStatusMember(status, runtime, KEY_STATUS);
        copyStatusMember(status, runtime, FIELD_VERSION);
        copyStatusMember(status, runtime, FIELD_MACHINE);
        copyStatusMember(status, runtime, FIELD_LISTENER);
        copyStatusMember(status, runtime, CONST_PROJECTS);
        if (!runtime.containsKey(FIXTURE_WEB)) {
            return;
        }
        if (runtime.get(FIXTURE_WEB) instanceof Map<?, ?> web) {
            status.put(FIXTURE_WEB, mergedWeb(web, status.get(FIXTURE_WEB)));
        } else {
            status.remove(FIXTURE_WEB);
        }
    }

    private Map<String, Object> mergedWeb(Map<?, ?> web, @Nullable Object routeWeb) {
        var merged = new LinkedHashMap<String, Object>();
        if (routeWeb instanceof Map<?, ?> currentWeb) {
            currentWeb.forEach((key, value) -> merged.put(String.valueOf(key), value));
        }
        web.forEach((key, value) -> merged.put(String.valueOf(key), value));
        merged.put(FIELD_LAN, lanListenerOn);
        merged.put(FIELD_LAN_PORT, lanListenerPort);
        if (webAccessClosed) {
            merged.put(FIELD_ENABLED, false);
            merged.put("open", false);
        }
        if (lanListenerOn) {
            merged.put(FIELD_LAN_FINGERPRINT, CONST_LAN_FINGERPRINT);
        }
        return merged;
    }

    /**
     * Writes the onboarding progress and the {@code onboarded} flag the current state implies.
     *
     * @param status  the status representation to complete
     * @param stateId the current state
     * @param runtime the state's runtime fixture, may be {@code null}
     */
    private void applyOnboardingProgress(Map<String, Object> status, @Nullable String stateId,
            @Nullable Map<String, Object> runtime) {
        var progress = onboardingProgressFor(stateId);
        var onboard = runtime != null && runtime.get(FIXTURE_ONBOARD) instanceof Map<?, ?> fixture
                ? fixture
                : progress;
        if (onboard != null) {
            status.put(FIXTURE_ONBOARD, onboard);
        }
        if ((runtime != null && runtime.get(FIELD_ONBOARDED) instanceof Boolean) || progress != null) {
            status.put(FIELD_ONBOARDED, machineOnboardedFor(stateId, runtime));
        }
    }

    private static void copyStatusMember(Map<String, Object> status, Map<String, Object> runtime, String member) {
        if (runtime.containsKey(member)) {
            status.put(member, runtime.get(member));
        }
    }

    /**
     * The onboarding progress the current state implies, for the states of the guided run whose id
     * names an aspect. A state of the entry carries its own progress in its runtime fixture instead.
     *
     * @param stateId the current state
     * @return the progress map, or {@code null} when the state belongs to no onboarding aspect
     */
    private @Nullable Map<String, Object> onboardingProgressFor(@Nullable String stateId) {
        if (stateId == null) {
            return null;
        }
        if (STATE_ONBOARD_COMPLETED.equals(stateId) || stateId.startsWith(STATE_SETTINGS_PREFIX)) {
            return progressOf(STATE_ONBOARD_COMPLETED, ONBOARDING_STEPS, true);
        }
        if (isLaterRunOfTheSettings(stateId)) {
            // Such a run is only possible on a machine that is set up: the state is the run's, the steps are done.
            return progressOf(stateId, ONBOARDING_STEPS, true);
        }
        if (STATE_ONBOARD_SUMMARY.equals(stateId)) {
            return progressOf(stateId, ONBOARDING_STEPS, false);
        }
        // A change opened from the automatic run's result stands in its aspect's step of a setup that
        // is not over: the result is accepted with `done` only.
        var aspect = MachineOnboardingState.aspectOf(servedStateId(stateId));
        return aspect == null ? null : progressOf(stateId, aspect.stepBefore(), false);
    }

    /**
     * @param stateId a state as the scenario keys it
     * @return the id the state is served under: the catalogue's, without the mark the scenario tells two
     *         forms of one state apart with ({@code @later} for a later run, {@code @failed} for the
     *         form a failed verification returns to)
     */
    public static String servedStateId(String stateId) {
        var mark = stateId.indexOf('@');
        return mark < 0 ? stateId : stateId.substring(0, mark);
    }

    /**
     * @param stateId a state as the scenario keys it, may be {@code null}
     * @return whether the state belongs to a later run of an aspect
     */
    static boolean isLaterRun(@Nullable String stateId) {
        return stateId != null && stateId.contains(LATER_RUN_MARK);
    }

    /**
     * A later run sends its values from the state whose representation declares a link of the
     * relation {@code submit}. A state on the way there, as a consent, declares none, so a new one
     * needs no entry here.
     *
     * @param stateId a state as the scenario keys it, may be {@code null}
     * @return whether the state is the one a later run sends its values from
     */
    private boolean isLaterRunSubmit(@Nullable String stateId) {
        if (stateId == null || !isLaterRun(stateId)) {
            return false;
        }
        var state = currentScenario.get().state(stateId);
        return state != null && state.representation() instanceof Map<?, ?> representation
                && representation.get(KEY_LINKS) instanceof List<?> links
                && links.stream().anyMatch(link -> link instanceof Map<?, ?> declared
                && REL_SUBMIT.equals(declared.get("rel")));
    }

    private static Map<String, Object> progressOf(String stateId, int step, boolean completed) {
        return Map.of(KEY_STATE, servedStateId(stateId), "step", step, FIELD_STEPS, ONBOARDING_STEPS, FIELD_COMPLETED, completed);
    }

    /**
     * @param stateId the current state
     * @param runtime the state's runtime fixture, may be {@code null}
     * @return whether the machine's onboarding has completed in this state
     */
    private boolean machineOnboardedFor(@Nullable String stateId,
            @Nullable Map<String, Object> runtime) {
        if (runtime != null && runtime.get(FIELD_ONBOARDED) instanceof Boolean onboarded) {
            return onboarded;
        }
        return stateId != null && (STATE_ONBOARD_COMPLETED.equals(stateId)
                || stateId.startsWith(STATE_SETTINGS_PREFIX) || isLaterRunOfTheSettings(stateId));
    }

    /**
     * @param stateId a state as the scenario keys it, may be {@code null}
     * @return whether the state belongs to a later run on a machine that is set up: one opened from
     *         the settings, with the speech role's walk it opened. A change opened from the automatic run's result stands in the same states
     *         before {@code done} accepted that result, so the machine is not set up there
     */
    private boolean isLaterRunOfTheSettings(@Nullable String stateId) {
        return (isLaterRun(stateId) || speechRegistry.isWalkOfLaterRun(stateId)) && !onboardingChangeFromResult;
    }

    /**
     * Jumps directly to a state within the current scenario.
     * <p>
     * The jump is a re-seed, not only a move: the domain stores — plans, epics, holdings, settings,
     * chats, reviews, decisions, reports, projects, identity marks, start entries, the system
     * lifecycle with its cleanup job, and the paired devices — are wiped and re-seeded from the
     * state's runtime
     * fixture, so operator-made state does not survive it. A decision an act created and the new
     * state does not declare is closed for the live clients ({@code decision.closed}, outcome
     * {@code withdrawn}), so no client keeps showing a question the runtime no longer holds.
     *
     * The state's automatic move starts as for a state a step entered; {@link #goToStateHeld(String)}
     * jumps without it.
     *
     * @param stateId the state identifier
     * @throws IllegalArgumentException if the state does not exist in the current scenario
     */
    public synchronized void goToState(String stateId) {
        var scenario = currentScenario.get();
        if (!scenario.states().containsKey(stateId)) {
            throw new IllegalArgumentException("State '" + stateId + "' does not exist in scenario '" + scenario.name() + "'");
        }
        var fixture = mergedRuntimeFixture(scenario, stateId);
        if (fixture != null) {
            validateFixtureMembers(fixture);
        }
        StartRegistry.validateEndedWork(scenario, stateId);
        validateStateFacts(scenario, stateId);
        DesignerRegistry.validateSeed(scenario, stateId);
        var operatorDecisions = openOperatorCreatedDecisions();
        catalogueRoutes.clear();
        configRoutes.clear();
        var previousStateId = this.fixtureStateId.get();
        this.fixtureStateId.set(stateId);
        try {
            seedStateFixtures();
        } catch (IllegalStateException failure) {
            this.fixtureStateId.set(previousStateId);
            configRoutes.clear();
            seedStateFixtures();
            broadcastRemovedDecisions(operatorDecisions);
            throw failure;
        }
        transitionTo(stateId);
        broadcastRemovedDecisions(operatorDecisions);
        // Do NOT call broadcastReset() here: broadcastReset clears every ring buffer and sends a
        // reset to every open stream, and exists for a scenario switch where the previous scenario's
        // envelopes must not be replayed into the new one; a jump stays inside one scenario, and
        // transitionTo schedules the new state's own events (afterMs), which a client that reconnects
        // with a Last-Event-ID must still be able to replay in order (pinned per operator decision 2026-11-05).
    }

    /**
     * Decodes the state's operator facts before any store is touched, so a malformed fixture fails
     * the jump instead of leaving the engine seeded for a state it never entered.
     *
     * @param scenario the active scenario
     * @param stateId  the state being entered
     */
    private void validateStateFacts(Scenario scenario, String stateId) {
        var state = scenario.state(stateId);
        var representation = state != null ? JsonTree.asObject(state.representation()) : null;
        var facts = representation != null
                ? JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS))
                : null;
        if (facts == null) {
            return;
        }
        var runtime = JsonTree.object(facts, FIXTURE_RUNTIME);
        if (runtime != null) {
            declaredDisks(runtime);
        }
        var job = fixtureObject(facts, FIXTURE_JOB, PATH_FACTS + FIXTURE_JOB);
        if (job != null) {
            readFixture(() -> CleanupJob.fromMap(job), PATH_FACTS + FIXTURE_JOB);
        }
        var durations = fixtureObject(facts, FIXTURE_DURATIONS, PATH_FACTS + FIXTURE_DURATIONS);
        if (durations != null) {
            readFixture(() -> CleanupDurations.fromMap(durations), PATH_FACTS + FIXTURE_DURATIONS);
        }
        CleanupFixtures.keptItems(fixtureObjects(facts, FIXTURE_KEPT, PATH_FACTS + FIXTURE_KEPT));
        CleanupFixtures.residues(fixtureObjects(facts, FIXTURE_RESIDUE, PATH_FACTS + FIXTURE_RESIDUE));
        tamperedEnrolmentIds(facts);
    }

    /**
     * @return the open decisions an act created, in the order they were created
     */
    private List<DecisionEnvelope> openOperatorCreatedDecisions() {
        synchronized (decisionsLock) {
            return operatorCreatedDecisions.stream().map(openDecisions::get).filter(Objects::nonNull).toList();
        }
    }

    /**
     * Closes, for the live clients, every decision of the list the engine no longer holds open.
     *
     * @param decisions the decisions an act created that were open before a re-seed
     */
    private void broadcastRemovedDecisions(List<DecisionEnvelope> decisions) {
        for (var decision : decisions) {
            boolean removed;
            synchronized (decisionsLock) {
                removed = !openDecisions.containsKey(pathOf(decision));
            }
            if (removed) {
                broadcastDecision(DECISION_CLOSED, decision, Map.of(
                        CONST_OUTCOME, OUTCOME_WITHDRAWN,
                        KEY_REASON, "state_left"));
            }
        }
    }

    /**
     * Jumps to a state as {@link #goToState(String)} does and holds its automatic move, so the state
     * stays until it is stepped: a test steps it without racing the move, and a capture shows the
     * state it names.
     *
     * @param stateId the state identifier
     * @throws IllegalArgumentException if the state does not exist in the current scenario
     */
    public synchronized void goToStateHeld(String stateId) {
        autoMoveHeld = true;
        try {
            goToState(stateId);
        } finally {
            autoMoveHeld = false;
        }
    }

    private synchronized void transitionTo(String nextStateId) {
        if (closed) {
            return;
        }
        cancelPendingTasks();
        var waitsBefore = PlanWaits.of(projectDetails());
        this.currentStateId.set(nextStateId);

        // Every caller names a declared state: a scenario's start, a link's or an auto transition's
        // next (all checked by the loader), or a goToState target checked against the states.
        var stateDef = Objects.requireNonNull(currentScenario.get().state(nextStateId));

        recordOfferedOperatorLinks(stateDef, nextStateId);

        // A state that declares its own captures serves them as soon as it is entered, whatever the
        // transition that entered it: the fixture is the state's own answer for that state.
        applyStateCaptures(stateDef);

        // The chat failures the state names, each played once by the next chat request or reply.
        chatRegistry.arm(stateDef.chatFailures());

        // What a plan waits for is told before the state's own events, as the rows the state serves have it.
        PlanWaits.changed(waitsBefore, PlanWaits.of(projectDetails()))
                .forEach(changed -> broadcastEvent(PlanWaitChangedEvent.EVENT_NAME, changed.toMap()));

        // Play events through the timing seam; a drain event belongs to the drain running when it was
        // played.
        for (var eventDef : stateDef.events()) {
            var drain = drainGeneration.get();
            var task = eventTiming.play(() -> broadcastScheduledEvent(eventDef.event(), eventDef.data(), drain),
                    eventDef.afterMs());
            if (task != null) {
                pendingTasks.add(task);
            }
        }

        // Schedule auto transition, unless the jump that entered the state holds it
        var auto = stateDef.auto();
        if (auto != null && !autoMoveHeld) {
            var task = scheduler.schedule(() -> {
                synchronized (this) {
                    if (Objects.equals(this.currentStateId.get(), nextStateId)) {
                        var target = speechRegistry.autoTarget(nextStateId, auto.next());
                        transitionTo(target);
                        announceSpeechWalk(nextStateId, target);
                    }
                }
            }, auto.afterMs(), TimeUnit.MILLISECONDS);
            pendingTasks.add(task);
        }
    }

    /**
     * Seeds the captures of the state that was entered: its own where it declares them, and the base
     * fixture's where it does not — the same inheritance the scenario loader validates the state
     * against. An auto or link transition enters a state the same way {@code goToState} does, so the
     * changes route answers what that state models, and a capture a previous state took with it does
     * not outlive the transition.
     *
     * @param stateDef the state that was entered
     */
    private void applyStateCaptures(StateDefinition stateDef) {
        var runtime = runtimeFixtureOf(stateDef);
        var entries = runtime != null && runtime.containsKey(FIXTURE_PLAN_CHANGES)
                ? fixtureObjects(runtime, FIXTURE_PLAN_CHANGES, PATH_PLAN_CHANGES)
                : baseCaptures();
        synchronized (planChangesLock) {
            planChanges.clear();
            planChangeFiles.clear();
            planCommitChanges.clear();
            planChangeSizes.clear();
            for (var entry : entries) {
                seedPlanChanges(entry);
            }
        }
    }

    /**
     * @param stateDef a state
     * @return the engine-only fixture object its facts carry, or {@code null}
     */
    private static @Nullable Map<String, Object> runtimeFixtureOf(StateDefinition stateDef) {
        var representation = JsonTree.asObject(stateDef.representation());
        var facts = representation == null
                ? null
                : JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        return facts == null ? null : JsonTree.asObject(facts.get(FIXTURE_RUNTIME));
    }

    /**
     * @return the captures of the scenario's base state, which every state without its own inherits
     */
    private List<Map<String, Object>> baseCaptures() {
        var scenario = currentScenario.get();
        var base = scenario == null ? null : scenario.state(BASE_FIXTURE_STATE);
        var runtime = base == null ? null : runtimeFixtureOf(base);
        return runtime != null && runtime.containsKey(FIXTURE_PLAN_CHANGES)
                ? fixtureObjects(runtime, FIXTURE_PLAN_CHANGES, PATH_PLAN_CHANGES)
                : List.of();
    }

    /**
     * Broadcasts one of a state's own scheduled events. A {@code runtime.draining} event that names
     * no {@code drain_generation} belongs to the drain that ran when the state scheduled it: once
     * that drain is withdrawn, replaced or ended, the event is dropped instead of overwriting what a
     * later drain still runs.
     *
     * @param event      the event name
     * @param data       the event payload
     * @param generation the drain generation when the event was scheduled
     */
    private void broadcastScheduledEvent(String event, Object data, long generation) {
        if (!EVENT_RUNTIME_DRAINING.equals(event) || namesDrainGeneration(data)) {
            if (applyScheduledStateEffect(event, data)) {
                broadcastEvent(event, data);
            }
            return;
        }
        synchronized (systemLock) {
            if (generation == drainGeneration.get() && applyScheduledStateEffect(event, data)) {
                broadcastEvent(event, data);
            }
        }
    }

    /**
     * Applies the state effect a scheduled event announces before the notice goes out, so the read
     * that follows a scenario's own event serves what the event announced. The scenario's load holds
     * such an event to its codecs ({@link ScenarioLoader#readCapture}) and to the capture its state
     * serves, so a capture that cannot be applied is refused there; should one still arrive, it is
     * dropped with its notice rather than announced against a list that contradicts it.
     *
     * @param event the event name
     * @param data  the event payload
     * @return whether the event is coherent and may be broadcast
     */
    private boolean applyScheduledStateEffect(String event, Object data) {
        if (PlanChangeCapturedEvent.EVENT_NAME.equals(event)) {
            // The engine's own monitor is the one a transition holds, so a scheduled capture never
            // writes after a transition, reset or scenario switch has reseeded the served captures.
            synchronized (this) {
                return applyCapturedChange(data) == null;
            }
        }
        return true;
    }

    /**
     * @param data an event payload
     * @return {@code true} when the payload names the drain it belongs to by its generation
     */
    private static boolean namesDrainGeneration(Object data) {
        return JsonTree.number(CatalogueEvents.viewOf(payloadOf(data)), KEY_DRAIN_GENERATION) != null;
    }

    /**
     * Cancels the current state's own scheduled events and its auto transition; a drain's steps are
     * not among them ({@link #cancelDrainTasks()}).
     */
    private synchronized void cancelPendingTasks() {
        for (var task : pendingTasks) {
            task.cancel(false);
        }
        pendingTasks.clear();
    }

    /**
     * Cancels the scheduled shrink steps of the running drain, and nothing else: a state's own events
     * and its auto transition keep running. Takes {@link #systemLock} only, never the engine monitor.
     */
    private void cancelDrainTasks() {
        synchronized (systemLock) {
            for (var task : drainTasks) {
                task.cancel(false);
            }
            drainTasks.clear();
        }
    }

    /**
     * Tells the clients that a working state of the speech role's walk is over: the methods are recorded
     * and the roles step stands at its overview again, or the check did not pass and it stands at the
     * methods. The runtime leaves both states on its own, so no answer of a step carries the next one,
     * and a client that shows the working state reads the state again on this event.
     *
     * @param left   the state the automatic move left
     * @param target the state it entered
     */
    private void announceSpeechWalk(String left, String target) {
        var aspect = MachineOnboardingState.aspectOf(left);
        var over = SpeechRegistry.STATE_WRITE.equals(left)
                || SpeechRegistry.STATE_CHECK.equals(left) && SpeechRegistry.STATE_CHOOSE.equals(target);
        if (!over || aspect == null) {
            return;
        }
        // The runtime entered an operator wait on its own: a client reads the state's representation.
        broadcastEvent(EventName.STATE_ENTERED.wire(), CatalogueEvents.members(
                KEY_NODE_ID, aspect.wireValue(), "state_id", target, KEY_KIND, "operator_wait",
                EventEnvelope.FIELD_SCOPE, MACHINE_SCOPE));
    }

    /**
     * Records the operator links a state offers, so that an act against a later state's stale link is
     * refused {@code act_not_available} like the real runtime refuses it. Only a state whose
     * representation carries an operator {@code links} array contributes; the legacy scenarios whose
     * representations name no operator link keep answering {@code mock_no_route}.
     *
     * @param stateDef the state entered
     * @param stateId  the id of the state entered
     */
    private void recordOfferedOperatorLinks(StateDefinition stateDef, String stateId) {
        var representation = JsonTree.asObject(stateDef.representation());
        if (representation == null) {
            return;
        }
        var links = JsonTree.asArray(representation.get(KEY_LINKS));
        if (links == null) {
            return;
        }
        for (var element : links) {
            var link = JsonTree.asObject(element);
            if (link == null) {
                continue;
            }
            var method = JsonTree.string(link, KEY_METHOD);
            var href = JsonTree.string(link, KEY_HREF);
            if (method != null && href != null) {
                offeredOperatorLinks.put(method.toUpperCase() + " " + href, stateId);
            }
        }
    }

    /**
     * Broadcasts an event to all open SSE connections.
     *
     * @param event the event type
     * @param data  the event payload
     */
    public void broadcast(String event, Object data) {
        broadcastEvent(event, data);
    }

    /**
     * Announces an event with facts only the mock is to know of it, as the body of
     * {@code POST /mock/broadcast} does with its {@code mock} object: the plan a decision belongs to,
     * the items a drain waits for. A client is sent the payload alone.
     *
     * @param event   the event's name
     * @param payload the event's payload, the members the catalogue gives the event
     * @param own     the mock's own facts of the event, which never reach a client
     * @throws EventOutsideCatalogueException if the catalogue does not have the name or a member of the payload
     */
    public void broadcast(String event, Map<String, Object> payload, Map<String, Object> own) {
        broadcastEvent(event, CatalogueEvents.withOwn(payload, own));
    }

    /**
     * Broadcasts one event as a valid {@link EventEnvelope} to every stream whose scope it belongs
     * to, buffers it in that scope's bounded ring buffer, and drops a stream that fails to write.
     * The runtime-wide {@code /api/v1/events} stream receives every event; a scoped stream receives
     * only the events of its scope. A scenario event whose {@code data} already carries the envelope
     * members ({@code event}, {@code at}, {@code scope}) keeps them, so a fixture can pin the instant
     * and the scope it plays.
     *
     * @param event the event name
     * @param data  the event payload
     */
    private void broadcastEvent(String event, Object data) {
        CatalogueEvents.require(event, CatalogueEvents.wireOf(payloadOf(data)));
        if (EVENT_RUNTIME_DRAINING.equals(event)) {
            // The check, the item update and the delivery of a drain event are one step against the
            // lifecycle changes (withdraw, stop, the drain's end, a jump), which all hold systemLock:
            // a withdrawal cannot land between the check and the delivery. Taking systemLock here
            // keeps the lock order, since no path takes the engine monitor while holding it.
            synchronized (systemLock) {
                // A stale drain event is dropped before it is buffered, so no stream replays it.
                if (isStaleDrainEvent(event, data) || !syncDrainItems(data)) {
                    return;
                }
                deliverEvent(event, data);
            }
            return;
        }
        var payload = CatalogueEvents.viewOf(payloadOf(data));
        if (!deliverOrderedEvent(event, data, payload)) {
            return;
        }
        recordEndedWork(event, payload);
        if (!isTerminalPlanEvent(event)) {
            recordPlanProgress(event, payload);
        }
        chatRegistry.observe(event, payload);
    }

    private boolean deliverOrderedEvent(String event, Object data, Map<String, Object> payload) {
        var terminal = isTerminalPlanEvent(event);
        var delayedActivity = isInternalNonEndedActivity(event, payload);
        if (!terminal && !delayedActivity) {
            deliverEvent(event, data);
            return true;
        }
        synchronized (activityDeliveryLock) {
            if (delayedActivity && isPlanEnded(stringMember(payload, KEY_PLAN_ID))) {
                return false;
            }
            if (terminal) {
                recordPlanProgress(event, payload);
            }
            deliverEvent(event, data);
            return true;
        }
    }

    private static boolean isTerminalPlanEvent(String event) {
        return EventName.SCOPE_ENDED.wire().equals(event);
    }

    private static boolean isInternalNonEndedActivity(String event, Map<String, Object> payload) {
        return EventName.ACTIVITY_CHANGED.wire().equals(event)
                && payload.containsKey(INTERNAL_KEY)
                && !STATE_ENDED.equals(stringMember(payload, KEY_ACTIVITY));
    }

    private boolean isPlanEnded(@Nullable String planId) {
        if (planId == null) {
            return false;
        }
        synchronized (controlLock) {
            return STATE_ENDED.equals(planActivities.get(planId))
                    || STATE_ENDED.equals(controlPlanStates.get(planId));
        }
    }

    /**
     * Records what an event says the plan moved on to, so a chat's context and the plan's revision
     * window read the plan as it is now rather than as the scenario's fixture spells it: the phase it
     * entered, its activity, and its instance version ({@code state-catalogue.adoc#chat-context}).
     *
     * @param event   the event's name
     * @param payload the event's payload
     */
    private void recordPlanProgress(String event, Map<String, Object> payload) {
        var planId = stringMember(payload, KEY_PLAN_ID);
        if (planId == null && EventName.SCOPE_ENDED.wire().equals(event)) {
            planId = endedPlanOf(event, payload);
        }
        if (planId == null) {
            return;
        }
        synchronized (controlLock) {
            recordProgressOf(event, payload, planId);
        }
    }

    /**
     * Records one event's contribution to a plan's progress; call under the control lock.
     *
     * @param event   the event's name
     * @param payload the event's payload
     * @param planId  the plan's id
     */
    private void recordProgressOf(String event, Map<String, Object> payload, String planId) {
        if (EventName.PHASE_CHANGED.wire().equals(event)) {
            var phase = phaseOf(payload);
            if (phase != null) {
                planPhases.put(planId, phase);
            }
        } else if (EventName.INSTANCE_CHANGED.wire().equals(event) && !payload.containsKey(INTERNAL_KEY)) {
            var version = JsonTree.integer(payload, KEY_INSTANCE_VERSION);
            if (version != null) {
                planAppliedVersions.put(planId, version - baseInstanceVersion(planId));
            }
        } else {
            recordActivityOf(event, payload, planId);
        }
    }

    private void recordActivityOf(String event, Map<String, Object> payload, String planId) {
        var activity = activityOf(event, payload);
        if (activity == null) {
            return;
        }
        var seq = JsonTree.integer(payload, ACTION_SEQ_KEY);
        if (seq != null && seq < controlPlanActionSeq.getOrDefault(planId, 0)) {
            return;
        }
        var terminal = STATE_ENDED.equals(planActivities.get(planId))
                || STATE_ENDED.equals(controlPlanStates.get(planId));
        if (!terminal || STATE_ENDED.equals(activity)) {
            planActivities.put(planId, activity);
            controlPlanOverrides.replace(planId, activity);
            if (STATE_ENDED.equals(activity)) {
                controlPlanStates.put(planId, STATE_ENDED);
                controlPlanPausePoints.remove(planId);
            }
        }
    }

    /**
     * @param payload the event's payload
     * @return the phase the event names, the typed event's {@code new_phase} or the plain {@code phase}
     */
    private static @Nullable String phaseOf(Map<String, Object> payload) {
        var phase = stringMember(payload, KEY_NEW_PHASE);
        return phase != null ? phase : stringMember(payload, KEY_PHASE);
    }

    /**
     * @param event   the event's name
     * @param payload the event's payload
     * @return the activity the event reports or implies, or {@code null} for an event that names none
     */
    private static @Nullable String activityOf(String event, Map<String, Object> payload) {
        if (EventName.ACTIVITY_CHANGED.wire().equals(event)) {
            return stringMember(payload, KEY_ACTIVITY);
        }
        if (EventName.SCOPE_ENDED.wire().equals(event)) {
            return STATE_ENDED;
        }
        return null;
    }

    /**
     * @param event   the name of a {@code scope.ended}
     * @param payload the event as the mock reads it
     * @return the plan the event ends, or {@code null} where it ends an epic
     */
    private static @Nullable String endedPlanOf(String event, Map<String, Object> payload) {
        var scope = scopeOf(event, payload);
        return scope.kind() == EventScopeKind.PLAN ? scope.id() : null;
    }

    /**
     * Tells the start of a plan or an epic that ended while the runtime runs, with the project its scope
     * names, so the follow-up plan its chat proposes opens a start as for seeded ended work.
     *
     * @param event   the event name
     * @param payload the event payload
     */
    private void recordEndedWork(String event, Map<String, Object> payload) {
        if (!EventName.SCOPE_ENDED.wire().equals(event)) {
            return;
        }
        var scope = scopeOf(event, payload);
        var projectId = scope.projectId();
        var outcome = stringMember(payload, CONST_OUTCOME);
        var planId = stringMember(payload, KEY_PLAN_ID);
        if (planId == null && scope.kind() == EventScopeKind.PLAN) {
            planId = scope.id();
        }
        if (planId != null) {
            startRegistry.endWork(EntryKind.PLAN, planId, projectId, outcome);
        }
        var epicId = stringMember(payload, KEY_EPIC_ID);
        if (epicId == null && scope.kind() == EventScopeKind.EPIC) {
            epicId = scope.id();
        }
        if (epicId != null) {
            startRegistry.endWork(EntryKind.EPIC, epicId, projectId, outcome);
        }
        // Only the end of the epic itself ends it: a plan's end names its epic too.
        if (epicId != null && scope.kind() == EventScopeKind.EPIC) {
            epicsEndedByEvent.add(epicId);
        }
    }

    /**
     * Buffers one event in the ring buffer of every scope it belongs to and writes it to the open
     * streams of those scopes.
     *
     * @param event the event name
     * @param data  the event payload
     */
    private void deliverEvent(String event, Object data) {
        var said = payloadOf(data);
        // What the mock needs of an event for itself stays off the wire: a client reads the event the
        // catalogue defines, and an event the catalogue does not define is refused before it is buffered.
        var scope = scopeOf(event, CatalogueEvents.viewOf(said));
        var payload = CatalogueEvents.wireOf(said);
        CatalogueEvents.require(event, payload);

        var targets = streamTargetsOf(event, scope);
        var framed = new ArrayList<FramedEvent>();
        synchronized (eventLock) {
            for (var target : targets) {
                var id = nextStreamId(target);
                var envelope = envelopeJson(event, id, scope, payload);
                var buffer = eventBuffers.computeIfAbsent(target, key -> new ArrayDeque<>());
                buffer.addLast(new BufferedEvent(id, event, envelope));
                while (buffer.size() > EVENT_BUFFER_CAPACITY) {
                    buffer.removeFirst();
                }
                for (var entry : activeStreams.entrySet()) {
                    if (entry.getValue().equals(target)) {
                        framed.add(new FramedEvent(entry.getKey(), id, event, envelope));
                    }
                }
            }
            // Send under the same lock that assigned the ids: two broadcasts cannot interleave their
            // frames and make a stream's ids go backwards.
            framed.forEach(this::writeOrDrop);
        }
    }

    /**
     * @param stream the stream to write to
     * @param event  the event name
     * @param id     the event id
     * @param json   the envelope JSON
     */
    private record FramedEvent(MockEventStream stream, long id, String event, String json) {
    }

    private void writeOrDrop(FramedEvent framed) {
        synchronized (eventLock) {
            if (!readyStreams.contains(framed.stream())) {
                pendingFrames.computeIfAbsent(framed.stream(), key -> new ArrayList<>()).add(framed);
                return;
            }
            tryWrite(framed);
        }
    }

    private void tryWrite(FramedEvent framed) {
        try {
            framed.stream().sendJson(framed.event(), framed.id(), framed.json());
        } catch (IOException _) {
            dropStream(framed.stream());
        }
    }

    private void dropStream(MockEventStream stream) {
        activeStreams.remove(stream);
        readyStreams.remove(stream);
        pendingFrames.remove(stream);
        replayPlans.remove(stream);
    }

    /**
     * A chat event's payload with the scope of the chat's subject under the envelope's reserved
     * {@code scope} member, so the event goes to that subject's stream; the envelope takes the member
     * out of the event's data again.
     */
    private static Map<String, Object> scopedPayload(ChatRegistry.ChatEvent event) {
        var payload = new LinkedHashMap<String, Object>(event.data());
        payload.put(EventEnvelope.FIELD_SCOPE, event.scope().toMap());
        return payload;
    }

    private static Map<String, Object> payloadOf(@Nullable Object data) {
        var payload = new LinkedHashMap<String, Object>();
        if (data instanceof Map<?, ?> map) {
            map.forEach((key, value) -> payload.put(String.valueOf(key), value));
        } else if (data != null) {
            payload.put("data", data);
        }
        return payload;
    }

    private long nextStreamId(String scope) {
        return streamSequences.merge(scope, 1L, Long::sum);
    }

    /**
     * Derives the envelope scope from the payload: a plan, epic, or entry identifier the event
     * names, else the project's workspace scope, else the machine's reports, else the runtime.
     */
    static EventScope scopeOf(String event, Map<String, Object> payload) {
        if (payload.get(EventEnvelope.FIELD_SCOPE) instanceof Map<?, ?> declared) {
            @SuppressWarnings("unchecked")
            var typed = (Map<String, Object>) declared;
            try {
                return EventScope.fromMap(typed);
            } catch (IOException _) {
                // A malformed fixture scope falls back to the identifiers in the payload.
            }
        }
        var named = namedScope(event, payload);
        if (named != null) {
            return named;
        }
        var planId = stringMember(payload, KEY_PLAN_ID);
        if (planId != null) {
            return new EventScope(EventScopeKind.PLAN, planId, stringMember(payload, KEY_PROJECT_ID));
        }
        var epicId = stringMember(payload, KEY_EPIC_ID);
        if (epicId != null) {
            return new EventScope(EventScopeKind.EPIC, epicId, stringMember(payload, KEY_PROJECT_ID));
        }
        var entryId = stringMember(payload, "entry_id");
        if (entryId != null) {
            return new EventScope(EventScopeKind.ENTRY, entryId, stringMember(payload, KEY_PROJECT_ID));
        }
        var subjectId = stringMember(payload, "subject_id");
        var subjectKind = stringMember(payload, "subject_kind");
        if (subjectId != null && subjectKind != null) {
            var kind = EventScopeKind.fromWireOrNull(subjectKind);
            if (kind != null && kind.requiresIdentifier()) {
                return new EventScope(kind, subjectId, stringMember(payload, KEY_PROJECT_ID));
            }
        }
        if (event.startsWith("report.")) {
            return new EventScope(EventScopeKind.MACHINE, null, null);
        }
        var projectId = stringMember(payload, KEY_PROJECT_ID);
        if (projectId != null) {
            return new EventScope(EventScopeKind.WORKSPACE, null, projectId);
        }
        return new EventScope(EventScopeKind.RUNTIME, null, null);
    }

    /**
     * @param event   the event's name
     * @param payload the event as the mock reads it
     * @return the plan or epic a {@code scope.started} or {@code scope.ended} names by its {@code kind}
     *         and {@code id}, or {@code null} for another event and where it names none
     */
    private static @Nullable EventScope namedScope(String event, Map<String, Object> payload) {
        if (!EventName.SCOPE_STARTED.wire().equals(event) && !EventName.SCOPE_ENDED.wire().equals(event)) {
            return null;
        }
        var kind = EventScopeKind.fromWireOrNull(Objects.requireNonNullElse(stringMember(payload, KEY_KIND), ""));
        var id = stringMember(payload, KEY_ID);
        if (id == null || kind == null || kind != EventScopeKind.PLAN && kind != EventScopeKind.EPIC) {
            return null;
        }
        return new EventScope(kind, id, stringMember(payload, KEY_PROJECT_ID));
    }

    private static @Nullable String stringMember(Map<String, Object> payload, String key) {
        var value = payload.get(key);
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        return null;
    }

    /**
     * Builds the serialized envelope through {@link EventEnvelope}, so a malformed payload fails the
     * same way the clients' codec fails it. Every frame the mock writes passes here, and a name or a
     * member the catalogue does not have is refused ({@link CatalogueEvents#require}).
     *
     * @throws EventOutsideCatalogueException if the catalogue does not have the name or a member
     */
    private static String envelopeJson(String event, long id, EventScope scope, Map<String, Object> payload) {
        var at = Instant.now();
        var scopeMap = scope.toMap();
        if (payload.get(EventEnvelope.FIELD_AT) instanceof String text) {
            try {
                at = Instant.parse(text);
            } catch (DateTimeParseException _) {
                // A fixture with a malformed instant keeps the current instant instead of failing the stream.
            }
        }
        if (payload.get(EventEnvelope.FIELD_SCOPE) instanceof Map<?, ?> fixedScope) {
            @SuppressWarnings("unchecked")
            var typed = (Map<String, Object>) fixedScope;
            try {
                scopeMap = EventScope.fromMap(typed).toMap();
            } catch (IOException _) {
                // Keep the derived scope when the fixture's scope is not a valid EventScope.
            }
        }
        var name = CatalogueEvents.require(event, payload);
        try {
            var envelope = new EventEnvelope(name, id, at, EventScope.fromMap(scopeMap),
                    CatalogueEvents.membersOf(payload)).toMap();
            // The SSE event and id fields carry the envelope's outer members; the data line is the
            // envelope's data object, the shape every client's SseReader expects.
            return JsonTree.write(envelope.get(EventEnvelope.FIELD_DATA));
        } catch (IOException e) {
            throw new EventOutsideCatalogueException(event + " cannot be sent: " + e.getMessage());
        }
    }

    /**
     * @return every stream scope the event belongs to: the runtime-wide stream always, the scope it
     *         names, and the reports stream it belongs to. A task's activity stream receives only
     *         what is sent to it directly: an entry of the journal names no task.
     */
    private static List<String> streamTargetsOf(String event, EventScope scope) {
        var targets = new LinkedHashSet<String>();
        targets.add(STREAM_MACHINE);
        switch (scope.kind()) {
            case PLAN -> targets.add(STREAM_PLAN_PREFIX + scope.id());
            case EPIC -> targets.add(STREAM_EPIC_PREFIX + scope.id());
            case ENTRY -> targets.add(STREAM_ENTRY_PREFIX + scope.id());
            case WORKSPACE -> targets.add(STREAM_WORKSPACE_PREFIX + scope.projectId());
            default -> {
                // The runtime and machine scopes are served by the runtime-wide stream.
            }
        }
        if (event.startsWith("report.")) {
            targets.add(STREAM_REPORTS);
        }
        return List.copyOf(targets);
    }

    /**
     * Dispatches an incoming request.
     *
     * @param request  the request
     * @param response the response
     * @param isWeb    {@code true} if arriving on the web listener, {@code false} if on the Unix socket
     * @throws IOException on I/O error
     */
    public void dispatch(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        try {
            route(request, response, isWeb);
        } catch (InvalidBodyException _) {
            if (!response.isCommitted()) {
                response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                        KEY_MESSAGE, "The request body is not valid JSON"));
            }
        }
    }

    private void route(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var path = request.path();

        // 1. Control endpoints under /mock/
        if (path.startsWith("/mock/")) {
            if (!handleInject(request, response)) {
                handleControlRequest(request, response);
            }
            return;
        }

        // 2. Authentication check
        if (!isAuthorized(request, response, isWeb)) {
            return;
        }
        recordOperatorAct(request, isWeb);

        // 2a. A read that names a project or an epic carries the mark chosen for it. Only these reads:
        // the others are read by records that refuse a member they do not know.
        if ("GET".equals(request.method()) && !identityMarks.isEmpty()
                && MARKED_READS.stream().anyMatch(read -> read.matcher(path).matches())) {
            response.overlay(identityMarks::overlaid);
        }

        // 2b. An act against a state left meanwhile is refused before any dynamic route serves it.
        if (handleStaleOperatorLink(request, response)) {
            return;
        }

        // 3. A scoped SSE subscription, before a domain handler can swallow the path.
        var streamScope = "GET".equals(request.method()) ? streamScopeOf(path) : null;
        if (streamScope != null) {
            handleEventStream(request, response, streamScope);
            return;
        }

        // 4. The MCP endpoint of the relay, beside the operator API, and the speech role: the
        //    transcription of a recording, and the machine's answer, which names the role's methods
        //    as they stand whatever the scenario's route says.
        if (handleMcpOrSpeech(request, response)) {
            return;
        }

        // 5. A scenario link or static route outside the engine's live domain areas wins over the
        //    domain defaults: a scenario definition is never shadowed by a Java fixture, and an
        //    operator link under /links/ is always served as the scenario declares it.
        var route = activeRoute(request.method(), path);
        if (!isLiveDomainPath(path) && handleStateLinkOrRoute(request, response, route, isWeb)) {
            return;
        }

        // 6. Dynamic routes of the domain areas.
        if (handleDynamicRoutes(request, response, isWeb)) {
            return;
        }

        // 7. A live path no domain handler claimed falls back to the scenario's link or route.
        if (handleStateLinkOrRoute(request, response, route, isWeb)) {
            return;
        }

        // 8. No match: answer mock_no_route
        handleNoRoute(request, response);
    }

    /**
     * Serves a request through the active state's scenario link, or else through the scenario's static
     * route of the request.
     *
     * @param request  the request
     * @param response the response
     * @param route    the scenario's static route of the request, or {@code null}
     * @return {@code true} if the link or the route answered the request
     * @throws IOException on I/O error
     */
    private boolean handleStateLinkOrRoute(MockHttpRequest request, MockHttpResponse response,
            @Nullable RouteDefinition route, boolean isWeb) throws IOException {
        if (handleStateLink(request, response, isWeb)) {
            return true;
        }
        if (route != null) {
            handleRouteWithDynamicStatus(route, request.path(), response);
            return true;
        }
        return false;
    }

    /**
     * The operator API families the engine serves with stateful handlers (mutations, revisions,
     * live lists). A scenario that declares a link or route on one of these paths describes the
     * state the handler plays; the handler is the richer answer, so it wins. Every other path — in
     * particular an operator link below {@code /links/} — is served by the scenario first.
     *
     * @param path the request path
     * @return {@code true} when a stateful domain handler owns the family
     */
    static boolean isLiveDomainPath(String path) {
        return LIVE_DOMAIN_PREFIXES.stream().anyMatch(path::startsWith);
    }

    /**
     * The path families owned by the stateful domain handlers, in one place. A family appears here
     * exactly when {@link #handleDynamicRoutes} has a handler for it; a representative path of every
     * family is asserted in {@code MockRuntimeEngineTest} so a new family cannot be forgotten.
     */
    private static final List<String> LIVE_DOMAIN_PREFIXES = List.of(
            "/api/v1/reports",
            PATH_PLANS,
            PATH_EPICS,
            "/api/v1/entries",
            PATH_PROJECTS,
            PATH_PROJECT_ONBOARDINGS,
            "/api/v1/explorer",
            "/api/v1/overview",
            MachineApiPaths.FIND,
            MachineApiPaths.NEEDS_OPERATOR,
            PATH_WORKFLOWS,
            "/api/v1/decisions",
            PATH_SYSTEM,
            "/api/v1/operator/runtime",
            "/api/v1/runtime",
            PATH_RECIPES,
            "/api/v1/intake",
            "/api/v1/onboarding",
            PATH_WEB,
            "/api/v1/status/",
            PATH_ENROL,
            PATH_CREDENTIALS,
            "/api/v1/machine/decisions",
            "/api/v1/machine/settings",
            MockConfigRoutes.PATH,
            MockCatalogueRoutes.PATH,
            PATH_IDENTITY_MARK);

    private boolean handleDynamicRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        // The enrolment and store routes come first so a tampered enrolment can be reviewed and
        // accepted; the guard then refuses every other route of that project, the designer's
        // project routes included.
        return handleDeviceRoutes(request, response, isWeb)
                || handleOnboardingRoutes(request, response, isWeb)
                || handleMachineSettingsRoutes(request, response, isWeb)
                || handleConfigCheckRoute(request, response)
                || handleConfigRoutes(request, response, isWeb)
                || catalogueRoutes.handle(request, response)
                || handleEnrolmentRoutes(request, response)
                || refuseTamperedEnrolment(request, response)
                || chatRegistry.handle(request, response)
                || handleIdentityMarkRoutes(request, response)
                || handleDesignerRoutes(request, response, isWeb)
                || handleProjectExplorerRoutes(request, response, isWeb)
                || handleProjectOverviewRoutes(request, response)
                || handleNeedsAndFindRoutes(request, response)
                || handleReportRoutes(request, response, isWeb)
                || handleIntentRoutes(request, response)
                || (declaresDecisions() && handleDecisionRoutes(request, response, isWeb))
                || (declaresSystem() && handleSystemRoutes(request, response, isWeb))
                || handleProcessRoutes(request, response)
                || handlePlanChangesRoutes(request, response)
                || handleDecompositionRoutes(request, response)
                || handleGitSourceRoutes(request, response)
                || handleStartRoutes(request, response, isWeb)
                || handleLessonSourceRoutes(request, response)
                || handleControlRoutes(request, response);
    }

    /**
     * Serves a plan's changes from the scenario's fixtures: the list of the last capture, or one of
     * the two refusals, and one file's hunks by its {@code path}
     * ({@code 01-processes-and-transport.adoc#plan-changes}). No diff is computed here and nothing is
     * written: the answer is the scenario's data, kept per plan so a broadcast capture can move the
     * head a client then reads.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} when the path is a plan's changes route
     * @throws IOException on I/O error
     */
    private boolean handlePlanChangesRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        if (!"GET".equals(request.method()) || !path.startsWith(PATH_PLANS_PREFIX)) {
            return false;
        }
        if (path.endsWith(SUFFIX_PLAN_CHANGES_FILE)) {
            var planId = planIdOf(path, SUFFIX_PLAN_CHANGES_FILE);
            if (planId == null) {
                return false;
            }
            answerPlanChangeFile(request, response, planId);
            return true;
        }
        if (path.endsWith(SUFFIX_PLAN_CHANGES)) {
            var planId = planIdOf(path, SUFFIX_PLAN_CHANGES);
            if (planId == null) {
                return false;
            }
            answerPlanChanges(request, response, planId);
            return true;
        }
        return false;
    }

    /**
     * @param path   the request path
     * @param suffix the route's suffix
     * @return the plan id between the plans prefix and the suffix, decoded once, or {@code null}
     *         when the path names no single, validly encoded plan segment
     */
    private static @Nullable String planIdOf(String path, String suffix) {
        var end = path.length() - suffix.length();
        if (end <= PATH_PLANS_PREFIX.length()) {
            return null;
        }
        var segment = path.substring(PATH_PLANS_PREFIX.length(), end);
        if (segment.contains("/")) {
            return null;
        }
        return decodedSegment(segment);
    }

    /**
     * @param segment one path segment as the request carries it
     * @return the segment decoded, or {@code null} where it is no valid encoding
     */
    private static @Nullable String decodedSegment(String segment) {
        try {
            return URLDecoder.decode(segment, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException _) {
            return null;
        }
    }

    private void answerPlanChanges(MockHttpRequest request, MockHttpResponse response, String planId)
            throws IOException {
        PlanChangesAnswer answer;
        synchronized (planChangesLock) {
            answer = planChanges.get(planId);
        }
        if (namesCommit(request)) {
            answerCommitChanges(request, response, planId, answer != null);
            return;
        }
        if (answer == null) {
            if (!knowsPlan(planId)) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND,
                        KEY_MESSAGE, MESSAGE_PLAN_NOT_FOUND + planId));
                return;
            }
            // A plan of the scenario the fixture names no capture for: before a first capture, as
            // the runtime model answers it — never a 404 and never an empty list.
            answer = new PlanChangesNotCaptured(planId);
        }
        response.json(200, answer.toMap());
    }

    /**
     * Answers a plan's list for one commit ({@code ?commit=<sha>}): that commit against its parent,
     * beside the plan's commits. A commit that is none of the plan's — one of another plan, one a
     * rebase replaced, one of a plan without a capture — is refused {@code target_not_found}.
     *
     * @param request    the request, whose query names the commit
     * @param response   the response
     * @param planId     the plan
     * @param hasCapture whether the plan has an answer of its own
     * @throws IOException on I/O error
     */
    private void answerCommitChanges(MockHttpRequest request, MockHttpResponse response, String planId,
            boolean hasCapture) throws IOException {
        if (!hasCapture && !knowsPlan(planId)) {
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND,
                    KEY_MESSAGE, MESSAGE_PLAN_NOT_FOUND + planId));
            return;
        }
        var commit = commitChangesOf(request, planId);
        if (commit == null) {
            response.json(404, Map.of(KEY_ERROR, ApiErrorCode.TARGET_NOT_FOUND.wire(),
                    KEY_MESSAGE, "No such commit among the plan's: " + planId));
            return;
        }
        response.json(200, commit.answer().toMap());
    }

    /**
     * @param request the request
     * @param planId  the plan
     * @return what the plan's routes answer for the commit the query names, or {@code null} when the
     *         query names none of the plan's commits
     */
    private ScenarioLoader.@Nullable DecodedCapture commitChangesOf(MockHttpRequest request, String planId) {
        String sha;
        try {
            sha = queryValue(request, COMMIT);
        } catch (IllegalArgumentException _) {
            return null;
        }
        synchronized (planChangesLock) {
            var commits = planCommitChanges.get(planId);
            return commits != null && sha != null ? commits.get(sha) : null;
        }
    }

    /**
     * @param request the request
     * @return whether its query names a commit, also one that is not validly encoded
     */
    private static boolean namesCommit(MockHttpRequest request) {
        try {
            return queryValue(request, COMMIT) != null;
        } catch (IllegalArgumentException _) {
            return true;
        }
    }

    private void answerPlanChangeFile(MockHttpRequest request, MockHttpResponse response, String planId)
            throws IOException {
        var filePath = planChangePathOf(request);
        if (filePath == null) {
            response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(),
                    KEY_MESSAGE, "A file's path is required, and it must be validly encoded"));
            return;
        }
        var ofCommit = namesCommit(request);
        var commit = ofCommit ? commitChangesOf(request, planId) : null;
        PlanChangeFile file;
        boolean hasCapture;
        synchronized (planChangesLock) {
            hasCapture = planChanges.containsKey(planId);
            var files = ofCommit ? null : planChangeFiles.get(planId);
            file = files != null ? files.get(filePath) : null;
        }
        if (commit != null) {
            file = commit.contents().get(filePath);
        }
        if (!hasCapture && !knowsPlan(planId)) {
            // An unknown plan is a missing scope on both routes, so a client maps the two the same way.
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND,
                    KEY_MESSAGE, MESSAGE_PLAN_NOT_FOUND + planId));
            return;
        }
        if (file == null) {
            // A plan whose changes were never captured, or whose capture is gone, holds no file:
            // the list route answers that state, and the file route names the missing path.
            response.json(404, Map.of(KEY_ERROR, ApiErrorCode.TARGET_NOT_FOUND.wire(),
                    KEY_MESSAGE, "No such file in the plan's changes: " + planId + ": " + filePath));
            return;
        }
        response.json(200, file.toMap());
    }

    /**
     * @param request the request
     * @return the file's path from the query, or {@code null} when it is absent or not decodable
     */
    private static @Nullable String planChangePathOf(MockHttpRequest request) {
        try {
            return queryValue(request, QUERY_PATH);
        } catch (IllegalArgumentException _) {
            return null;
        }
    }

    /**
     * @return {@code true} when the active scenario declares the system domain (by name, route, or
     *         state prefix), so its stateful handlers serve it
     */
    private boolean declaresSystem() {
        var scenario = currentScenario.get();
        return StandardScenarios.SYSTEM.equals(scenario.name())
                || StandardScenarios.REPORTS_AND_SYSTEM.equals(scenario.name())
                || StandardScenarios.FULLY_ONBOARDED.equals(scenario.name())
                || scenario.routes().keySet().stream().anyMatch(route -> route.contains(PATH_SYSTEM))
                || scenario.states().keySet().stream().anyMatch(state -> state.startsWith("system."));
    }

    /**
     * @return {@code true} when the active scenario declares the decisions domain (by name, route,
     *         or state id), so its stateful handlers serve it
     */
    private boolean declaresDecisions() {
        var scenario = currentScenario.get();
        return StandardScenarios.DECISIONS.equals(scenario.name())
                || StandardScenarios.RUNNING_WORK.equals(scenario.name())
                || StandardScenarios.FULLY_ONBOARDED.equals(scenario.name())
                || scenario.routes().keySet().stream().anyMatch(route -> route.contains(SEGMENT_DECISIONS_ROOT))
                || scenario.states().keySet().stream().anyMatch(state -> state.contains(CONST_DECISION));
    }

    private boolean isAuthorized(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var path = request.path();
        if ("/api/v1/messages".equals(path) || path.startsWith("/api/v1/messages/")) {
            handleMessages(request, response);
            return false;
        }

        return isWeb ? authorizeWeb(request, response) : authorizeLocal(request, response);
    }

    private boolean authorizeWeb(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        if ("/api/v1/pair".equals(path) || "/pair".equals(path)) {
            handlePairing(request, response);
            return false;
        }
        var auth = request.header("Authorization");
        if (auth == null || !auth.equals("Bearer " + deviceSecret)) {
            // The catalogue answers an unauthenticated request 401 without a code.
            response.json(401, Map.of(KEY_MESSAGE, "Invalid or missing device secret"));
            return false;
        }
        return true;
    }

    private boolean authorizeLocal(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var auth = request.header("Authorization");
        if (auth == null || !auth.equals("Bearer " + runtimeToken)) {
            var jobToken = request.header("PM-MCP-Job-Token");
            if (jobToken == null || !request.path().startsWith("/mcp")) {
                response.json(401, Map.of(KEY_MESSAGE, "Invalid or missing runtime token"));
                return false;
            }
        }
        return true;
    }

    private boolean handleStateLink(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        StateDefinition state;
        String activeStateId;
        synchronized (this) {
            activeStateId = this.currentStateId.get();
            state = currentScenario.get().state(activeStateId);
        }

        if (state == null) {
            return false;
        }

        var matched = findMatchingLink(request, state);
        if (matched == null) {
            return false;
        }

        var linkName = matched.getKey();
        var linkDef = matched.getValue();

        waitAsDeclared(linkDef);
        if (linkDef.status() >= 400) {
            response.json(linkDef.status(), Map.of(
                    KEY_ERROR, Objects.requireNonNullElse(linkDef.error(), "rejected"),
                    KEY_STATE, servedStateId(activeStateId),
                    "link", linkName
            ));
            return true;
        }

        var answer = parseBody(request.body());
        var answerBody = answer != null ? answer : Map.<String, Object>of();
        if (refusedRoleAnswer(activeStateId, linkName, answerBody, response)) {
            return true;
        }
        Object served;
        synchronized (this) {
            if (refusedAsLeft(activeStateId, response)
                    || refusedReason(activeStateId, linkName, answerBody, response)) {
                return true;
            }
            // The speech role takes the step here as on the step route, so a caller that follows a
            // link's own address allows and remembers what the other route would. It does so under the
            // state lock, after the check: a refused step changes nothing.
            var target = speechTarget(activeStateId, linkName, answerBody, linkDef.next(), isWeb, response);
            if (target == null) {
                return true;
            }
            recordSettingsAnswer(activeStateId, linkName, answerBody);
            recordStepEffects(activeStateId, linkName, answerBody, channelOf(isWeb));
            recordAspectAnswer(activeStateId, linkName, answerBody, channelOf(isWeb));
            transitionTo(onboardingTarget(activeStateId, linkName,
                    storeMoveTarget(activeStateId, linkName, pastTokenState(activeStateId, linkName, answerBody, target)),
                    Boolean.parseBoolean(JsonTree.string(answerBody, KEY_VERIFY))));
            var entered = this.currentStateId.get();
            var next = currentScenario.get().state(entered);
            var declared = next != null ? next.representation() : Map.of();
            served = declared instanceof Map<?, ?> map ? representedNow(entered, map) : declared;
        }

        response.json(linkDef.status(), served);
        return true;
    }

    /** Waits as long as the scenario declares for the answer of a link. */
    private static void waitAsDeclared(LinkDefinition link) {
        if (link.delayMs() > 0) {
            try {
                Thread.sleep(link.delayMs());
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Records the language and the harness choice, which are part of the machine's settings. It is
     * called before the transition, and after the check: a refused step records nothing.
     */
    private void recordSettingsAnswer(String stateId, String linkName, Map<String, Object> body) {
        if (stateId.startsWith("language.")) {
            recordInterfaceLanguage(body, stateId, linkName);
        }
        if (stateId.startsWith("harness.") && ("choose".equals(linkName) || LINK_SET.equals(linkName))) {
            recordHarnessChoice(body);
        }
    }

    /**
     * Answers an act against a state left meanwhile. A request that is not offered by the current
     * state but was offered by an earlier state of this scenario is refused {@code act_not_available};
     * a request the current state offers (for example with another method) is left to the normal
     * routing, and a request never offered falls through to {@code mock_no_route}.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} if the request was answered here
     * @throws IOException on write failure
     */
    private boolean handleStaleOperatorLink(MockHttpRequest request, MockHttpResponse response) throws IOException {
        String activeStateId;
        StateDefinition state;
        synchronized (this) {
            activeStateId = this.currentStateId.get();
            state = currentScenario.get().state(activeStateId);
        }

        var requestKey = request.method().toUpperCase() + " " + request.path();
        if (WITHDRAW_STOP.equals(requestKey)) {
            // A withdrawal the state no longer offers is answered not_withdrawable by its own handler,
            // as the runtime answers it, never as an act of a state left meanwhile.
            return false;
        }
        if ("PUT".equals(request.method()) && request.path().endsWith(SEGMENT_MARK)) {
            // A mark is changed in the settings at any time, so a state that scripts the change to
            // show its refusal does not make it an act of that state.
            return false;
        }
        var offeredBy = offeredOperatorLinks.get(requestKey);
        if (offeredBy == null || offeredBy.equals(activeStateId)) {
            return false;
        }
        if (state != null && findMatchingLink(request, state) != null) {
            return false;
        }

        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_ERROR, "act_not_available");
        body.put(KEY_MESSAGE, requestKey + " belongs to the state '" + servedStateId(offeredBy) + "' left meanwhile");
        body.put(KEY_STATE, servedStateId(activeStateId));
        response.json(409, body);
        return true;
    }

    private void handleNoRoute(MockHttpRequest request, MockHttpResponse response) throws IOException {
        String activeStateId = this.currentStateId.get();
        var state = currentScenario.get().state(activeStateId);
        var offeredLinks = state != null ? new ArrayList<>(state.links().keySet()) : List.<String>of();
        var errorBody = new LinkedHashMap<String, Object>();
        errorBody.put(KEY_ERROR, "mock_no_route");
        errorBody.put(KEY_MESSAGE, "No route matched for " + request.method() + " " + request.path() + " in state '"
                + servedStateId(activeStateId) + "'");
        errorBody.put(KEY_STATE, servedStateId(activeStateId));
        errorBody.put("offered_links", offeredLinks);

        response.json(404, errorBody);
    }

    private Map.@Nullable Entry<String, LinkDefinition> findMatchingLink(MockHttpRequest request, StateDefinition state) {
        var method = request.method();
        var path = request.path();

        for (var entry : state.links().entrySet()) {
            var linkName = entry.getKey();
            var linkDef = entry.getValue();

            if (!method.equalsIgnoreCase(linkDef.method())) {
                continue;
            }
            if (matchesLinkTarget(linkDef, linkName, path, state)) {
                return entry;
            }
        }
        return null;
    }

    private boolean matchesLinkTarget(LinkDefinition linkDef, String linkName, String path, StateDefinition state) {
        if (path.equals(linkDef.href())) {
            return true;
        }
        // The operator link convention puts the id below /links/; a deeper domain path that merely
        // ends in the same word (…/reports/rep-0142/read) is not this link.
        if (path.endsWith(SEGMENT_LINKS + linkName)) {
            return true;
        }
        return matchesRepresentationLink(state, linkName, path);
    }

    private boolean matchesRepresentationLink(StateDefinition state, String linkName, String path) {
        if (!(state.representation() instanceof Map<?, ?> repMap)) {
            return false;
        }
        if (checkLinkGroup(repMap.get(KEY_LINKS), linkName, path)) {
            return true;
        }
        return checkLinkGroup(repMap.get("_links"), linkName, path);
    }

    private boolean checkLinkGroup(Object groupObj, String linkName, String path) {
        if (!(groupObj instanceof Map<?, ?> links) || !links.containsKey(linkName)) {
            return false;
        }
        var targetObj = links.get(linkName);
        if (targetObj instanceof Map<?, ?> targetMap && path.equals(targetMap.get(KEY_HREF))) {
            return true;
        }
        return path.equals(String.valueOf(targetObj));
    }

    private static @Nullable String extractPairingCode(MockHttpRequest request) {
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                if (parsed != null) {
                    var code = JsonTree.string(parsed, "code");
                    if (code != null) {
                        return code;
                    }
                }
            } catch (IOException _) {
                // Ignore parse errors from invalid body
            }
        }
        var queryString = request.query();
        if (queryString != null) {
            for (var part : queryString.split("&")) {
                if (part.startsWith("code=")) {
                    return part.substring(5);
                }
            }
        }
        return null;
    }

    private synchronized void handlePairing(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var supplied = extractPairingCode(request);
        var open = currentPairingCode;
        if (supplied == null || open == null
                || !PairingCode.normalize(open).equals(PairingCode.normalize(supplied))) {
            response.json(400, Map.of(
                    KEY_ERROR, ApiErrorCode.PAIRING_INVALID.wire(),
                    KEY_MESSAGE, "The pairing code is invalid"));
            return;
        }
        // The code is single use: it is consumed whether or not a device results from it.
        currentPairingCode = null;
        var verb = currentPairingVerb;
        currentPairingVerb = PairedDeviceResource.DEFAULT_PAIRED_BY;
        pairingVerbAsked = false;
        String label;
        synchronized (devicesLock) {
            // A device that paired before keeps the label it was given since: the answer and the event
            // name the recorded one.
            var paired = pairedDevices.stream()
                    .filter(device -> KEY_MOCK_DEVICE_1.equals(device.deviceId())).findFirst();
            label = paired.map(PairedDevice::label).orElse("Mock Browser");
            if (paired.isEmpty()) {
                pairedDevices.add(new PairedDevice(KEY_MOCK_DEVICE_1, label, KEY_LOOPBACK, Instant.now(), Instant.now()));
            }
            // One device stands for every browser that pairs with the mock. Once a code of open made it
            // the browser of this machine, the code of another device does not take that away.
            devicePairedBy.merge(KEY_MOCK_DEVICE_1, verb,
                    (known, issued) -> known == PairingVerb.OPEN ? known : issued);
        }
        var event = new DevicePairedEvent(KEY_MOCK_DEVICE_1, label, KEY_LOOPBACK);
        broadcastEvent(EVENT_DEVICE_PAIRED, event.toMap());
        response.json(200, new PairingRedemptionResponse(
                deviceSecret, KEY_MOCK_DEVICE_1, label, KEY_LOOPBACK).toMap());
    }

    private void handleIssuePairing(MockHttpRequest request, MockHttpResponse response) throws IOException {
        PairingRequest issue;
        try {
            issue = PairingRequest.fromMap(readBodyMap(request));
        } catch (JsonFormatException refused) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                    KEY_MESSAGE, Objects.requireNonNullElse(refused.getMessage(), "")));
            return;
        }
        synchronized (this) {
            // A code is issued for one verb. A request with another verb gets a new code, and the
            // code of the earlier request is no longer redeemable.
            if (pairingVerbAsked && currentPairingVerb != issue.verb() && currentPairingCode != null) {
                currentPairingCode = nextPairingCode();
            }
            currentPairingVerb = issue.verb();
            pairingVerbAsked = true;
            handleCreatePairing(response);
        }
    }

    private synchronized void handleCreatePairing(MockHttpResponse response) throws IOException {
        if (currentPairingCode == null || !PairingCode.isValid(currentPairingCode)) {
            currentPairingCode = nextPairingCode();
        }
        var code = new PairingCode(currentPairingCode);
        var resource = PairingResource.of(
                code,
                loopbackUrl() + "/pair#code=" + code.display());
        response.json(201, resource.toMap());
    }

    /**
     * Generates a fresh, deterministic pairing code, never equal to the code that is open, however that
     * one is written.
     *
     * @return the generated code, normalized without the dash
     */
    private String nextPairingCode() {
        // A scenario may write its code with the dash: the two are compared as a redemption compares them.
        var open = currentPairingCode;
        var openNormalized = open == null ? null : PairingCode.normalize(open);
        String generated;
        do {
            pairingCounter++;
            var value = pairingCounter;
            var characters = new char[PairingCode.LENGTH];
            for (var i = 0; i < PairingCode.LENGTH; i++) {
                characters[i] = PairingCode.ALPHABET.charAt((int) (value % PairingCode.ALPHABET.length()));
                value = value / PairingCode.ALPHABET.length() + 7;
            }
            generated = new String(characters);
        } while (generated.equals(openNormalized));
        return generated;
    }

    private void handleListDevices(MockHttpResponse response) throws IOException {
        var list = new ArrayList<Map<String, Object>>();
        synchronized (devicesLock) {
            for (var dev : pairedDevices) {
                var map = new LinkedHashMap<String, Object>(dev.toMap());
                map.put(KEY_PAIRED_BY, devicePairedBy.getOrDefault(
                        dev.deviceId(), PairedDeviceResource.DEFAULT_PAIRED_BY).wireValue());
                list.add(map);
            }
        }
        response.json(200, list);
    }

    private void handleRenameDevice(MockHttpRequest request, MockHttpResponse response, String path) throws IOException {
        var sub = path.substring(PATH_DEVICES_SLASH.length());
        if (sub.endsWith("/rename")) {
            sub = sub.substring(0, sub.length() - "/rename".length());
        }
        var targetId = sub;
        String newLabel = null;
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                if (parsed != null) {
                    newLabel = JsonTree.string(parsed, KEY_LABEL);
                }
            } catch (IOException _) {
                // Ignore parse errors from invalid body
            }
        }
        if (newLabel == null || newLabel.isBlank()) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "Device label must not be blank"));
            return;
        }

        PairedDevice updated = null;
        synchronized (devicesLock) {
            for (int i = 0; i < pairedDevices.size(); i++) {
                var dev = pairedDevices.get(i);
                if (dev.deviceId().equals(targetId) || String.valueOf(i + 1).equals(targetId)) {
                    updated = new PairedDevice(dev.deviceId(), newLabel, dev.pairedFrom(), dev.createdAt(), Instant.now());
                    pairedDevices.set(i, updated);
                    break;
                }
            }
        }

        if (updated != null) {
            var event = new DeviceRenamedEvent(
                    updated.deviceId(),
                    updated.label(),
                    updated.pairedFrom());
            broadcastEvent(DeviceRenamedEvent.EVENT_NAME, event.toMap());
            var body = new LinkedHashMap<String, Object>(updated.toMap());
            body.put(KEY_PAIRED_BY, devicePairedBy.getOrDefault(
                    updated.deviceId(), PairedDeviceResource.DEFAULT_PAIRED_BY).wireValue());
            response.json(200, body);
        } else {
            response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND, KEY_MESSAGE, "Device not found: " + targetId));
        }
    }

    private void handleRevokeSingleDevice(MockHttpResponse response, String path, boolean isWeb) throws IOException {
        var targetId = path.substring(PATH_DEVICES_SLASH.length());
        PairedDevice removed = null;
        synchronized (devicesLock) {
            for (int i = 0; i < pairedDevices.size(); i++) {
                var dev = pairedDevices.get(i);
                if (dev.deviceId().equals(targetId) || String.valueOf(i + 1).equals(targetId)) {
                    removed = pairedDevices.remove(i);
                    devicePairedBy.remove(removed.deviceId());
                    break;
                }
            }
        }

        if (removed != null) {
            broadcastDeviceRevoked(removed, isWeb);
            response.json(200, Map.of(KEY_STATUS, "revoked", KEY_DEVICE_ID, removed.deviceId(), KEY_LABEL, removed.label()));
        } else {
            response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND, KEY_MESSAGE, "Device not found: " + targetId));
        }
    }

    private void handleRevokeAllDevices(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var query = Objects.requireNonNullElse(request.query(), "").toLowerCase();
        boolean isOthers = query.contains("others");

        var removedList = new ArrayList<PairedDevice>();
        PairedDevice kept = null;
        synchronized (devicesLock) {
            if (isOthers && isWeb) {
                if (!pairedDevices.isEmpty()) {
                    kept = pairedDevices.getFirst();
                    for (int i = pairedDevices.size() - 1; i >= 1; i--) {
                        var removed = pairedDevices.remove(i);
                        devicePairedBy.remove(removed.deviceId());
                        removedList.add(removed);
                    }
                }
            } else {
                for (var dev : pairedDevices) {
                    devicePairedBy.remove(dev.deviceId());
                }
                removedList.addAll(pairedDevices);
                pairedDevices.clear();
            }
        }

        for (var dev : removedList) {
            broadcastDeviceRevoked(dev, isWeb);
        }

        var resp = new LinkedHashMap<String, Object>();
        resp.put(KEY_STATUS, "revoked");
        resp.put("revoked_count", removedList.size());
        resp.put("remaining_count", pairedDevices.size());
        if (kept != null) {
            resp.put("kept_label", kept.label());
        }
        response.json(200, resp);
    }

    private void broadcastDeviceRevoked(PairedDevice device, boolean isWeb) {
        var revoked = new DeviceRevokedEvent(device.deviceId(), device.label(), device.pairedFrom());
        broadcastEvent(DeviceRevokedEvent.EVENT_NAME, revoked.toMap());
        broadcastEvent(EVENT_STREAM_CLOSED, Map.of(
                KEY_REASON, StreamClosedEvent.DEVICE_REVOKED.wire(),
                KEY_CHANNEL, channelOf(isWeb),
                "revoked_at", Instant.now().toString()
        ));
    }

    private void handleCloseLanListener(MockHttpResponse response) throws IOException {
        if (!lanListenerOn) {
            response.json(409, Map.of(
                    KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                    KEY_MESSAGE, "The network listener is already closed"));
            return;
        }
        lanListenerOn = false;
        broadcastListenerChanged(ListenerState.CLOSED);
        broadcastEvent(EVENT_STREAM_CLOSED, Map.of(KEY_REASON, StreamClosedEvent.LISTENER_CLOSED.wire()));
        response.json(200, Map.of(FIELD_LAN, false, KEY_STATUS, "listener_off"));
    }

    private void handleUpdateWebConfig(MockHttpRequest request, MockHttpResponse response) throws IOException {
        boolean previousLan = lanListenerOn;
        var asked = lanAsked(request);
        if (asked.orElse(false) && refusedForTakenLanPort(response)) {
            return;
        }
        // As the daemon does it: a request that opens web access never closes the network listener in passing.
        if (lanListenerOn && asked.isPresent() && !asked.get() && enabledAskedBy(request, true)) {
            response.json(409, Map.of(KEY_ERROR, ERR_WEB_LISTENER_CONFLICT, KEY_MESSAGE,
                    "web access is enabled with lan=true on port " + effectiveWebPort() + "; disable it first"));
            return;
        }
        asked.ifPresent(on -> lanListenerOn = on);
        // Closing web access closes both listeners (03-web-server.adoc); every other body opens it.
        webAccessClosed = enabledAskedBy(request, false);
        if (webAccessClosed) {
            lanListenerOn = false;
        }
        if (previousLan != lanListenerOn) {
            broadcastListenerChanged(lanListenerOn ? ListenerState.OPEN : ListenerState.CLOSED);
        }
        response.json(200, webObject());
    }

    /** @return the {@code web} object as every read of it serves it: closed web access is closed in all of them */
    private Map<String, Object> webObject() {
        var web = new LinkedHashMap<String, Object>();
        web.put(FIELD_ENABLED, !webAccessClosed);
        web.put(FIELD_LAN, lanListenerOn);
        web.put("port", effectiveWebPort());
        web.put("open", !webAccessClosed);
        return web;
    }

    /**
     * @param request the request that sets the {@code web} object
     * @param enabled the value asked for
     * @return whether the body names {@code enabled} with that value; a body that names none or cannot
     *         be read asks for neither, and opens web access as before
     */
    private static boolean enabledAskedBy(MockHttpRequest request, boolean enabled) {
        try {
            var body = JsonTree.asObject(JsonTree.parse(request.body()));
            return body != null && Boolean.valueOf(enabled).equals(body.get(FIELD_ENABLED));
        } catch (IOException _) {
            return false;
        }
    }

    /**
     * @param request the request that sets the {@code web} object
     * @return what the body asks of the LAN listener, or nothing when it names no {@code lan} or
     *         cannot be read, which keeps the listener as it is
     */
    private static Optional<Boolean> lanAsked(MockHttpRequest request) {
        if (request.body().length == 0) {
            return Optional.empty();
        }
        try {
            var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
            return parsed != null && parsed.containsKey(FIELD_LAN)
                    ? Optional.of(Boolean.TRUE.equals(parsed.get(FIELD_LAN)))
                    : Optional.empty();
        } catch (IOException _) {
            return Optional.empty();
        }
    }

    /**
     * Refuses the opening of the LAN listener through the {@code web} object while the state holds a
     * taken port, as the listener's own {@code PUT} does.
     *
     * @param response the response
     * @return {@code true} when the refusal was written
     * @throws IOException on write failure
     */
    private boolean refusedForTakenLanPort(MockHttpResponse response) throws IOException {
        var runtime = currentRuntimeFixture();
        if (runtime != null && runtime.get(FIXTURE_LAN_CONFLICT) instanceof Map<?, ?> conflict) {
            broadcastListenerChanged(ListenerState.PORT_OCCUPIED);
            response.json(409, Map.of(KEY_ERROR, ERR_WEB_LISTENER_CONFLICT, KEY_MESSAGE,
                    String.valueOf(conflict.get(KEY_MESSAGE))));
            return true;
        }
        return false;
    }

    private Map<String, Object> cliOnly(String act) {
        return Map.of(KEY_ERROR, ERR_CLI_ONLY, KEY_MESSAGE, act + " is a CLI-only act");
    }

    private void handleConnectionStatus(MockHttpResponse response) throws IOException {
        var resp = new LinkedHashMap<String, Object>();
        // The flags follow the state the listeners' own entries are built from: a closed listener
        // is not open here either, and serves no address.
        if (!webAccessClosed) {
            resp.put("loopback_url", loopbackUrl());
        }
        resp.put("loopback_open", !webAccessClosed);
        resp.put("lan_enabled", lanListenerOn);
        resp.put(FIELD_LAN_PORT, lanListenerPort);
        if (lanListenerOn) {
            resp.put("lan_url", lanListenerUrl());
            resp.put(FIELD_LAN_FINGERPRINT, CONST_LAN_FINGERPRINT);
        }
        synchronized (devicesLock) {
            resp.put("paired_devices_count", pairedDevices.size());
        }
        resp.put(FIELD_ONBOARDED, isMachineOnboarded());
        resp.put("listeners", listenerMaps());
        response.json(200, resp);
    }

    private List<Map<String, Object>> listenerMaps() {
        var port = effectiveWebPort();
        var loopback = new ListenerResource(ListenerKind.LOOPBACK,
                webAccessClosed ? ListenerState.CLOSED : ListenerState.OPEN, port,
                webAccessClosed ? null : loopbackUrl(), null);
        var lan = new ListenerResource(
                ListenerKind.LAN,
                lanListenerOn ? ListenerState.OPEN : ListenerState.CLOSED,
                lanListenerPort,
                lanListenerOn ? lanListenerUrl() : null,
                lanListenerOn ? CONST_LAN_FINGERPRINT : null);
        return List.of(loopback.toMap(), lan.toMap());
    }

    private void handleOpenLanListener(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var requestedPort = extractLanPort(request);
        var liveLoopbackPort = effectiveWebPort();
        if (requestedPort == liveLoopbackPort) {
            broadcastListenerChanged(ListenerState.PORT_OCCUPIED, requestedPort);
            response.json(409, Map.of(
                    KEY_ERROR, ERR_WEB_LISTENER_CONFLICT,
                    KEY_MESSAGE, "Port " + liveLoopbackPort + " is held by the loopback listener"));
            return;
        }
        lanListenerPort = requestedPort;
        lanListenerOn = true;
        // Opening the network listener opens the loopback one too and writes web.enabled: true
        // (03-web-server.adoc), so web access that was closed is open again.
        webAccessClosed = false;
        broadcastListenerChanged(ListenerState.OPEN);
        var resp = new LinkedHashMap<String, Object>();
        resp.put(FIELD_ENABLED, true);
        resp.put("port", lanListenerPort);
        resp.put("host", CONST_LAN_HOST);
        resp.put("fingerprint", CONST_LAN_FINGERPRINT);
        resp.put("url", lanListenerUrl());
        response.json(200, resp);
    }

    private int extractLanPort(MockHttpRequest request) {
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                var port = parsed != null ? JsonTree.integer(parsed, "port") : null;
                if (port != null && port > 0) {
                    return port;
                }
            } catch (IOException _) {
                // Ignore invalid body and keep the default port
            }
        }
        return DEFAULT_LAN_PORT;
    }

    private void handleStoreCredential(MockHttpResponse response, String path) throws IOException {
        var key = path.substring(PATH_CREDENTIALS.length());
        response.json(200, WebCredentialResource.stored(key).toMap());
    }

    /**
     * Serves one recorded credential entry as the terminal reads it before a rotate or a status
     * ({@code GET /api/v1/credentials/{key}}): its provider, its kind, its expiry, and the store it
     * is written to, never the secret.
     *
     * @param response the response to write
     * @param path     the request path
     * @return whether the request addressed a recorded entry
     * @throws IOException on write failure
     */
    private boolean handleCredentialGet(MockHttpResponse response, String path) throws IOException {
        var key = path.substring(PATH_CREDENTIALS.length());
        synchronized (onboardingLock) {
            for (var credential : machineCredentials) {
                if (!key.equals(credential.get("key"))) {
                    continue;
                }
                var body = new LinkedHashMap<String, Object>();
                body.put("key", key);
                body.put(KEY_STATUS, "present");
                if (credential.get(KEY_PROVIDER) != null) {
                    body.put(KEY_PROVIDER, credential.get(KEY_PROVIDER));
                }
                if (credential.get(KEY_KIND) != null) {
                    body.put(KEY_KIND, credential.get(KEY_KIND));
                }
                body.put(CredentialStatusResource.FIELD_STORE, servedStore(machineCredentialStore).wire());
                if (credential.get(KEY_EXPIRES_IN_DAYS) != null) {
                    body.put(KEY_EXPIRES_IN_DAYS, credential.get(KEY_EXPIRES_IN_DAYS));
                }
                body.put(KEY_EXPIRED, Boolean.TRUE.equals(credential.get(KEY_EXPIRED)));
                response.json(200, body);
                return true;
            }
        }
        response.json(404, Map.of(KEY_ERROR, "credential_unknown"));
        return true;
    }

    /**
     * @param store the recorded store, {@code os} or {@code file}
     * @return the store as the status of a credential names it; the mock's machine is a Mac
     */
    private static WebCredentialResource.Store servedStore(String store) {
        return STORE_OS.equals(store) ? WebCredentialResource.Store.KEYCHAIN
                : WebCredentialResource.Store.FILE;
    }

    private void broadcastListenerChanged(ListenerState state) {
        var event = new ListenerChangedEvent(ListenerKind.LAN, state, lanListenerPort);
        broadcastEvent(EVENT_LISTENER_CHANGED, event.toMap());
    }

    private void broadcastListenerChanged(ListenerState state, int port) {
        var event = new ListenerChangedEvent(ListenerKind.LAN, state, port);
        broadcastEvent(EVENT_LISTENER_CHANGED, event.toMap());
    }

    private int effectiveWebPort() {
        return webPort > 0 ? webPort : 7420;
    }

    private String loopbackUrl() {
        return "http://127.0.0.1:" + effectiveWebPort();
    }

    private String lanListenerUrl() {
        return "https://" + CONST_LAN_HOST + ":" + lanListenerPort;
    }

    /**
     * Whether the machine's onboarding has completed, as the connection status reports it: read from
     * the status the mock serves, with the reading every client applies to it
     * ({@link RuntimeEntryResource}), so the two answers can never disagree. A scenario that serves
     * no status object answers onboarded.
     *
     * @return whether the machine is onboarded
     * @throws IOException when the served status does not decode
     */
    private boolean isMachineOnboarded() throws IOException {
        var route = activeRoute("GET", PATH_STATUS);
        if (route == null || !(route.representation() instanceof Map<?, ?> map)) {
            return true;
        }
        return RuntimeEntryResource.fromMap(servedStatus(map)).onboarded();
    }

    private boolean handleDeviceRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var path = request.path();
        return switch (request.method()) {
            case "GET" -> handleGetDeviceRoutes(request, response, isWeb);
            case METHOD_POST -> handlePostDeviceRoutes(request, response, path, isWeb);
            case "PATCH", "PUT" -> handlePutDeviceRoutes(request, response, path, isWeb);
            case METHOD_DELETE -> handleDeleteDeviceRoutes(request, response, path, isWeb);
            default -> false;
        };
    }

    private boolean handleGetDeviceRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var path = request.path();
        if (PATH_DEVICES.equals(path)) {
            handleListDevices(response);
            return true;
        }
        if (path.startsWith(PATH_CREDENTIALS)) {
            if (isWeb) {
                response.json(403, Map.of(KEY_ERROR, "operator_only"));
                return true;
            }
            return handleCredentialGet(response, path);
        }
        if (PATH_CONNECTION_STATUS.equals(path)) {
            handleConnectionStatus(response);
            return true;
        }
        if (PATH_WEB.equals(path)) {
            response.json(200, webObject());
            return true;
        }
        return false;
    }

    private boolean handlePostDeviceRoutes(MockHttpRequest request, MockHttpResponse response, String path, boolean isWeb) throws IOException {
        if ("/api/v1/web/pairings".equals(path)) {
            if (isWeb) {
                response.json(403, cliOnly("Issuing a pairing code"));
                return true;
            }
            handleIssuePairing(request, response);
            return true;
        }
        if (path.startsWith(PATH_DEVICES_SLASH)) {
            handleRenameDevice(request, response, path);
            return true;
        }
        return false;
    }

    private boolean handlePutDeviceRoutes(MockHttpRequest request, MockHttpResponse response, String path, boolean isWeb) throws IOException {
        if (PATH_LAN_LISTENER.equals(path)) {
            return handleLanListenerPut(request, response, isWeb);
        }
        if (path.startsWith(PATH_CREDENTIALS)) {
            return handleCredentialPut(request, response, path);
        }
        if (path.startsWith(PATH_DEVICES_SLASH)) {
            handleRenameDevice(request, response, path);
            return true;
        }
        if (PATH_WEB.equals(path)) {
            handleUpdateWebConfig(request, response);
            return true;
        }
        return false;
    }

    private boolean handleLanListenerPut(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        if (isWeb) {
            response.json(403, cliOnly("Opening the network listener"));
            return true;
        }
        var runtime = currentRuntimeFixture();
        if (runtime != null && runtime.get(FIXTURE_LAN_CONFLICT) instanceof Map<?, ?> conflict) {
            broadcastListenerChanged(ListenerState.PORT_OCCUPIED, extractLanPort(request));
            response.json(409, Map.of(KEY_ERROR, ERR_WEB_LISTENER_CONFLICT, KEY_MESSAGE,
                    String.valueOf(conflict.get(KEY_MESSAGE))));
            return true;
        }
        var override = currentScenario.get().route("PUT", PATH_LAN_LISTENER);
        if (override != null) {
            handleRouteWithDynamicStatus(override, PATH_LAN_LISTENER, response);
            if (override.status() == 409) {
                broadcastListenerChanged(ListenerState.PORT_OCCUPIED, extractLanPort(request));
            }
            return true;
        }
        handleOpenLanListener(request, response);
        return true;
    }

    private boolean handleCredentialPut(MockHttpRequest request, MockHttpResponse response, String path)
            throws IOException {
        var runtime = currentRuntimeFixture();
        if (runtime != null && Boolean.TRUE.equals(runtime.get(ERR_LOOPBACK_ONLY))) {
            response.json(403, Map.of(KEY_ERROR, ERR_LOOPBACK_ONLY, KEY_MESSAGE,
                    "A credential is entered on the loopback listener only"));
            return true;
        }
        var override = currentScenario.get().route("PUT", path);
        if (override != null) {
            handleRouteWithDynamicStatus(override, path, response);
            return true;
        }
        recordRotatedCredential(request, path);
        leaveTokenStateFor(path.substring(PATH_CREDENTIALS.length()));
        handleStoreCredential(response, path);
        return true;
    }

    /**
     * @param request the request
     * @param path    the credential path
     */
    private void recordRotatedCredential(MockHttpRequest request, String path) {
        var key = path.substring(PATH_CREDENTIALS.length());
        var body = readBodyMap(request);
        var kind = JsonTree.string(body, KEY_KIND);
        synchronized (onboardingLock) {
            for (var credential : machineCredentials) {
                if (!key.equals(credential.get("key"))) {
                    continue;
                }
                if (kind != null && !kind.isBlank()) {
                    credential.put(KEY_KIND, kind);
                }
                credential.put(KEY_EXPIRED, false);
                credential.remove(KEY_EXPIRES_IN_DAYS);
                return;
            }
        }
    }

    private boolean handleDeleteDeviceRoutes(MockHttpRequest request, MockHttpResponse response, String path, boolean isWeb) throws IOException {
        if (path.startsWith(PATH_DEVICES_SLASH)) {
            handleRevokeSingleDevice(response, path, isWeb);
            return true;
        }
        if (PATH_DEVICES.equals(path)) {
            handleRevokeAllDevices(request, response, isWeb);
            return true;
        }
        if (PATH_LAN_LISTENER.equals(path)) {
            handleCloseLanListener(response);
            return true;
        }
        return false;
    }

    private boolean handleDesignerRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var path = request.path();
        String projectId = null;
        String sub;
        if (path.startsWith(PATH_WORKFLOWS)) {
            sub = path.substring(PATH_WORKFLOWS.length());
        } else if (path.startsWith(PREFIX_PROJECTS)) {
            var rest = path.substring(PREFIX_PROJECTS.length());
            var marker = rest.indexOf(SEGMENT_WORKFLOWS);
            if (marker <= 0) {
                return false;
            }
            projectId = rest.substring(0, marker);
            if (projectId.isEmpty() || projectId.contains("/")) {
                return false;
            }
            sub = rest.substring(marker + SEGMENT_WORKFLOWS.length());
        } else {
            return false;
        }
        return dispatchDesignerSub(request, response, sub, projectId, isWeb);
    }

    private boolean dispatchDesignerSub(MockHttpRequest request, MockHttpResponse response, String sub,
            @Nullable String projectId, boolean isWeb) throws IOException {
        var method = request.method();
        if (sub.isEmpty()) {
            return serveDesignerUnits(response, method, projectId);
        }
        if (SEGMENT_CATALOGUE.equals(sub)) {
            return serveDesignerCatalogue(response, method, projectId);
        }
        if (SEGMENT_VALIDATE.equals(sub)) {
            if (!METHOD_POST.equals(method)) {
                return false;
            }
            handleDesignerValidate(request, response);
            return true;
        }
        if (!sub.startsWith("/")) {
            return false;
        }
        return dispatchDesignerUnit(request, response, sub.substring(1), projectId, method, isWeb);
    }

    private boolean serveDesignerUnits(MockHttpResponse response, String method, @Nullable String projectId)
            throws IOException {
        if (!"GET".equals(method)) {
            return false;
        }
        var units = projectId == null ? designer.machineUnits() : designer.projectUnits(projectId);
        response.json(200, units.stream().map(WorkflowUnit::toMap).toList());
        return true;
    }

    private boolean serveDesignerCatalogue(MockHttpResponse response, String method,
            @Nullable String projectId)
            throws IOException {
        if (!"GET".equals(method)) {
            return false;
        }
        var catalogue = projectId == null ? designer.machineCatalogue() : designer.projectCatalogue(projectId);
        response.json(200, catalogue.toMap());
        return true;
    }

    private boolean dispatchDesignerUnit(MockHttpRequest request, MockHttpResponse response, String unit,
            @Nullable String projectId, String method, boolean isWeb) throws IOException {
        if (unit.isEmpty() || unit.contains("/")) {
            response.json(400, unitNameInvalid(unit));
            return true;
        }
        var target = projectId == null ? DesignerRegistry.MACHINE : projectId;
        if ("PUT".equals(method)) {
            handleDesignerPlace(request, response, unit, target, isWeb);
            return true;
        }
        if (METHOD_DELETE.equals(method)) {
            handleDesignerRemove(request, response, unit, target, isWeb);
            return true;
        }
        return false;
    }

    private static boolean isValidUnitName(@Nullable String unit) {
        return unit != null && UNIT_NAME.matcher(unit).matches() && !unit.contains("..");
    }

    private static Map<String, Object> unitNameInvalid(@Nullable String unit) {
        return Map.of(KEY_ERROR, ERR_UNIT_NAME_INVALID, KEY_MESSAGE,
                "The name is not a unit name in the canonical grammar", FIELD_UNIT, unit == null ? "" : unit);
    }

    private void handleDesignerValidate(MockHttpRequest request, MockHttpResponse response) throws IOException {
        WorkflowValidationRequest validationRequest;
        try {
            validationRequest = WorkflowValidationRequest.fromMap(readBodyMap(request));
        } catch (IOException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "the text is required"));
            return;
        }
        response.json(200, designer.validate(validationRequest).toMap());
    }

    private void handleDesignerPlace(MockHttpRequest request, MockHttpResponse response, String unit,
            String target, boolean isWeb) throws IOException {
        if (!isValidUnitName(unit)) {
            response.json(400, unitNameInvalid(unit));
            return;
        }
        var body = readBodyMap(request);
        var text = JsonTree.string(body, FIELD_TEXT);
        if (text == null) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "the text is required"));
            return;
        }
        Map<String, Object> refusal;
        UnitPlacingResult placed = null;
        synchronized (this) {
            refusal = designerPlaceRefusal(unit, target, body);
            if (refusal == null) {
                var project = DesignerRegistry.MACHINE.equals(target) ? null : target;
                var result = designer.validate(new WorkflowValidationRequest(text,
                        JsonTree.string(body, FIELD_UNIT_KIND), unit, project,
                        JsonTree.string(body, FIELD_DIGEST)));
                if (result.valid()) {
                    placed = designer.place(unit, target, text, JsonTree.string(body, FIELD_AUTHOR),
                            JsonTree.string(body, FIELD_RELEASE));
                } else {
                    var resultMap = result.toMap();
                    var payload = new LinkedHashMap<String, Object>();
                    payload.put(KEY_ERROR, ERR_UNIT_INVALID);
                    payload.put(KEY_MESSAGE, "the unit does not validate against its target");
                    payload.put(FIELD_FINDINGS, resultMap.get(FIELD_FINDINGS));
                    payload.put("stages", resultMap.get("stages"));
                    refusal = payload;
                }
            }
        }
        if (refusal != null) {
            response.json(409, refusal);
            return;
        }
        broadcastEvent(EventName.WORKFLOW_UNIT_PUT.wire(), unitEvent(unit, target, isWeb));
        response.json(200, placed.toMap());
    }

    private @Nullable Map<String, Object> designerPlaceRefusal(String unit, String target,
            Map<String, Object> body) {
        var existing = designer.findUnit(target, unit);
        if (existing != null && WorkflowUnit.GROUP_COMPILED_ONLY.equals(existing.group())) {
            return Map.of(KEY_ERROR, ERR_UNIT_NOT_DESIGNABLE, KEY_MESSAGE,
                    unit + " is compiled only and can never be replaced");
        }
        if (DesignerRegistry.MACHINE.equals(target) && designer.enrolledProjects().isEmpty()) {
            return Map.of(KEY_ERROR, ERR_NO_PROJECT_TO_COMPOSE, KEY_MESSAGE,
                    "No project is enrolled: a unit for this machine is placed once a project exists");
        }
        var level = DesignerRegistry.MACHINE.equals(target)
                ? WorkflowUnit.LEVEL_MACHINE : WorkflowUnit.LEVEL_PROJECT;
        var atTarget = existing != null
                ? existing.levels().stream().filter(entry -> entry.level().equals(level))
                .findFirst().orElse(null)
                : null;
        if (atTarget != null) {
            var bodyDigest = JsonTree.string(body, FIELD_DIGEST);
            var currentDigest = atTarget.digest();
            if (!currentDigest.isBlank() && !currentDigest.equals(bodyDigest)) {
                return Map.of(KEY_ERROR, ERR_CONFLICT, KEY_MESSAGE,
                        unit + " changed since the comparison", KEY_CURRENT, existing.toMap());
            }
        }
        return null;
    }

    /**
     * @param unit   the unit that was put or deleted
     * @param target the level it belongs to: the machine, or a project by its id
     * @param isWeb  whether the act came from the web app
     * @return the members of {@code workflow.unit_put} and {@code workflow.unit_deleted}
     */
    private static Map<String, Object> unitEvent(String unit, String target, boolean isWeb) {
        var machine = DesignerRegistry.MACHINE.equals(target);
        return CatalogueEvents.members(FIELD_UNIT, unit, KEY_LEVEL, machine ? DesignerRegistry.MACHINE : KEY_PROJECT,
                KEY_PROJECT_ID, machine ? null : target, KEY_CHANNEL, channelOf(isWeb));
    }

    private static String channelOf(boolean isWeb) {
        return isWeb ? CHANNEL_WEB : CHANNEL_CLI;
    }

    private void handleDesignerRemove(MockHttpRequest request, MockHttpResponse response, String unit,
            String target, boolean isWeb) throws IOException {
        if (!isValidUnitName(unit)) {
            response.json(400, unitNameInvalid(unit));
            return;
        }
        var body = readBodyMap(request);
        Map<String, Object> refusal = null;
        UnitPlacingResult removed = null;
        synchronized (this) {
            var existing = designer.findUnit(target, unit);
            var level = DesignerRegistry.MACHINE.equals(target)
                    ? WorkflowUnit.LEVEL_MACHINE : WorkflowUnit.LEVEL_PROJECT;
            var atTarget = existing != null
                    ? existing.levels().stream().filter(entry -> entry.level().equals(level))
                    .findFirst().orElse(null)
                    : null;
            if (existing != null && WorkflowUnit.GROUP_COMPILED_ONLY.equals(existing.group())) {
                refusal = Map.of(KEY_ERROR, ERR_UNIT_NOT_DESIGNABLE, KEY_MESSAGE,
                        unit + " is compiled only and can never be removed");
            } else if (existing == null || atTarget == null) {
                refusal = Map.of(KEY_ERROR, ERR_UNIT_NOT_DESIGNABLE, KEY_MESSAGE,
                        unit + " has no copy at this level");
            } else {
                var digest = JsonTree.string(body, FIELD_DIGEST);
                if (digest == null || !digest.equals(atTarget.digest())) {
                    refusal = Map.of(KEY_ERROR, ERR_CONFLICT, KEY_MESSAGE,
                            unit + " changed since it was read", KEY_CURRENT, existing.toMap());
                } else {
                    removed = designer.remove(unit, target);
                }
            }
        }
        if (refusal != null) {
            response.json(409, refusal);
            return;
        }
        broadcastEvent(EventName.WORKFLOW_UNIT_DELETED.wire(), unitEvent(unit, target, isWeb));
        response.json(200, removed.toMap());
    }

    /**
     * Seeds the stateful control fixtures from the active scenario's runtime fixture. The fixture is
     * declared by the scenario ({@code facts.runtime.control}) so a case state shows its own plans,
     * epics, holds, and settings; a scenario that declares none has no control state. Its chats are
     * seeded by {@link #initDefaultChats()}.
     */
    private void initDefaultControl() {
        synchronized (controlLock) {
            controlPlanStates.clear();
            controlPlanPausePoints.clear();
            controlPlanOverrides.clear();
            controlPlanActionSeq.clear();
            controlPlanEpics.clear();
            controlEpicStates.clear();
            controlEpicAuto.clear();
            controlEpicScope.clear();
            controlEpicRunning.clear();
            controlEpicOverlap.clear();
            controlHolds.clear();
            controlObservedChanges.clear();
            controlSettingsRevisions.clear();
            controlSettings.clear();
            controlEpics.clear();
            controlEpicRowStates.clear();
            controlReviews.clear();
            controlArchiveChecks.clear();
            planQueuedRevisions.clear();
            planAppliedVersions.clear();
            planRevisionOrigins.clear();
            planPhases.clear();
            planActivities.clear();

            var control = fixtureObject(startRuntimeFixture(), FIXTURE_CONTROL);
            if (control == null) {
                return;
            }
            var seed = readControlSeed(control);
            controlPlanStates.putAll(seed.planStates());
            controlPlanPausePoints.putAll(seed.pausePoints());
            controlPlanEpics.putAll(seed.planEpics());
            controlEpicStates.putAll(seed.epicStates());
            controlEpicAuto.putAll(seed.epicAuto());
            controlEpicScope.putAll(seed.epicScope());
            controlEpicRunning.putAll(seed.epicRunning());
            controlEpicOverlap.putAll(seed.epicOverlap());
            controlHolds.putAll(seed.holds());
            controlObservedChanges.addAll(seed.observedChanges());
            controlSettingsRevisions.putAll(seed.settingsRevisions());
            controlSettings.putAll(seed.settings());
            controlEpics.putAll(seed.epics());
            controlReviews.putAll(seed.reviews());
            controlArchiveChecks.putAll(seed.archiveChecks());
        }
    }

    /**
     * The parsed control fixture, kept apart from the engine maps so a candidate scenario can be
     * read (and refused) before the active scenario's state is cleared.
     */
    private record ControlSeed(
    Map<String, String> planStates,
    Map<String, String> pausePoints,
    Map<String, String> planEpics,
    Map<String, String> epicStates,
    Map<String, Boolean> epicAuto,
    Map<String, Integer> epicScope,
    Map<String, Integer> epicRunning,
    Map<String, Integer> epicOverlap,
    Map<String, HoldRecord> holds,
    Set<String> observedChanges,
    Map<String, Integer> settingsRevisions,
    Map<String, Map<String, PlanSettingsValue>> settings,
    Map<String, EpicResource> epics,
    Map<String, ReviewResource> reviews,
    Map<String, ArchiveCheck> archiveChecks) {
    }

    /** Reads each control plan's state, epic and pause point; a plan without plan_id fails the load. */
    private static void readPlanControl(Map<String, Object> control, Map<String, String> planStates,
            Map<String, String> pausePoints, Map<String, String> planEpics) {
        for (var plan : fixtureObjects(control, KEY_PLANS, "facts.runtime.control.plans")) {
            var planId = JsonTree.string(plan, KEY_PLAN_ID);
            if (planId == null || planId.isBlank()) {
                throw new IllegalStateException("facts.runtime.control.plans names a plan without plan_id");
            }
            var state = JsonTree.string(plan, KEY_STATE);
            planStates.put(planId, state != null ? state : ACTIVITY_RUNNING);
            var epicId = JsonTree.string(plan, KEY_EPIC_ID);
            if (epicId != null) {
                planEpics.put(planId, epicId);
            }
            var pausePoint = JsonTree.string(plan, "pause_point");
            if (pausePoint != null) {
                pausePoints.put(planId, pausePoint);
            }
        }
    }

    /**
     * Reads an epic's control resource and its archive check, each when its fixture member is present. The
     * epic's {@code time} is a member of the resource, read and served by {@link EpicResource}.
     */
    private static void readEpicResources(Map<String, Object> epic, String epicId, Map<String, EpicResource> epics,
            Map<String, ArchiveCheck> archiveChecks) {
        var path = PATH_CONTROL_EPICS + epicId + ".resource";
        var resource = fixtureObject(epic, "resource", path);
        if (resource != null) {
            epics.put(epicId, readFixture(() -> EpicResource.fromMap(resource), path));
        }
        var archiveCheck = fixtureObject(epic, "archive_check",
                PATH_CONTROL_EPICS + epicId + ".archive_check");
        if (archiveCheck != null) {
            archiveChecks.put(epicId, readFixture(() -> ArchiveCheck.fromMap(archiveCheck),
                    PATH_CONTROL_EPICS + epicId + ".archive_check"));
        }
    }

    /** Reads an epic's reviews by register, when its fixture carries them; each must be an object. */
    private static void readEpicReviews(Map<String, Object> epic, String epicId,
            Map<String, ReviewResource> reviews) {
        if (!epic.containsKey("reviews")) {
            return;
        }
        var epicReviews = JsonTree.asObject(epic.get("reviews"));
        if (epicReviews == null) {
            throw new IllegalStateException(PATH_CONTROL_EPICS + epicId
                    + ".reviews must be an object");
        }
        epicReviews.forEach((register, value) -> {
            var map = JsonTree.asObject(value);
            if (map == null) {
                throw new IllegalStateException(PATH_CONTROL_EPICS + epicId
                        + ".reviews." + register + " must be an object");
            }
            reviews.put(reviewKey(epicId, String.valueOf(register)),
                    readFixture(() -> ReviewResource.fromMap(map),
                            PATH_CONTROL_EPICS + epicId + ".reviews." + register));
        });
    }

    private static ControlSeed readControlSeed(Map<String, Object> control) {
        var planStates = new LinkedHashMap<String, String>();
        var pausePoints = new LinkedHashMap<String, String>();
        var planEpics = new LinkedHashMap<String, String>();
        readPlanControl(control, planStates, pausePoints, planEpics);

        var epicStates = new LinkedHashMap<String, String>();
        var epicAuto = new LinkedHashMap<String, Boolean>();
        var epicScope = new LinkedHashMap<String, Integer>();
        var epicRunning = new LinkedHashMap<String, Integer>();
        var epicOverlap = new LinkedHashMap<String, Integer>();
        var epics = new LinkedHashMap<String, EpicResource>();
        var archiveChecks = new LinkedHashMap<String, ArchiveCheck>();
        var reviews = new LinkedHashMap<String, ReviewResource>();
        for (var epic : fixtureObjects(control, KEY_EPICS, "facts.runtime.control.epics")) {
            var epicId = JsonTree.string(epic, KEY_EPIC_ID);
            if (epicId == null || epicId.isBlank()) {
                throw new IllegalStateException("facts.runtime.control.epics names an epic without epic_id");
            }
            var state = JsonTree.string(epic, KEY_STATE);
            epicStates.put(epicId, state != null ? state : ACTIVITY_RUNNING);
            epicAuto.put(epicId, Boolean.TRUE.equals(epic.get(KEY_AUTO_START)));
            var scope = JsonTree.integer(epic, SCOPE_KEY);
            if (scope != null) {
                // An epic whose control entry omits the scope keeps its resource's scope.
                epicScope.put(epicId, scope);
            }
            epicRunning.put(epicId, intMember(epic, ACTIVITY_RUNNING));
            epicOverlap.put(epicId, intMember(epic, FIELD_OVERLAP_MAX_FILES));

            readEpicResources(epic, epicId, epics, archiveChecks);
            readEpicReviews(epic, epicId, reviews);
        }

        var holds = new LinkedHashMap<String, HoldRecord>();
        for (var hold : fixtureObjects(control, "holds", "facts.runtime.control.holds")) {
            var holdRecord = readFixture(() -> HoldRecord.fromMap(hold), "facts.runtime.control.holds");
            holds.put(holdKey(holdRecord.subjectId(), holdRecord.holdId()), holdRecord);
        }
        var observedChanges = readObservedChanges(control, holds);

        var settingsRevisions = new LinkedHashMap<String, Integer>();
        var settings = new LinkedHashMap<String, Map<String, PlanSettingsValue>>();
        for (var entry : fixtureObjects(control, "settings", "facts.runtime.control.settings")) {
            var planId = JsonTree.string(entry, KEY_PLAN_ID);
            if (planId == null || planId.isBlank()) {
                throw new IllegalStateException("facts.runtime.control.settings names no plan_id");
            }
            var settingsRecord = readFixture(() -> PlanSettingsRecord.fromMap(entry),
                    "facts.runtime.control.settings." + planId);
            settingsRevisions.put(planId, settingsRecord.revision());
            var values = new LinkedHashMap<String, PlanSettingsValue>();
            settingsRecord.values().forEach(value -> values.put(value.aspect(), value));
            settings.put(planId, values);
        }

        return new ControlSeed(planStates, pausePoints, planEpics, epicStates, epicAuto, epicScope,
                epicRunning, epicOverlap, holds, observedChanges, settingsRevisions, settings, epics, reviews,
                archiveChecks);
    }

    /**
     * Reads which overdue holds an observation releases: {@code observed_changes} lists the ids of the
     * holds whose awaited object has changed since the wait last looked, so {@code observe_now}
     * releases those and keeps every other hold.
     *
     * @param control the control fixture
     * @param holds   the holds the fixture declares, by their key
     * @return the keys of the holds an observation releases
     * @throws IllegalStateException when the member is no array of hold ids, or names a hold the fixture
     *                               does not declare
     */
    private static Set<String> readObservedChanges(Map<String, Object> control, Map<String, HoldRecord> holds) {
        if (!control.containsKey(KEY_OBSERVED_CHANGES)) {
            return Set.of();
        }
        if (!(control.get(KEY_OBSERVED_CHANGES) instanceof List<?> listed)) {
            throw new IllegalStateException(PATH_OBSERVED_CHANGES + " must be an array of hold ids");
        }
        var keys = new HashSet<String>();
        for (var element : listed) {
            var key = holds.entrySet().stream()
                    .filter(entry -> entry.getValue().holdId().equals(element))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(PATH_OBSERVED_CHANGES
                            + " names a hold the fixture does not declare: " + element));
            keys.add(key);
        }
        return keys;
    }

    /**
     * @param control the control fixture
     * @return the chats the fixture declares under {@code chats}, each as {@code GET …/chat} reads it
     * @throws IllegalStateException if a chat does not read, or two chats share a subject or an id: the
     *                               registry holds one chat per subject, so the later one would replace
     *                               the earlier one silently
     */
    private static List<ChatResource> readChatSeeds(Map<String, Object> control) {
        var chats = new ArrayList<ChatResource>();
        var subjects = new HashSet<ChatSubject>();
        var ids = new HashSet<String>();
        for (var chat : fixtureObjects(control, "chats", PATH_CONTROL_CHATS)) {
            var read = readFixture(() -> ChatResource.fromMap(chat), PATH_CONTROL_CHATS);
            if (!subjects.add(read.subject())) {
                throw new IllegalStateException("Malformed " + PATH_CONTROL_CHATS + ": the subject "
                        + read.subject().kind().wireValue() + " '" + read.subject().id() + "' has two chats");
            }
            if (!ids.add(read.id())) {
                throw new IllegalStateException("Malformed " + PATH_CONTROL_CHATS + ": the chat id '"
                        + read.id() + "' is named twice");
            }
            chats.add(read);
        }
        return chats;
    }

    /**
     * Seeds every chat from the active state: the chats of its control fixture, and the ended work
     * the start fixture names, whose chats are about the archived record. Runs after the start
     * registry is seeded, so the ended work is the state's.
     */
    private void initDefaultChats() {
        var control = fixtureObject(startRuntimeFixture(), FIXTURE_CONTROL);
        var chats = control != null ? readChatSeeds(control) : List.<ChatResource>of();
        chatRegistry.seed(new ChatRegistry.Seed(chats, startRegistry.endedSubjects()));
    }

    /**
     * @param fixture the runtime fixture, may be {@code null}
     * @return the marks the fixture declares under {@code identity_marks}, none when it names none
     * @throws IllegalStateException when a declared mark is one the mock would refuse as a choice
     */
    private static MockIdentityMarks.Seed readIdentityMarkSeed(@Nullable Map<String, Object> fixture) {
        var declared = fixtureObject(fixture, FIXTURE_IDENTITY_MARKS);
        return new MockIdentityMarks.Seed(readIdentityMarks(declared, FIXTURE_PROJECTS, false),
                readIdentityMarks(declared, KEY_EPICS, true));
    }

    private static Map<String, IdentityMark> readIdentityMarks(@Nullable Map<String, Object> declared, String key,
            boolean epic) {
        var path = PATH_RUNTIME_FACTS + FIXTURE_IDENTITY_MARKS + "." + key;
        var members = fixtureObject(declared, key, path);
        var marks = new LinkedHashMap<String, IdentityMark>();
        if (members != null) {
            members.forEach((id, value) -> {
                var mark = MockIdentityMarks.requested(value, epic);
                if (mark == null) {
                    throw new IllegalStateException(path + "." + id + " is no identity mark");
                }
                marks.put(id, mark);
            });
        }
        return marks;
    }

    private static String reviewKey(String epicId, String register) {
        return epicId + ":" + register;
    }

    private static int intMember(Map<String, Object> map, String key) {
        var value = JsonTree.integer(map, key);
        return value != null ? value : 0;
    }

    /**
     * Reads and refuses the candidate scenario's runtime fixture without activating it, so a
     * malformed fixture cannot leave the engine half-switched.
     *
     * @param scenario the candidate scenario
     */
    private static void validateRuntimeFixture(Scenario scenario) {
        var fixture = startRuntimeFixtureOf(scenario);
        if (fixture == null) {
            return;
        }
        validateFixtureMembers(fixture);
    }

    /**
     * Refuses the remembered consents of a runtime fixture that cannot be seeded: a record that cannot
     * be read, a consent of a project whose kind the contract does not know, and an id two records
     * name, because a withdrawal is addressed to one record by its id.
     *
     * @param fixture the merged runtime fixture
     */
    private static void validateConsentFixtures(Map<String, Object> fixture) {
        var ids = new HashSet<String>();
        for (var consent : fixtureObjects(fixture, FIXTURE_CONSENTS)) {
            readFixture(() -> ConsentRecord.fromMap(consent), PATH_CONSENTS);
            refuseRepeatedConsentId(consent, ids, PATH_CONSENTS);
        }
        for (var consent : fixtureObjects(fixture, FIXTURE_PROJECT_CONSENTS)) {
            // Read here as it is seeded later, so a kind it cannot seed refuses the scenario before the switch.
            var declared = readFixture(() -> ConsentRecord.fromMap(consent), PATH_PROJECT_CONSENTS);
            if (declared.knownKind() == null) {
                throw new IllegalStateException("Malformed " + PATH_PROJECT_CONSENTS + ": no consent kind "
                        + declared.kind());
            }
            refuseRepeatedConsentId(consent, ids, PATH_PROJECT_CONSENTS);
        }
    }

    private static void refuseRepeatedConsentId(Map<String, Object> consent, Set<String> ids, String path) {
        var id = JsonTree.string(consent, KEY_CONSENT_ID);
        if (id != null && !ids.add(id)) {
            throw new IllegalStateException("Malformed " + path + ": two consents name the id " + id);
        }
    }

    /**
     * Refuses one runtime fixture's malformed members, so a jump can be validated before it seeds
     * the engine.
     *
     * @param fixture the merged runtime fixture
     */
    private static void validateFixtureMembers(Map<String, Object> fixture) {
        var control = fixtureObject(fixture, FIXTURE_CONTROL);
        List<ChatResource> chats = List.of();
        if (control != null) {
            readControlSeed(control);
            chats = readChatSeeds(control);
        }
        validateDecisionChatBindings(chats, List.copyOf(readDecisionSeeds(fixture).values()));
        for (var cut : fixtureObjects(fixture, FIXTURE_DECOMPOSITIONS)) {
            readFixture(() -> EpicDecomposition.fromMap(cut), "facts.runtime.decompositions");
        }
        for (var report : fixtureObjects(fixture, FIXTURE_REPORTS)) {
            readFixture(() -> ReportItem.fromMap(report), "facts.runtime.reports");
        }
        validateConsentFixtures(fixture);
        for (var report : fixtureObjects(fixture, FIXTURE_COMPLETION_REPORTS)) {
            readFixture(() -> PlanCompletionReport.fromMap(report), PATH_COMPLETION_REPORTS);
        }
        for (var project : fixtureObjects(fixture, FIXTURE_PROJECTS)) {
            readFixture(() -> EnrolledProject.fromMap(project), "facts.runtime.projects");
            readProjectWork(project);
        }
        readIdentityMarkSeed(fixture);
        for (var changes : fixtureObjects(fixture, FIXTURE_PLAN_CHANGES)) {
            var answer = readFixture(() -> PlanChangesAnswer.fromMap(changes), PATH_PLAN_CHANGES);
            if (!(answer instanceof PlanChangesCaptured)) {
                continue;
            }
            for (var content : fixtureObjects(changes, FIXTURE_CONTENTS, PATH_PLAN_CHANGES_CONTENTS)) {
                readFixture(() -> PlanChangeFile.fromMap(content), PATH_PLAN_CHANGES_CONTENTS);
            }
        }
        for (var beingAdded : fixtureObjects(fixture, FIXTURE_BEING_ADDED)) {
            readFixture(() -> BeingAddedProject.fromMap(beingAdded), "facts.runtime.being_added");
        }
        if (fixture.containsKey(FIXTURE_DEVICES)) {
            readFixture(() -> DeviceListResource.fromTree(fixture.get(FIXTURE_DEVICES)), "facts.runtime.devices");
        }
    }

    /**
     * @param fixture the runtime fixture, or {@code null} where the state has none
     * @return the decisions of the fixture by the path each is read at
     * @throws IllegalStateException where one is malformed or does not say which scope asked it
     */
    private static Map<String, DecisionEnvelope> readDecisionSeeds(@Nullable Map<String, Object> fixture) {
        var seeds = new LinkedHashMap<String, DecisionEnvelope>();
        for (var entry : fixtureObjects(fixture, FIXTURE_DECISIONS)) {
            var decision = readFixture(() -> DecisionEnvelope.fromMap(entry), PATH_DECISIONS);
            seeds.put(readFixture(() -> pathOf(decision), PATH_DECISIONS), decision);
        }
        return seeds;
    }

    private static void validateDecisionChatBindings(List<ChatResource> chats, List<DecisionEnvelope> decisions) {
        for (var chat : chats) {
            if (chat.subject().kind() == ChatSubjectKind.DECISION) {
                validateDecisionChatBinding(chat.subject().id(), decisions);
            }
        }
    }

    private static void validateDecisionChatBinding(String subjectId, List<DecisionEnvelope> decisions) {
        var slash = subjectId.indexOf('/');
        if (slash <= 0 || slash == subjectId.length() - 1) {
            return;
        }
        var subjectScope = subjectId.substring(0, slash);
        var questionId = subjectId.substring(slash + 1);
        var asking = decisions.stream().filter(decision -> decision.id().equals(questionId))
                .map(MockRuntimeEngine::scopeIdOf).toList();
        if (!asking.isEmpty() && !asking.contains(subjectScope)) {
            throw new IllegalStateException("Malformed " + PATH_CONTROL_CHATS + ": decision chat '"
                    + subjectId + "' names the scope '" + subjectScope + "', but decision '" + questionId
                    + "' is asked by '" + String.join("', '", asking) + "'");
        }
    }

    /**
     * Reads a fixture with a {@code pm-api} codec, refusing a malformed fixture with the fixture
     * path so the failure names the scenario data rather than an anonymous parse error.
     *
     * @param reader the codec call
     * @param path   the fixture path for the failure message
     * @param <T>    the decoded type
     * @return the decoded fixture
     */
    private static <T> T readFixture(FixtureSupplier<T> reader, String path) {
        try {
            return reader.get();
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Malformed " + path + ": " + e.getMessage(), e);
        }
    }

    @FunctionalInterface
    private interface FixtureSupplier<T> {

        /**
         * @return the decoded fixture
         * @throws IOException if the fixture is not the contract's shape
         */
        T get() throws IOException;
    }

    private void recordStartEvent(StartRegistry.StartEvent event) {
        if (!EventName.SCOPE_STARTED.wire().equals(event.name())) {
            return;
        }
        var id = JsonTree.string(event.data(), KEY_ID);
        var projectId = JsonTree.string(event.data(), KEY_PROJECT_ID);
        var title = JsonTree.string(event.data(), KEY_TITLE);
        if (id == null) {
            return;
        }
        if (PlanStartResult.KIND_EPIC.equals(JsonTree.string(event.data(), KEY_KIND))) {
            startedEpics.put(id, new StartedEpic(title != null ? title : id, projectId, Instant.now()));
            synchronized (startLock) {
                startedEpicIds.add(id);
            }
        } else if (projectId != null) {
            startedPlans.put(id, new StartedPlan(title != null ? title : id, projectId));
            synchronized (startLock) {
                startedPlanIds.add(id);
            }
        }
    }

    private void initDefaultStart() {
        synchronized (startLock) {
            startedPlanIds.clear();
            startedPlans.clear();
            startedEpicIds.clear();
            startedEpics.clear();
            intakeDraftCounter = 0;
            gitSourceCounter = 0;
            localChangePreviews.clear();
            capturedProjects.clear();
        }
        startRegistry.init(currentScenario.get(), fixtureStateId.get());
    }

    private void initDefaultLessonSource() {
        synchronized (lessonSourceLock) {
            lessonSourceSeeds.clear();
            lessonSourceSeeds.put(CONST_PM_MCP_CLIENTS, new ArrayList<>(List.of(
                    new LessonSeed(UPSTREAM_LESSON, "Retire lessons when a plan lands",
                            "A landed plan retires the lessons it claimed; any other ending releases them.",
                            Instant.parse("2026-10-14T15:36:00Z"), CONST_FIX_RELAY,
                            List.of("src/main/java/de/planmarshall/Lesson.java",
                                    "de.planmarshall.store.LessonStore#retire"),
                            List.of(), false, null, null, false),
                    new LessonSeed("les-0009", "Keep the lesson store append-only",
                            "The lesson store is append-only; a retirement is a record, never a rewrite.",
                            Instant.parse("2026-10-13T09:12:00Z"), CONST_RELAY_AUTH_V2,
                            List.of("src/main/java/de/planmarshall/store/LessonStore.java",
                                    LESSON_OLD_STORE_FILE),
                            List.of(new LessonPremiseEvidence(PremiseEvidenceKind.FILE,
                                            LESSON_OLD_STORE_FILE,
                                            LESSON_OLD_STORE_FILE, "a1b2c3d"),
                                    new LessonPremiseEvidence(PremiseEvidenceKind.SYMBOL,
                                            "de.planmarshall.store.OldStore#rewrite", null, "a1b2c3d")),
                            false, null, null, false),
                    new LessonSeed("les-0011", "Wire the cache with an ETag",
                            "Every cached read carries an ETag so a stale entry is recognized.",
                            Instant.parse("2026-10-10T11:00:00Z"), "cache-rewrite",
                            List.of("src/main/java/de/planmarshall/http/Cache.java"),
                            List.of(), false, null, "cache-rewrite", false),
                    new LessonSeed("les-0012", "Drop the legacy portal",
                            "The legacy portal was removed with the release.",
                            Instant.parse("2026-10-08T08:00:00Z"), CONST_RELAY_AUTH_V2,
                            List.of(), List.of(), false, null, null, true)
            )));
            lessonSourceSeeds.put(CONST_PM_MCP_CORE, new ArrayList<>(List.of(
                    new LessonSeed("les-0021", "Seed the store with its digest",
                            "A store is seeded with the digest of the records it holds.",
                            Instant.parse("2026-10-12T10:00:00Z"), CONST_PM_MCP_CORE,
                            List.of("src/main/java/de/planmarshall/store/Seeded.java"),
                            List.of(), false, null, null, false)
            )));
        }
    }

    private boolean handleLessonSourceRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        if (!path.startsWith(PREFIX_PROJECTS)) {
            return false;
        }
        var rest = path.substring(PREFIX_PROJECTS.length());
        if (METHOD_POST.equals(request.method()) && rest.endsWith(ACTION_LESSON_RELEASE)) {
            var project = rest.substring(0, rest.length() - ACTION_LESSON_RELEASE.length());
            return !project.isEmpty() && !project.contains("/") && releaseLesson(request, response, project);
        }
        var marker = rest.indexOf(SEGMENT_LESSON_SOURCES);
        if (marker <= 0) {
            return false;
        }
        var projectId = rest.substring(0, marker);
        if (projectId.isEmpty() || projectId.contains("/")) {
            return false;
        }
        var sub = rest.substring(marker + SEGMENT_LESSON_SOURCES.length());
        if (sub.isEmpty()) {
            if (!"GET".equals(request.method())) {
                return false;
            }
            handleListUnclaimedLessons(response, projectId);
            return true;
        }
        if (!sub.startsWith("/")) {
            return false;
        }
        var tail = sub.substring(1);
        var slash = tail.lastIndexOf('/');
        if (slash <= 0 || slash == tail.length() - 1) {
            return false;
        }
        if (!METHOD_POST.equals(request.method())) {
            return false;
        }
        var lessonId = tail.substring(0, slash);
        var action = tail.substring(slash + 1);
        return switch (action) {
            case "premise-check" -> {
                handlePremiseCheck(response, projectId, lessonId);
                yield true;
            }
            case "claim" -> {
                handleClaimLesson(request, response, projectId, lessonId);
                yield true;
            }
            case "retire" -> {
                handleRetireLesson(request, response, projectId, lessonId);
                yield true;
            }
            default -> false;
        };
    }

    private void handleListUnclaimedLessons(MockHttpResponse response, String projectId) throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var lessons = new ArrayList<UnclaimedLessonSummary>();
        synchronized (lessonSourceLock) {
            var seeds = lessonSourceSeeds.getOrDefault(projectId, List.of());
            for (var seed : seeds) {
                if (seed.unclaimed()) {
                    lessons.add(seed.toSummary());
                }
            }
        }
        lessons.sort(Comparator.comparing(UnclaimedLessonSummary::recordedAt).reversed());
        response.json(200, Map.of(KEY_LESSONS, lessons.stream().map(UnclaimedLessonSummary::toMap).toList()));
    }

    private void handlePremiseCheck(MockHttpResponse response, String projectId, String lessonId)
            throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var seed = findLesson(projectId, lessonId);
        if (seed == null) {
            response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND, KEY_LESSON_ID, lessonId,
                    KEY_MESSAGE, MESSAGE_NO_LESSON + projectId));
            return;
        }
        var result = new LessonPremiseCheckResult(lessonId, premiseStatus(seed), seed.evidence(),
                seed.premiseCause());
        response.json(200, result.toMap());
    }

    /**
     * Serves the project's act {@code lesson_release}, which names its lesson in the body and renders the issue
     * body of it. {@code les-0007} is the one about a shipped component; every
     * other lesson is about its project and refused.
     */
    private boolean releaseLesson(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        if (!gateAllows(projectId, response)) {
            return true;
        }
        var body = parseBody(request.body());
        var lessonId = body == null ? null : JsonTree.string(body, KEY_LESSON_ID);
        if (lessonId == null || lessonId.isBlank()) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "The act names no lesson_id."));
            return true;
        }
        answerRelease(response, projectId, lessonId);
        return true;
    }

    private void answerRelease(MockHttpResponse response, String projectId, String lessonId) throws IOException {
        var seed = findLesson(projectId, lessonId);
        if (seed == null) {
            response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND, KEY_LESSON_ID, lessonId,
                    KEY_MESSAGE, MESSAGE_NO_LESSON + projectId));
            return;
        }
        if (seed.retired() || !UPSTREAM_LESSON.equals(lessonId)) {
            var refused = new LinkedHashMap<>(new LessonReleaseResult(lessonId, LessonReleaseResult.STATUS_REFUSED,
                    null, seed.retired() ? "unavailable" : "audience_mismatch", List.of()).toMap());
            refused.put(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire());
            response.json(409, refused);
            return;
        }
        response.json(200, new LessonReleaseResult(lessonId, LessonReleaseResult.STATUS_RELEASED,
                "Component: plan-marshall:lesson-cleanup\nPlan: " + seed.citingPlanId()
                        + "\nTool version: 0.1.0\n\n" + seed.title() + "\n\n" + seed.summary(),
                null, List.of()).toMap());
    }

    private void handleClaimLesson(MockHttpRequest request, MockHttpResponse response, String projectId,
            String lessonId) throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var bodyMap = readBodyObject(request);
        LessonClaimRequest claim;
        try {
            claim = LessonClaimRequest.fromMap(bodyMap.isEmpty()
                    ? Map.of(KEY_PROJECT_ID, projectId, KEY_LESSON_ID, lessonId)
                    : withDefaults(bodyMap, projectId, lessonId));
        } catch (IOException | IllegalArgumentException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                    KEY_MESSAGE, "The claim request could not be read"));
            return;
        }
        synchronized (lessonSourceLock) {
            var seeds = lessonSourceSeeds.get(projectId);
            var index = indexOfLesson(seeds, lessonId);
            if (index < 0) {
                response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND, KEY_LESSON_ID, lessonId,
                        KEY_MESSAGE, MESSAGE_NO_LESSON + projectId));
                return;
            }
            var seed = seeds.get(index);
            if (seed.retired()) {
                refuseClaim(response, lessonId, REASON_LESSON_RETIRED);
                return;
            }
            if (seed.claimedBy() != null) {
                refuseClaim(response, lessonId, REASON_LESSON_CLAIMED_ELSEWHERE);
                return;
            }
            if (!LessonPremiseCheckResult.STATUS_HOLDS.equals(premiseStatus(seed)) && !claim.isUseAnyway()) {
                refuseClaim(response, lessonId, REASON_LESSON_PREMISE_BROKEN);
                return;
            }
            var planId = JsonTree.string(bodyMap, KEY_PLAN_ID);
            if (planId == null || planId.isBlank()) {
                planId = "lesson-" + lessonId;
            }
            seeds.set(index, seed.claimedBy(planId));
            response.json(200, new LessonClaimResult(lessonId, LessonClaimResult.STATUS_CLAIMED, planId).toMap());
        }
    }

    private void handleRetireLesson(MockHttpRequest request, MockHttpResponse response, String projectId,
            String lessonId) throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var bodyMap = readBodyObject(request);
        synchronized (lessonSourceLock) {
            var seeds = lessonSourceSeeds.get(projectId);
            var index = indexOfLesson(seeds, lessonId);
            if (index < 0) {
                response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND, KEY_LESSON_ID, lessonId,
                        KEY_MESSAGE, MESSAGE_NO_LESSON + projectId));
                return;
            }
            var seed = seeds.get(index);
            if (!seed.retired()) {
                seeds.set(index, seed.retiredNow());
            }
        }
        var reason = JsonTree.string(bodyMap, KEY_REASON);
        response.json(200, new LessonRetirementNotice(lessonId, true, reason).toMap());
    }

    private void refuseClaim(MockHttpResponse response, String lessonId, String reason) throws IOException {
        // the lesson's state no longer offers the claim; the reason names why
        response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(), KEY_REASON, reason,
                KEY_LESSON_ID, lessonId));
    }

    private static Map<String, Object> withDefaults(Map<String, Object> bodyMap, String projectId,
            String lessonId) {
        bodyMap.putIfAbsent(KEY_PROJECT_ID, projectId);
        bodyMap.putIfAbsent(KEY_LESSON_ID, lessonId);
        return bodyMap;
    }

    private @Nullable LessonSeed findLesson(String projectId, String lessonId) {
        synchronized (lessonSourceLock) {
            var seeds = lessonSourceSeeds.get(projectId);
            var index = indexOfLesson(seeds, lessonId);
            return index < 0 ? null : seeds.get(index);
        }
    }

    private static int indexOfLesson(@Nullable List<LessonSeed> seeds, String lessonId) {
        if (seeds == null) {
            return -1;
        }
        for (var i = 0; i < seeds.size(); i++) {
            if (seeds.get(i).lessonId().equals(lessonId)) {
                return i;
            }
        }
        return -1;
    }

    private static String premiseStatus(LessonSeed seed) {
        if (seed.premiseUnavailable()) {
            return LessonPremiseCheckResult.STATUS_UNAVAILABLE;
        }
        return seed.evidence().isEmpty() ? LessonPremiseCheckResult.STATUS_HOLDS
                : LessonPremiseCheckResult.STATUS_BROKEN;
    }

    private record LessonSeed(
    String lessonId,
    String title,
    String summary,
    Instant recordedAt,
    String citingPlanId,
    List<String> symbolsCited,
    List<LessonPremiseEvidence> evidence,
    boolean premiseUnavailable,
    @Nullable String premiseCause,
    @Nullable String claimedBy,
    boolean retired
    ) {

        boolean unclaimed() {
            return claimedBy == null && !retired;
        }

        UnclaimedLessonSummary toSummary() {
            return new UnclaimedLessonSummary(lessonId, title, summary, recordedAt, citingPlanId, symbolsCited);
        }

        LessonSeed claimedBy(String planId) {
            return new LessonSeed(lessonId, title, summary, recordedAt, citingPlanId, symbolsCited, evidence,
                    premiseUnavailable, premiseCause, planId, retired);
        }

        LessonSeed retiredNow() {
            return new LessonSeed(lessonId, title, summary, recordedAt, citingPlanId, symbolsCited, evidence,
                    premiseUnavailable, premiseCause, claimedBy, true);
        }
    }

    /**
     * Seeds the epic decomposition fixtures from the active scenario's runtime fixture
     * ({@code facts.runtime.decompositions}), so the draft, its checks, and its later changes are
     * declarative.
     */
    private void initDefaultDecomposition() {
        synchronized (decompositionLock) {
            clearDecompositions();
            seedDecompositions(startRuntimeFixture());
            if (decompositions.isEmpty()) {
                // The start scenarios have no decomposition of their own: a started epic shows the
                // canonical draft the running-work scenario declares, the fixture every scenario
                // carried before the consolidation.
                seedDecompositions(defaultRuntimeFixture());
            }
        }
    }

    private void seedDecompositions(@Nullable Map<String, Object> fixture) {
        for (var cut : fixtureObjects(fixture, FIXTURE_DECOMPOSITIONS)) {
            var decomposition = readFixture(() -> EpicDecomposition.fromMap(cut),
                    "facts.runtime.decompositions");
            setDecomposition(decomposition.epicId(), decomposition);
        }
    }

    /**
     * @return the runtime fixture of the scenario the default fixtures live in, or {@code null}
     */
    private @Nullable Map<String, Object> defaultRuntimeFixture() {
        if (StandardScenarios.RUNNING_WORK.equals(currentScenario.get().name())) {
            return null;
        }
        var scenario = registry.resolve(StandardScenarios.RUNNING_WORK + ScenarioRegistry.STATE_SEPARATOR
                + BASE_FIXTURE_STATE);
        return runtimeFixtureOf(scenario, scenario.start());
    }

    /** A decomposition path cut into its project, its epic and its act (empty for the plain read). */
    private record DecompositionPath(String projectId, String epicId, String action) {
    }

    /** Cuts a decomposition path; null when the path is no decomposition path of a project's epic. */
    private static @Nullable DecompositionPath decompositionPathOf(String path) {
        if (!path.startsWith(PREFIX_PROJECTS)) {
            return null;
        }
        var action = "";
        var base = path;
        for (var candidate : List.of(SUFFIX_DECOMPOSITION_CHECK, SUFFIX_DECOMPOSITION_INSTRUCT,
                SUFFIX_DECOMPOSITION_COMMIT)) {
            if (path.endsWith(candidate)) {
                action = candidate.substring(PATH_DECOMPOSITION.length() + 1);
                base = path.substring(0, path.length() - candidate.length());
                break;
            }
        }
        if (action.isEmpty()) {
            if (!path.endsWith(PATH_DECOMPOSITION)) {
                return null;
            }
            base = path.substring(0, path.length() - PATH_DECOMPOSITION.length());
        }
        var rest = base.substring(PREFIX_PROJECTS.length());
        var marker = rest.indexOf(SEGMENT_EPICS);
        if (marker < 0) {
            return null;
        }
        return new DecompositionPath(rest.substring(0, marker), rest.substring(marker + SEGMENT_EPICS.length()),
                action);
    }

    private boolean handleDecompositionRoutes(MockHttpRequest request, MockHttpResponse response)
            throws IOException {
        var decompositionPath = decompositionPathOf(request.path());
        if (decompositionPath == null) {
            return false;
        }
        var projectId = decompositionPath.projectId();
        var epicId = decompositionPath.epicId();
        if (projectId.isBlank() || epicId.isBlank()) {
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, "No epic in the request"));
            return true;
        }
        if (!Set.of(CONST_PM_MCP_CLIENTS, CONST_PM_MCP_CORE).contains(projectId)) {
            response.json(404, Map.of(KEY_ERROR, ERR_PROJECT_NOT_ENROLLED, KEY_MESSAGE, "Unknown project: " + projectId));
            return true;
        }
        return dispatchDecomposition(request, response, decompositionPath);
    }

    /** Runs the decomposition act the path names when the method fits it; false when it does not. */
    private boolean dispatchDecomposition(MockHttpRequest request, MockHttpResponse response,
            DecompositionPath decompositionPath) throws IOException {
        var projectId = decompositionPath.projectId();
        var epicId = decompositionPath.epicId();
        var action = decompositionPath.action();
        var expectedMethod = action.isEmpty() ? "GET" : METHOD_POST;
        if (!expectedMethod.equals(request.method())) {
            return false;
        }
        switch (action) {
            case "" -> handleGetDecomposition(response, projectId, epicId);
            case "check" -> handleCheckDecomposition(response, projectId, epicId);
            case "instruct" -> handleInstructDecomposition(request, response, projectId, epicId);
            case COMMIT -> handleCommitDecomposition(response, projectId, epicId);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void handleGetDecomposition(MockHttpResponse response, String projectId, String epicId)
            throws IOException {
        synchronized (decompositionLock) {
            var decomposition = decompositions.get(epicId);
            if (decomposition == null) {
                response.json(404, Map.of(KEY_ERROR, decompositionMissingCode(epicId),
                        KEY_MESSAGE, MESSAGE_NO_DECOMPOSITION + epicId, KEY_PROJECT_ID, projectId));
                return;
            }
            // The cut is served with the findings of its current shape, so both clients show the
            // conflicts before the operator agrees; the check endpoint persists them.
            var withFindings = new EpicDecomposition(epicId, decomposition.status(), decomposition.revision(),
                    decomposition.workstreams(), DecompositionValidator.validate(decomposition.workstreams()));
            response.json(200, withFindings.toMap());
        }
    }

    private void handleCheckDecomposition(MockHttpResponse response, String projectId, String epicId)
            throws IOException {
        EpicDecomposition updated;
        synchronized (decompositionLock) {
            var current = decompositions.get(epicId);
            if (current == null) {
                updated = null;
            } else {
                var findings = DecompositionValidator.validate(current.workstreams());
                var status = findings.isEmpty() ? DecompositionState.REVIEW : DecompositionState.CHECK;
                updated = new EpicDecomposition(epicId, status, current.revision(), current.workstreams(), findings);
                setDecomposition(epicId, updated);
            }
        }
        if (updated == null) {
            response.json(404, Map.of(KEY_ERROR, decompositionMissingCode(epicId),
                    KEY_MESSAGE, MESSAGE_NO_DECOMPOSITION + epicId, KEY_PROJECT_ID, projectId));
            return;
        }
        broadcastDecompositionChanged(epicId, projectId, updated.status());
        response.json(200, updated.toMap());
    }

    private void handleInstructDecomposition(MockHttpRequest request, MockHttpResponse response, String projectId,
            String epicId) throws IOException {
        var bodyMap = readBodyObject(request);
        DecompositionInstructRequest instruct;
        try {
            instruct = DecompositionInstructRequest.fromMap(bodyMap);
        }
        catch (IOException | IllegalArgumentException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "The instruction could not be read"));
            return;
        }
        var missingDecomposition = false;
        var missingScope = false;
        EpicDecomposition updated = null;
        synchronized (decompositionLock) {
            var current = decompositions.get(epicId);
            if (current == null) {
                missingDecomposition = true;
            } else if (instruct.action() == InstructAction.ADD) {
                updated = applyAdd(current, instruct);
                setDecomposition(epicId, updated);
            } else {
                var targetId = instruct.planId() != null ? instruct.planId() : firstOpenPlanId(current);
                if (targetId == null || current.plan(targetId) == null) {
                    missingScope = true;
                } else {
                    updated = applyRewrite(current, targetId, instruct.instruction());
                    setDecomposition(epicId, updated);
                }
            }
        }
        if (missingDecomposition) {
            response.json(404, Map.of(KEY_ERROR, decompositionMissingCode(epicId),
                    KEY_MESSAGE, MESSAGE_NO_DECOMPOSITION + epicId, KEY_PROJECT_ID, projectId));
            return;
        }
        if (missingScope) {
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND,
                    KEY_MESSAGE, "No plan to change: " + instruct.planId()));
            return;
        }
        var built = Objects.requireNonNull(updated);
        broadcastDecompositionChanged(epicId, projectId, built.status());
        response.json(200, built.toMap());
    }

    private static EpicDecomposition applyRewrite(EpicDecomposition current, String planId, String instruction) {
        var workstreams = new ArrayList<WorkstreamRecord>();
        for (var workstream : current.workstreams()) {
            var plans = new ArrayList<StagedPlanRecord>();
            for (var plan : workstream.stagedPlans()) {
                plans.add(plan.planId().equals(planId) ? rewritePlan(plan, instruction) : plan);
            }
            workstreams.add(new WorkstreamRecord(workstream.id(), workstream.name(), workstream.description(),
                    workstream.order(), plans));
        }
        return new EpicDecomposition(current.epicId(), DecompositionState.READ_BACK, current.revision(),
                workstreams, current.findings());
    }

    private static EpicDecomposition applyAdd(EpicDecomposition current, DecompositionInstructRequest instruct) {
        var workstreams = new ArrayList<WorkstreamRecord>(current.workstreams());
        if (workstreams.isEmpty()) {
            workstreams.add(new WorkstreamRecord(WORKSTREAM_FIRST, WORKSTREAM_NEW_WORK, null, 1, List.of()));
        }
        var lastIndex = workstreams.size() - 1;
        var last = workstreams.get(lastIndex);
        var planId = uniqueAddedPlanId(current, instruct.instruction());
        var newPlan = new StagedPlanRecord(planId, planId, instruct.instruction(),
                surfaceHint(instruct.instruction(), planId), List.of(), StagedPlanRecord.STATUS_NEW, null);
        var plans = new ArrayList<>(last.stagedPlans());
        plans.add(newPlan);
        workstreams.set(lastIndex, new WorkstreamRecord(last.id(), last.name(), last.description(),
                last.order(), plans));
        return new EpicDecomposition(current.epicId(), DecompositionState.READ_BACK, current.revision(),
                workstreams, current.findings());
    }

    private static StagedPlanRecord rewritePlan(StagedPlanRecord plan, String instruction) {
        var surface = surfaceHint(instruction, plan.planId());
        var resulting = surface.isEmpty() ? plan.expectedSurface() : surface;
        return new StagedPlanRecord(plan.planId(), plan.title(), instruction, resulting, plan.dependencies(),
                StagedPlanRecord.STATUS_CHANGED, null);
    }

    private static List<String> surfaceHint(@Nullable String instruction, String planId) {
        if (instruction == null) {
            return List.of();
        }
        String chosen = null;
        var lastIndex = -1;
        for (var module : List.of(CONST_PM_API, CONST_PM_RELAY, CONST_PM_MCP_CLIENTS, CONST_PM_MCP_CORE)) {
            var index = instruction.lastIndexOf(module);
            if (index > lastIndex) {
                lastIndex = index;
                chosen = module;
            }
        }
        return chosen == null ? List.of() : List.of(chosen + "/src/" + planId);
    }

    private static String uniqueAddedPlanId(EpicDecomposition current, @Nullable String instruction) {
        var base = instruction != null && instruction.contains("docs") ? CONST_RELAY_DOCS : "relay-plan";
        var candidate = base;
        var suffix = 1;
        while (current.plan(candidate) != null) {
            suffix++;
            candidate = base + "-" + suffix;
        }
        return candidate;
    }

    private static @Nullable String firstOpenPlanId(EpicDecomposition current) {
        for (var workstream : current.workstreams()) {
            for (var plan : workstream.stagedPlans()) {
                if (!plan.isDropped() && !plan.isLocked()) {
                    return plan.planId();
                }
            }
        }
        return null;
    }

    private void handleCommitDecomposition(MockHttpResponse response, String projectId, String epicId)
            throws IOException {
        var missing = false;
        List<DecompositionCheckFinding> blockedFindings = null;
        EpicDecomposition committed = null;
        synchronized (decompositionLock) {
            var current = decompositions.get(epicId);
            if (current == null) {
                missing = true;
            } else {
                var findings = DecompositionValidator.validate(current.workstreams());
                if (findings.stream().anyMatch(finding -> finding.severity() == CheckSeverity.ERROR)) {
                    blockedFindings = findings;
                } else {
                    var revision = current.revision() + 1;
                    committed = new EpicDecomposition(epicId, DecompositionState.COMMIT, revision,
                            current.workstreams(), findings);
                    setDecomposition(epicId, committed);
                }
            }
        }
        if (missing) {
            response.json(404, Map.of(KEY_ERROR, decompositionMissingCode(epicId),
                    KEY_MESSAGE, MESSAGE_NO_DECOMPOSITION + epicId, KEY_PROJECT_ID, projectId));
            return;
        }
        if (blockedFindings != null) {
            // Agree is not offered while a check fails (design "Starting Work", the decomposition)
            response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(), KEY_PROJECT_ID, projectId,
                    KEY_EPIC_ID, epicId, FIELD_FINDINGS,
                    blockedFindings.stream().map(DecompositionCheckFinding::toMap).toList()));
            return;
        }
        var committedResult = Objects.requireNonNull(committed);
        var launchable = committedResult.stagedPlanCount();
        broadcastDecompositionChanged(epicId, projectId, DecompositionState.COMMIT);
        response.json(200, new DecompositionCommitResult(DecompositionCommitResult.STATUS_COMMITTED,
                committedResult.revision(), launchable).toMap());
    }

    /**
     * Announces the draft's new state on the epic's stream ({@code epic.decomposition_changed}); a
     * client reads the draft again for what the state holds.
     */
    private void broadcastDecompositionChanged(String epicId, String projectId, DecompositionState state) {
        broadcastEvent(EventName.EPIC_DECOMPOSITION_CHANGED.wire(), CatalogueEvents.withOwn(
                Map.of(KEY_STATE, state.wireValue()), Map.of(KEY_EPIC_ID, epicId, KEY_PROJECT_ID, projectId)));
    }

    /**
     * Serves the identity marks: the proposal a form reads before the choice, and the change of a
     * project's or an epic's mark in its settings. The route and member names are the clients'
     * candidate contract until the daemon owner confirms them.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} when the request is one of the mark routes
     * @throws IOException on write failure
     */
    private boolean handleIdentityMarkRoutes(MockHttpRequest request, MockHttpResponse response)
            throws IOException {
        var path = request.path();
        if ("GET".equals(request.method()) && PATH_IDENTITY_PROPOSAL.equals(path)) {
            handleIdentityMarkProposal(request, response);
            return true;
        }
        if (!"PUT".equals(request.method()) || !path.endsWith(SEGMENT_MARK)) {
            return false;
        }
        var subject = path.substring(0, path.length() - SEGMENT_MARK.length());
        if (subject.startsWith(PREFIX_PROJECTS)) {
            handleSetProjectMark(request, response, subject.substring(PREFIX_PROJECTS.length()));
            return true;
        }
        if (subject.startsWith(PATH_EPICS_PREFIX)) {
            handleSetEpicMark(request, response, subject.substring(PATH_EPICS_PREFIX.length()));
            return true;
        }
        return false;
    }

    /**
     * A proposal for a project, or with a {@code title} for an epic of that project. An {@code epic_id}
     * names the epic the proposal is for: its own pair and tone are then not among the taken ones, so
     * the settings of an epic that holds a mark are offered that mark again.
     */
    private void handleIdentityMarkProposal(MockHttpRequest request, MockHttpResponse response)
            throws IOException {
        String projectId;
        String title;
        String epicId;
        try {
            projectId = queryParameter(request, KEY_PROJECT_ID);
            title = queryParameter(request, KEY_TITLE);
            epicId = queryParameter(request, KEY_EPIC_ID);
        } catch (IllegalArgumentException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                    KEY_MESSAGE, "The query has malformed percent-encoding"));
            return;
        }
        if (projectId == null || projectId.isBlank()) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "project_id is required"));
            return;
        }
        // The epic the proposal is for, where the read names one: its own pair and tone are not taken.
        var ownEpic = epicId == null || epicId.isBlank() ? null : epicId;
        var proposal = title == null || title.isBlank()
                ? MockIdentityMarks.proposeProject(projectId, otherActiveProjects(projectId))
                : MockIdentityMarks.proposeEpic(title, otherActiveEpics(projectId, ownEpic));
        response.json(200, proposal.toMap());
    }

    private void handleSetProjectMark(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        var requested = readBodyObject(request);
        synchronized (projectsLock) {
            if (enrolledProjects.stream().noneMatch(project -> project.projectId().equals(projectId))) {
                sendProjectNotFound(response, projectId);
                return;
            }
            if (!takeProjectMark(response, projectId, requested)) {
                return;
            }
            var body = new LinkedHashMap<String, Object>();
            body.put(KEY_PROJECT_ID, projectId);
            IdentityMark.write(body, IdentityMark.MEMBER, identityMarks.project(projectId));
            response.json(200, body);
        }
    }

    /**
     * Takes the mark a request chose for a project.
     *
     * @param response  the response a refusal is written to
     * @param projectId the project the mark is for
     * @param value     the mark the request names, or {@code null} when it names none
     * @return {@code false} when the mark was refused and the response is written
     * @throws IOException on write failure
     */
    private boolean takeProjectMark(MockHttpResponse response, String projectId, @Nullable Object value)
            throws IOException {
        if (value == null) {
            return true;
        }
        var mark = MockIdentityMarks.requested(value, false);
        if (mark == null) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, MESSAGE_MARK_UNUSABLE));
            return false;
        }
        synchronized (projectsLock) {
            var refusal = MockIdentityMarks.refusal(projectId, mark, otherActiveProjects(projectId));
            if (refusal != null) {
                response.json(409, refusal);
                return false;
            }
            identityMarks.setProject(projectId, mark);
        }
        broadcastProjectMark(projectId);
        return true;
    }

    private void handleSetEpicMark(MockHttpRequest request, MockHttpResponse response, String epicId)
            throws IOException {
        var mark = MockIdentityMarks.requested(readBodyObject(request), true);
        if (mark == null) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, MESSAGE_MARK_UNUSABLE));
            return;
        }
        String projectId;
        synchronized (controlLock) {
            projectId = projectOfEpic(epicId);
            if (projectId == null) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, epicNotFound(epicId)));
                return;
            }
            // An ended epic keeps its mark as it was stored.
            if (epicEnded(epicId)) {
                response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                        KEY_MESSAGE, "The epic has ended and keeps its mark"));
                return;
            }
            var started = startedEpics.get(epicId);
            var title = started != null ? started.title() : epicId;
            var refusal = MockIdentityMarks.refusal(title, mark, otherActiveEpics(projectId, epicId));
            if (refusal != null) {
                response.json(409, refusal);
                return;
            }
            identityMarks.setEpic(epicId, mark);
        }
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_EPIC_ID, epicId);
        body.put(KEY_PROJECT_ID, projectId);
        body.put(IdentityMark.MEMBER, mark.toMap());
        broadcastEpicMark(epicId, projectId);
        response.json(200, body);
    }

    private void broadcastProjectMark(String projectId) {
        broadcastEvent(EventName.PROJECT_MARK_CHANGED.wire(), Map.of(KEY_PROJECT_ID, projectId));
    }

    private void broadcastEpicMark(String epicId, String projectId) {
        broadcastEvent(EventName.EPIC_MARK_CHANGED.wire(), Map.of(KEY_EPIC_ID, epicId, KEY_PROJECT_ID, projectId));
    }

    /**
     * @param projectId the project the mark is for
     * @return the other enrolled, unreleased projects with their marks
     */
    private List<MockIdentityMarks.Holder> otherActiveProjects(String projectId) {
        synchronized (projectsLock) {
            return enrolledProjects.stream()
                    .filter(project -> !project.isReleased() && !project.projectId().equals(projectId))
                    .map(project -> new MockIdentityMarks.Holder(project.projectId(),
                            identityMarks.project(project.projectId())))
                    .toList();
        }
    }

    /**
     * @param projectId the project the epic belongs to
     * @param epicId    the epic the mark is for, or {@code null} for one not started yet
     * @return the other epics of the project that have not ended, with their marks
     */
    private List<MockIdentityMarks.Holder> otherActiveEpics(String projectId, @Nullable String epicId) {
        return otherActiveEpics(projectId, epicId, null);
    }

    /**
     * @param projectId the project the epic belongs to
     * @param epicId    the epic the mark is for, or {@code null} for one not started yet
     * @param entryId   the entry whose start asks, or {@code null}: what its own start holds is not
     *                  another epic's
     * @return the other epics of the project that have not ended, with their marks, and the marks the
     *         starts of other epics hold
     */
    private List<MockIdentityMarks.Holder> otherActiveEpics(String projectId, @Nullable String epicId,
            @Nullable String entryId) {
        var others = new LinkedHashMap<String, MockIdentityMarks.Holder>();
        var held = new ArrayList<MockIdentityMarks.Holder>();
        synchronized (controlLock) {
            for (var resource : controlEpics.values()) {
                if (projectId.equals(resource.projectId()) && !epicEnded(resource.epicId())) {
                    others.put(resource.epicId(), new MockIdentityMarks.Holder(resource.epicId(),
                            identityMarks.epic(resource.epicId())));
                }
            }
            startedEpics.forEach((id, epic) -> {
                if (projectId.equals(epic.projectId()) && !epicEnded(id)) {
                    others.put(id, new MockIdentityMarks.Holder(epic.title(), identityMarks.epic(id)));
                }
            });
            for (var hold : heldEpicMarks) {
                if (projectId.equals(hold.projectId()) && !hold.entryId().equals(entryId)
                        && !createsEpic(hold, epicId)) {
                    held.add(new MockIdentityMarks.Holder(hold.title(), hold.mark()));
                }
            }
        }
        if (epicId != null) {
            others.remove(epicId);
        }
        held.addAll(0, others.values());
        return List.copyOf(held);
    }

    /**
     * @param hold   a mark a start holds
     * @param epicId an epic, or {@code null}
     * @return whether the start that holds the mark is the one of this epic, which it has created and
     *         whose mark it is about to keep
     */
    private boolean createsEpic(HeldEpicMark hold, @Nullable String epicId) {
        if (epicId == null) {
            return false;
        }
        var state = startRegistry.find(hold.entryId());
        var entry = state != null ? state.entry() : null;
        return entry != null && epicId.equals(entry.planId());
    }

    /** @return the project of a started or control-fixture epic, or {@code null}; call under the control lock */
    private @Nullable String projectOfEpic(String epicId) {
        var started = startedEpics.get(epicId);
        if (started != null) {
            return started.projectId();
        }
        var resource = controlEpics.get(epicId);
        return resource == null ? null : resource.projectId();
    }

    /**
     * @return whether the epic has ended, by a control act, in its fixture or by a {@code scope.ended}
     *         event; call under the control lock
     */
    private boolean epicEnded(String epicId) {
        var resource = controlEpics.get(epicId);
        var state = controlEpicStates.getOrDefault(epicId, resource == null ? null : resource.state());
        return epicsEndedByEvent.contains(epicId) || STATE_ENDED.equals(state);
    }

    private boolean handleStartRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var path = request.path();
        if (handleStartEntryRoutes(request, response)
                || handleStartProjectRoutes(request, response, isWeb)) {
            return true;
        }
        if ("GET".equals(request.method()) && PATH_RECIPES.equals(path)) {
            handleListRecipes(response);
            return true;
        }
        if (METHOD_POST.equals(request.method()) && PATH_INTAKE_DRAFT.equals(path)) {
            handleIntakeDraft(request, response);
            return true;
        }
        if (METHOD_POST.equals(request.method()) && path.startsWith(PREFIX_PROJECTS)) {
            if (path.endsWith(SUFFIX_PLANS_START)) {
                handleStartPlan(request, response, projectIdOf(path, SUFFIX_PLANS_START));
                return true;
            }
            if (path.endsWith(SUFFIX_EPICS_START)) {
                handleStartEpic(request, response, projectIdOf(path, SUFFIX_EPICS_START));
                return true;
            }
        }
        return false;
    }

    private boolean handleStartProjectRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var path = request.path();
        if (!path.startsWith(PREFIX_PROJECTS)) {
            return false;
        }
        if ("GET".equals(request.method()) && path.endsWith(SEGMENT_PROJECT_FILES)) {
            var projectId = path.substring(PREFIX_PROJECTS.length(),
                    path.length() - SEGMENT_PROJECT_FILES.length());
            handleProjectFiles(request, response, projectId, isWeb);
            return true;
        }
        if (METHOD_POST.equals(request.method()) && path.endsWith(SEGMENT_PROJECT_ENTRIES)) {
            var projectId = path.substring(PREFIX_PROJECTS.length(),
                    path.length() - SEGMENT_PROJECT_ENTRIES.length());
            handleOpenEntry(request, response, projectId);
            return true;
        }
        return false;
    }

    /**
     * Serves the top-level entry routes (UC-STA-1..5): the entry itself, its events, the operator
     * acts of its states, its chat, and the confined file listing. An entry is addressed by its id
     * once opened; only the opening request names the project.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} if the request was answered here
     * @throws IOException on write failure
     */
    private boolean handleStartEntryRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        if (!path.startsWith(PATH_ENTRIES_PREFIX)) {
            return false;
        }
        var rest = path.substring(PATH_ENTRIES_PREFIX.length());
        if (rest.isEmpty() || rest.endsWith(SEGMENT_EVENTS)) {
            return false;
        }
        var entryId = rest;
        String act = null;
        var marker = rest.indexOf(SEGMENT_LINKS);
        if (marker > 0) {
            entryId = rest.substring(0, marker);
            act = rest.substring(marker + SEGMENT_LINKS.length());
        }
        if (entryId.isEmpty() || entryId.contains("/")) {
            return false;
        }
        if (handleProjectOnboardingEntry(request, response, entryId, act)) {
            return true;
        }
        if ("GET".equals(request.method()) && act == null) {
            var state = startRegistry.find(entryId);
            if (state == null) {
                sendEntryNotFound(response, entryId);
                return true;
            }
            response.json(200, state.toMap());
            return true;
        }
        if (METHOD_POST.equals(request.method()) && act != null) {
            handleEntryAct(request, response, entryId, act);
            return true;
        }
        return false;
    }

    /**
     * Serves a project onboarding's entry: the being-added run a {@code POST
     * /api/v1/project-onboardings} opened, addressed at {@code /api/v1/entries/{entry_id}} with its
     * link surface ({@code 01-processes-and-transport.adoc#event-streams}).
     *
     * @param request  the request
     * @param response the response to write
     * @param entryId  the entry the request addresses
     * @param act      the link the request sends, or {@code null} for a read
     * @return whether this request was one of a project onboarding's entry routes
     * @throws IOException on write failure
     */
    private boolean handleProjectOnboardingEntry(MockHttpRequest request, MockHttpResponse response,
            String entryId, @Nullable String act) throws IOException {
        synchronized (projectsLock) {
            var being = beingAddedProjects.stream()
                    .filter(candidate -> candidate.continueLink() != null
                            && candidate.continueLink()
                            .contains(PATH_ENTRIES_PREFIX + entryId + "/"))
                    .findFirst()
                    .orElse(null);
            if (being == null) {
                return false;
            }
            if ("GET".equals(request.method()) && act == null) {
                response.json(200, beingAddedEntryState(being, entryId));
                return true;
            }
            if (!METHOD_POST.equals(request.method()) || act == null
                    || !entryLinks(being, entryId).containsKey(act)) {
                return false;
            }
            if (LINK_BACK.equals(act)) {
                var returned = new BeingAddedProject(
                        being.checkoutPath(), STEP_IDENTITY, IDENTITY_STEP, being.totalSteps(),
                        being.continueLink(), being.abandonLink(), being.mark());
                beingAddedProjects.set(beingAddedProjects.indexOf(being), returned);
                response.json(200, beingAddedEntryState(returned, entryId));
                // Another client that follows the run reads it again.
                broadcastEvent(EventName.STATE_ENTERED.wire(), CatalogueEvents.members(
                        KEY_NODE_ID, entryId, "state_id", entryStateId(returned), KEY_KIND, "operator_wait",
                        EventEnvelope.FIELD_SCOPE, new EventScope(EventScopeKind.ENTRY, entryId, null).toMap()));
                return true;
            }
            if (LINK_SET.equals(act) || LINK_ENROL.equals(act)) {
                enrolBeingAdded(request, response, being, entryId);
                return true;
            }
        }
        return false;
    }

    /**
     * Enrols the project of a being-added run and answers with its completed run; a checkout that is
     * enrolled already or a mark in use is refused and leaves the run where it was.
     *
     * @param request  the request
     * @param response the response to write
     * @param being    the run before its enrolment
     * @param entryId  the entry the request addresses
     * @throws IOException on write failure
     */
    private void enrolBeingAdded(MockHttpRequest request, MockHttpResponse response, BeingAddedProject being,
            String entryId) throws IOException {
        var checkoutName = being.checkoutPath().contains("/")
                ? being.checkoutPath().substring(being.checkoutPath().lastIndexOf('/') + 1)
                : being.checkoutPath();
        // A checkout named like an enrolled project is not a new project: the act is refused
        // before a mark is taken, so the enrolled project keeps its own.
        if (enrolledProjects.stream().anyMatch(candidate -> candidate.projectId().equals(checkoutName))) {
            response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ENROLMENT_ROOT_CONFLICT.wire(),
                    KEY_MESSAGE, checkoutName + " is enrolled already",
                    KEY_PROJECT_ID, checkoutName));
            return;
        }
        // A refused mark leaves the onboarding where it was, so the step can be sent again.
        if (request.body().length > 0 && !takeProjectMark(response, checkoutName,
                readBodyObject(request).get(IdentityMark.MEMBER))) {
            return;
        }
        var enrolled = new EnrolledProject(
                checkoutName,
                being.checkoutPath(),
                null,
                ProjectReadiness.READY,
                null,
                0,
                0,
                0,
                Instant.now(),
                false,
                false,
                null);
        beingAddedProjects.remove(being);
        enrolledProjects.add(enrolled);
        broadcastProjectChanged(enrolled.projectId());
        // The completed run names the project it enrolled, so a client can lead to it.
        var completedRun = completedEntryState(entryId);
        completedRun.put(KEY_PROJECT_ID, enrolled.projectId());
        response.json(200, completedRun);
    }

    /**
     * @param being   a run before its enrolment
     * @param entryId the entry id
     * @return the run as its entry serves it
     */
    private Map<String, Object> beingAddedEntryState(BeingAddedProject being, String entryId) {
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_STATE, entryStateId(being));
        body.put(KEY_STEP, being.stepNumber());
        body.put(KEY_TOTAL_STEPS, being.totalSteps());
        body.put("id", entryIdentity(being));
        body.put("name", entryIdentity(being));
        body.put(KEY_PILOT, false);
        body.put("build_environment", entryBuildEnvironment(entryId));
        body.put(KEY_LINKS, entryLinks(being, entryId));
        return body;
    }

    /**
     * @param being a run before its enrolment
     * @return the state its entry stands in, by the step it reached
     */
    private static String entryStateId(BeingAddedProject being) {
        if (being.stepNumber() <= IDENTITY_STEP) {
            return PROJECT_SETUP_IDENTITY;
        }
        return being.stepNumber() == ENROLMENT_STEP ? "project.enrolment" : "project.team";
    }

    /**
     * The links of a run's entry. The enrolment alone leads back: its {@code back} returns to the
     * identity (State Catalogue, {@code project.enrolment}).
     *
     * @param being   a run before its enrolment
     * @param entryId the entry id
     * @return the links, by id
     */
    private static Map<String, Object> entryLinks(BeingAddedProject being, String entryId) {
        var links = new LinkedHashMap<String, Object>();
        for (var link : being.stepNumber() == ENROLMENT_STEP ? List.of(LINK_ENROL, LINK_BACK) : List.of(LINK_SET)) {
            links.put(link, Map.of(KEY_HREF, PATH_ENTRIES_PREFIX + entryId + SEGMENT_LINKS + link,
                    KEY_METHOD, METHOD_POST));
        }
        return links;
    }

    /**
     * @param id the onboarding's own id
     * @return the entry id as a path segment, so a checkout whose name carries a space keeps one id
     */
    private static String encodedEntryId(String id) {
        return "ent-" + URLEncoder.encode(id, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * The build environment an entry serves for the run's enrolment step, or {@code null} while the
     * terminal client captured none yet: the same shape the runtime serves on a project's onboarding
     * ({@code captured_at}, {@code source}, {@code variables}), so the needs-terminal card clears
     * from a wire fact once the terminal captured one.
     *
     * @return the environment, or {@code null} while none was captured
     */
    private @Nullable Map<String, Object> entryBuildEnvironment(String entryId) {
        var variables = entryBuildEnvironments.get(entryId);
        if (variables == null || variables.isEmpty()) {
            return null;
        }
        var environment = new LinkedHashMap<String, Object>();
        environment.put(KEY_CAPTURED_AT, Instant.now().toString());
        environment.put(KEY_SOURCE, SOURCE_TERMINAL);
        environment.put(KEY_VARIABLES, variables);
        return environment;
    }

    /**
     * @param entryId the entry id
     * @return the representation of its completed run
     */
    private static Map<String, Object> completedEntryState(String entryId) {
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_STATE, PROJECT_SETUP_COMPLETED);
        body.put(KEY_STEP, 10);
        body.put(KEY_TOTAL_STEPS, 10);
        body.put(FIXTURE_SUMMARY, entryId + PROJECT_SETUP_READY_SUFFIX);
        body.put(KEY_LINKS, Map.of());
        return body;
    }

    private void handleOpenEntry(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        EntryOpenRequest parsed;
        try {
            var bodyMap = readBodyObject(request);
            bodyMap.putIfAbsent(KEY_PROJECT_ID, projectId);
            bodyMap.remove(KEY_PROJECT_ID);
            parsed = EntryOpenRequest.fromMap(bodyMap);
        } catch (IOException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                    KEY_MESSAGE, "The opening request could not be read"));
            return;
        }
        var state = startRegistry.open(projectId, parsed);
        if (state == null) {
            sendProjectNotFound(response, projectId);
            return;
        }
        response.json(201, state.toMap());
    }

    private void handleEntryAct(MockHttpRequest request, MockHttpResponse response, String entryId, String act)
            throws IOException {
        var body = readBodyObject(request);
        var mark = MockIdentityMarks.requested(body.get(IdentityMark.MEMBER), true);
        var open = StartStateResource.LINK_CREATE.equals(act) && body.containsKey(IdentityMark.MEMBER)
                ? startRegistry.find(entryId)
                : null;
        var epicEntry = open != null && open.entry() != null && open.entry().kind().epic() ? open.entry() : null;
        var held = epicEntry != null ? holdEntryMark(response, epicEntry, body, mark) : null;
        if (epicEntry != null && held == null) {
            return;
        }
        try {
            var state = startRegistry.act(entryId, act, body);
            if (state == null) {
                sendEntryNotFound(response, entryId);
                return;
            }
            if (held != null) {
                keepEntryMark(state, held.mark());
            }
            response.json(200, state.toMap());
        } catch (StartRegistry.ActRefused refused) {
            response.json(statusOf(refused), Map.of(KEY_ERROR, refused.error(), KEY_MESSAGE, refused.detail(),
                    KEY_STATE, entryId));
        } finally {
            if (held != null) {
                // Kept by now or never: a start that created nothing leaves no mark behind. Only the
                // hold of this call goes, never the one of another create of the same entry.
                synchronized (controlLock) {
                    heldEpicMarks.remove(held);
                }
            }
        }
    }

    /**
     * The mark an epic's start holds while it creates its epic.
     *
     * @param entryId   the entry whose start holds it
     * @param projectId the project of the entry
     * @param title     the title the epic is started under
     * @param mark      the mark the start asked for
     */
    private record HeldEpicMark(String entryId, String projectId, String title, IdentityMark mark) {
    }

    /**
     * Answers the refusal of the mark an epic's start asks for: the mark travels with the start
     * ({@code mark} of the entry's {@code create} link), so a mark that cannot be kept, or a pair
     * another epic of the project uses or another start is creating with, creates nothing. A start
     * that is not refused holds its mark from here on, which the caller releases. What another
     * create of the same entry holds does not refuse it: the registry answers that one.
     *
     * @param response the response to write
     * @param entry    the epic's entry, not created yet
     * @param body     the arguments of the act
     * @param mark     the mark asked for, or {@code null} when it cannot be taken
     * @return what the start holds, or {@code null} when it was refused and answered
     * @throws IOException on write failure
     */
    private @Nullable HeldEpicMark holdEntryMark(MockHttpResponse response, EntryResource entry,
            Map<String, Object> body, @Nullable IdentityMark mark) throws IOException {
        if (mark == null) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, MESSAGE_MARK_UNUSABLE));
            return null;
        }
        var typed = JsonTree.string(body, KEY_TITLE);
        var seeded = entry.title();
        var entryTitle = seeded != null ? seeded : entry.entryId();
        var title = typed != null && !typed.isBlank() ? typed.strip() : entryTitle;
        var hold = new HeldEpicMark(entry.entryId(), entry.projectId(), title, mark);
        @Nullable Map<String, Object> refusal;
        synchronized (controlLock) {
            refusal = MockIdentityMarks.refusal(title, mark,
                    otherActiveEpics(entry.projectId(), null, entry.entryId()));
            if (refusal == null) {
                heldEpicMarks.add(hold);
            }
        }
        if (refusal != null) {
            response.json(409, refusal);
            return null;
        }
        return hold;
    }

    /**
     * Keeps the mark that came with an epic's start, once the start created the epic.
     *
     * @param state the entry as the creation answered it
     * @param mark  the mark the start asked for
     */
    private void keepEntryMark(StartStateResource state, IdentityMark mark) {
        var entry = state.entry();
        var epicId = entry != null && entry.state() == StartState.EPIC_COMMITTED ? entry.planId() : null;
        if (epicId == null) {
            return;
        }
        synchronized (controlLock) {
            identityMarks.setEpic(epicId, mark);
        }
        broadcastEpicMark(epicId, entry.projectId());
    }

    /**
     * @param refused a start act the registry refused
     * @return the HTTP status the catalogue pairs with the refusal's code
     * @throws IllegalArgumentException if the registry refused with a code outside the catalogue
     */
    private static int statusOf(StartRegistry.ActRefused refused) {
        return ApiErrorCode.fromWire(refused.error()).status();
    }

    private void handleProjectFiles(MockHttpRequest request, MockHttpResponse response, String projectId,
            boolean isWeb) throws IOException {
        var rootWire = queryParameter(request, "root");
        var root = ConfinedRoot.fromWireOrNull(rootWire != null ? rootWire : ConfinedRoot.CHECKOUT.wireValue());
        if (root == null) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "Unknown root: " + rootWire));
            return;
        }
        try {
            var listing = startRegistry.listFiles(projectId, root, queryParameter(request, "path"), isWeb);
            if (listing == null) {
                sendProjectNotFound(response, projectId);
                return;
            }
            response.json(200, listing.toMap());
        } catch (StartRegistry.ActRefused refused) {
            response.json(statusOf(refused), Map.of(KEY_ERROR, refused.error(), KEY_MESSAGE, refused.detail()));
        }
    }

    private static @Nullable String queryParameter(MockHttpRequest request, String name) {
        var query = request.query();
        if (query == null) {
            return null;
        }
        for (var part : query.split("&")) {
            var eq = part.indexOf('=');
            if (eq < 0) {
                continue;
            }
            if (name.equals(part.substring(0, eq))) {
                return URLDecoder.decode(part.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private static void sendEntryNotFound(MockHttpResponse response, String entryId) throws IOException {
        response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, "No entry with the id " + entryId));
    }

    private static String projectIdOf(String path, String suffix) {
        return path.substring(PREFIX_PROJECTS.length(), path.length() - suffix.length());
    }

    private boolean gateAllows(@Nullable String projectId, MockHttpResponse response) throws IOException {
        if (projectId == null || projectId.isBlank()) {
            response.json(404, Map.of(KEY_ERROR, ERR_PROJECT_NOT_ENROLLED, KEY_MESSAGE, "No project id in the request"));
            return false;
        }
        if (CONST_PLAN_MARSHALL.equals(projectId)) {
            response.json(409, Map.of(KEY_ERROR, ERR_START_REFUSED, KEY_REASON, ERR_PROJECT_NOT_READY,
                    KEY_PROJECT_ID, projectId, "need", "credential sonar"));
            return false;
        }
        if (!Set.of(CONST_PM_MCP_CLIENTS, CONST_PM_MCP_CORE).contains(projectId) && !enrolledAndReady(projectId)) {
            response.json(404, Map.of(KEY_ERROR, ERR_PROJECT_NOT_ENROLLED, KEY_MESSAGE, "Unknown project: " + projectId));
            return false;
        }
        // Every project the gate lets through is one the start dialogue opens an entry in, however
        // it came to be enrolled: by the scenario, by an onboarding or by the enrol verb.
        startRegistry.projectEnrolled(projectId);
        return true;
    }

    /**
     * @param projectId a project id
     * @return whether the project is enrolled, not released and ready, as one added in the run is
     */
    private boolean enrolledAndReady(String projectId) {
        synchronized (projectsLock) {
            return enrolledProjects.stream().anyMatch(project -> project.projectId().equals(projectId)
                    && !project.isReleased() && project.readiness() == ProjectReadiness.READY);
        }
    }

    private void handleListRecipes(MockHttpResponse response) throws IOException {
        var recipes = startRegistry.recipes(CONST_PM_MCP_CLIENTS);
        if (recipes.isEmpty()) {
            recipes = defaultRecipes();
        }
        response.json(200, Map.of(KEY_RECIPES, recipes.stream().map(RecipeRef::toMap).toList()));
    }

    private static List<RecipeRef> defaultRecipes() {
        return List.of(
                new RecipeRef("agentfile-hygiene", "agentfile-hygiene",
                        "classify and clean the agent files against the rubric", CONST_DOMAIN, false, List.of()),
                new RecipeRef("code-review", "code-review",
                        "a structural and quality review of the current footprint", CONST_DOMAIN, false,
                        List.of(new RecipeParameter("depth", CONST_STANDARD,
                                List.of("quick", CONST_STANDARD, "deep"), true, true, null))),
                new RecipeRef("lesson-cleanup", "lesson-cleanup",
                        "turn one lesson into a slim, deterministic plan", CONST_DOMAIN, false, List.of()),
                new RecipeRef(CONST_COVERAGE, CONST_COVERAGE, "raise the test coverage of modules", CONST_DOMAIN, false,
                        List.of(
                                new RecipeParameter(CONST_MODULES, CONST_ALL_MODULES,
                                        List.of(CONST_ALL_MODULES, CONST_PM_API, "pm-operator"), true, true, null),
                                new RecipeParameter("thoroughness", CONST_STANDARD,
                                        List.of("quick", CONST_STANDARD, "thorough"), true, true, null))),
                new RecipeRef("audit", "audit", "audit the code against a request", KEY_PROJECT, true,
                        List.of(new RecipeParameter(CONST_MODULES, CONST_ALL_MODULES, List.of(CONST_ALL_MODULES), true, true, null))),
                new RecipeRef("no-modules", "no-modules", "a recipe whose parameter has no option", KEY_PROJECT,
                        false, List.of(new RecipeParameter(CONST_MODULES, null, List.of(), false, false,
                                "none the recipe can work on"))));
    }

    private void handleStartPlan(MockHttpRequest request, MockHttpResponse response, String projectId) throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var bodyMap = readBodyObject(request);
        bodyMap.putIfAbsent(KEY_PROJECT_ID, projectId);
        StartPlanRequest parsed;
        try {
            parsed = StartPlanRequest.fromMap(bodyMap);
        }
        catch (IOException | IllegalArgumentException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "The start request could not be read"));
            return;
        }
        var title = deriveTitle(parsed.title(), parsed.objective(), parsed.issue(), parsed.documents());
        var idSource = parsed.recipeId() != null
                ? "recipe-" + parsed.recipeId() + "-" + LocalDateTime.now(ZoneId.systemDefault()).format(RECIPE_ID_TIMESTAMP)
                : title;
        var id = uniquePlanId(slug(idSource));
        startedPlans.put(id, new StartedPlan(title, projectId));
        var body = new LinkedHashMap<String, Object>(new PlanStartResult(id, PlanStartResult.KIND_PLAN,
                title, PlanStartResult.STATE_STARTED, PATH_PLANS_PREFIX + id).toMap());
        body.put(KEY_PROJECT_ID, projectId);
        if (parsed.recipeId() != null) {
            body.put("recipe_id", parsed.recipeId());
        }
        broadcastEvent(EventName.SCOPE_STARTED.wire(),
                CatalogueEvents.scopeStarted(PlanStartResult.KIND_PLAN, id, projectId, title, null));
        response.json(201, body);
    }

    private void handleStartEpic(MockHttpRequest request, MockHttpResponse response, String projectId) throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var bodyMap = readBodyObject(request);
        bodyMap.putIfAbsent(KEY_PROJECT_ID, projectId);
        StartEpicRequest parsed;
        try {
            parsed = StartEpicRequest.fromMap(bodyMap);
        }
        catch (IOException | IllegalArgumentException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "The epic request could not be read"));
            return;
        }
        var title = deriveTitle(parsed.title(), parsed.objective(), null, List.of());
        var requestedMark = parsed.mark();
        var mark = requestedMark == null ? null : MockIdentityMarks.requested(bodyMap.get(IdentityMark.MEMBER), true);
        if (requestedMark != null && mark == null) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, MESSAGE_MARK_UNUSABLE));
            return;
        }
        String id;
        // The start lock comes before the control lock, the order uniquePlanId takes them in.
        synchronized (startLock) {
            synchronized (controlLock) {
                if (mark != null) {
                    var refusal = MockIdentityMarks.refusal(title, mark, otherActiveEpics(projectId, null));
                    if (refusal != null) {
                        response.json(409, refusal);
                        return;
                    }
                }
                id = uniqueEpicId(slug(title));
                startedEpics.put(id, new StartedEpic(title, projectId, Instant.now()));
                if (mark != null) {
                    identityMarks.setEpic(id, mark);
                }
            }
        }
        var body = new LinkedHashMap<String, Object>(new PlanStartResult(id, PlanStartResult.KIND_EPIC,
                title, PlanStartResult.STATE_STARTED, PATH_EPICS_PREFIX + id).toMap());
        body.put(KEY_PROJECT_ID, projectId);
        body.put(KEY_AUTO_START, parsed.autoStart() != null ? parsed.autoStart() : Boolean.TRUE);
        IdentityMark.write(body, IdentityMark.MEMBER, mark);
        broadcastEvent(EventName.SCOPE_STARTED.wire(),
                CatalogueEvents.scopeStarted(PlanStartResult.KIND_EPIC, id, projectId, title, null));
        if (mark != null) {
            broadcastEpicMark(id, projectId);
        }
        response.json(201, body);
    }

    private void handleIntakeDraft(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var bodyMap = readBodyObject(request);
        var projectId = JsonTree.string(bodyMap, KEY_PROJECT_ID);
        if (projectId == null || projectId.isBlank()) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "project_id is required"));
            return;
        }
        String id;
        synchronized (startLock) {
            intakeDraftCounter++;
            id = "draft-" + intakeDraftCounter;
        }
        var draft = new IntakeDraft(id, projectId, JsonTree.string(bodyMap, "prompt"),
                readSources(bodyMap), Instant.now());
        response.json(201, draft.toMap());
    }

    private boolean handleGitSourceRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        var method = request.method();
        if (!path.startsWith(PREFIX_PROJECTS)) {
            return false;
        }
        if (METHOD_POST.equals(method) && path.endsWith(SUFFIX_PR_OBSERVE)) {
            handlePrObserve(request, response, projectIdOf(path, SUFFIX_PR_OBSERVE));
            return true;
        }
        if (METHOD_POST.equals(method) && path.endsWith(SUFFIX_PR_ADOPT)) {
            handlePrAdopt(request, response, projectIdOf(path, SUFFIX_PR_ADOPT));
            return true;
        }
        if ("GET".equals(method) && path.endsWith(SUFFIX_LOCAL_PREVIEW)) {
            handleLocalChangesPreview(response, projectIdOf(path, SUFFIX_LOCAL_PREVIEW));
            return true;
        }
        if (METHOD_POST.equals(method) && path.endsWith(SUFFIX_LOCAL_CAPTURE)) {
            handleLocalChangesCapture(request, response, projectIdOf(path, SUFFIX_LOCAL_CAPTURE));
            return true;
        }
        return false;
    }

    private void handlePrObserve(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var bodyMap = readBodyObject(request);
        var number = parsePrNumber(JsonTree.string(bodyMap, KEY_PR_REFERENCE));
        if (number <= 0) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "The pull request reference names no number"));
            return;
        }
        var observation = observationFor(number);
        response.json(200, observation.toMap());
    }

    private void handlePrAdopt(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var bodyMap = readBodyObject(request);
        bodyMap.putIfAbsent(KEY_PROJECT_ID, projectId);
        PrAdoptRequest parsed;
        try {
            parsed = PrAdoptRequest.fromMap(bodyMap);
        }
        catch (IOException | IllegalArgumentException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "The adopt request could not be read"));
            return;
        }
        var number = parsePrNumber(parsed.prUrl());
        if (number <= 0) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "The pull request reference names no number"));
            return;
        }
        var observation = observationFor(number);
        var refusal = adoptRefusal(observation, parsed.screeningBypassReason());
        if (refusal != null) {
            response.json(409, Map.of(KEY_ERROR, ERR_START_REFUSED, KEY_REASON, refusal, KEY_PROJECT_ID, projectId));
            return;
        }
        var planId = uniquePlanId(slug("adopt-pr-" + observation.number()));
        startedPlans.put(planId, new StartedPlan(observation.title(), projectId));
        var body = new LinkedHashMap<String, Object>(new PrAdoptResult(planId, SourceLane.ADOPT,
                observation.branch(), null).toMap());
        body.put(KEY_PROJECT_ID, projectId);
        body.put(KEY_PR_REFERENCE, observation.url());
        body.put("screening", observation.screening().wireValue());
        broadcastEvent(EventName.SCOPE_STARTED.wire(),
                CatalogueEvents.scopeStarted(PlanStartResult.KIND_PLAN, planId, projectId, observation.title(), null));
        response.json(201, body);
    }

    private void handleLocalChangesPreview(MockHttpResponse response, String projectId) throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var landing = landingFor(projectId);
        var commits = CONST_LANDING_PR.equals(landing);
        if (capturedProjects.contains(projectId)) {
            response.json(200, new LocalChangesPreview(LocalChangesPreview.STATUS_PREVIEWED, null, "main",
                    List.of(), landing, commits, false, ERR_NO_LOCAL_CHANGES).toMap());
            return;
        }
        var previewId = issuePreviewId(projectId);
        var preview = commits
                ? new LocalChangesPreview(LocalChangesPreview.STATUS_PREVIEWED, previewId, "main",
                localChangedFiles(), landing, true, true, null)
                : new LocalChangesPreview(LocalChangesPreview.STATUS_PREVIEWED, previewId, "main",
                localChangedFiles(), landing, false, false, landing);
        response.json(200, preview.toMap());
    }

    private String issuePreviewId(String projectId) {
        String previewId;
        synchronized (startLock) {
            gitSourceCounter++;
            previewId = "preview-" + projectId + "-" + gitSourceCounter;
        }
        localChangePreviews.put(projectId, previewId);
        return previewId;
    }

    private void handleLocalChangesCapture(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        if (!gateAllows(projectId, response)) {
            return;
        }
        var bodyMap = readBodyObject(request);
        bodyMap.putIfAbsent(KEY_PROJECT_ID, projectId);
        LocalChangesCaptureRequest parsed;
        try {
            parsed = LocalChangesCaptureRequest.fromMap(bodyMap);
        }
        catch (IOException | IllegalArgumentException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "The capture request could not be read"));
            return;
        }
        if (!parsed.confirmed()) {
            response.json(409, Map.of(KEY_ERROR, ERR_START_REFUSED, KEY_REASON, ERR_CONFIRMATION_REQUIRED,
                    KEY_PROJECT_ID, projectId));
            return;
        }
        if (capturedProjects.contains(projectId)) {
            response.json(409, Map.of(KEY_ERROR, ERR_START_REFUSED, KEY_REASON, ERR_NO_LOCAL_CHANGES,
                    KEY_PROJECT_ID, projectId));
            return;
        }
        var refusal = captureRefusal(projectId, parsed.previewId());
        if (refusal != null) {
            response.json(409, Map.of(KEY_ERROR, ERR_START_REFUSED, KEY_REASON, refusal, KEY_PROJECT_ID, projectId));
            return;
        }
        String sha;
        synchronized (startLock) {
            gitSourceCounter++;
            sha = String.format("%040x", gitSourceCounter);
        }
        capturedProjects.add(projectId);
        localChangePreviews.remove(projectId);
        var planId = uniquePlanId(slug("capture-local-changes-" + projectId));
        startedPlans.put(planId, new StartedPlan(planId, projectId));
        var body = new LinkedHashMap<String, Object>(new LocalChangesCaptureResult(planId, SourceLane.LAND,
                sha, null).toMap());
        body.put(KEY_PROJECT_ID, projectId);
        broadcastEvent(EventName.SCOPE_STARTED.wire(),
                CatalogueEvents.scopeStarted(PlanStartResult.KIND_PLAN, planId, projectId, planId, null));
        response.json(201, body);
    }

    private @Nullable String captureRefusal(String projectId, @Nullable String previewId) {
        if (!CONST_LANDING_PR.equals(landingFor(projectId))) {
            return ERR_LANDING_FILES;
        }
        var expected = localChangePreviews.get(projectId);
        if (expected == null || !expected.equals(previewId)) {
            return ERR_PREVIEW_STALE;
        }
        return null;
    }

    private static String landingFor(String projectId) {
        return CONST_PM_MCP_CORE.equals(projectId) ? CONST_LANDING_FILES : CONST_LANDING_PR;
    }

    private static int parsePrNumber(@Nullable String reference) {
        if (reference == null || reference.isBlank()) {
            return -1;
        }
        var clean = reference.trim();
        var query = clean.indexOf('?');
        if (query >= 0) {
            clean = clean.substring(0, query);
        }
        var fragment = clean.indexOf('#');
        if (fragment >= 0) {
            clean = clean.substring(0, fragment);
        }
        var slash = clean.lastIndexOf('/');
        var tail = slash >= 0 ? clean.substring(slash + 1) : clean;
        if (!tail.isEmpty() && tail.chars().allMatch(Character::isDigit)) {
            return parsePositiveInt(tail);
        }
        var matcher = DIGITS.matcher(clean);
        String last = null;
        while (matcher.find()) {
            last = matcher.group(1);
        }
        return last != null ? parsePositiveInt(last) : -1;
    }

    private static int parsePositiveInt(String digits) {
        try {
            var value = Integer.parseInt(digits);
            return value > 0 ? value : -1;
        }
        catch (NumberFormatException _) {
            return -1;
        }
    }

    private static @Nullable String adoptRefusal(PullRequestObservation observation, @Nullable String bypassReason) {
        if (observation.rateLimit().limited()) {
            return ERR_RATE_LIMITED;
        }
        if (!observation.open()) {
            return ERR_NOT_OPEN;
        }
        if (!observation.writable()) {
            return ERR_HEAD_NOT_WRITABLE;
        }
        if (observation.screening().needsAcceptance() && (bypassReason == null || bypassReason.isBlank())) {
            return observation.screening() == ScreeningOutcome.FLAGGED ? ERR_SCREENING_FLAGGED : ERR_UNSCREENED;
        }
        return null;
    }

    private static PullRequestObservation observationFor(int number) {
        return switch (number) {
            case 7001 -> pullRequest(number, "Update the relay handshake", "relay-handshake",
                    PullRequestObservation.STATE_CLOSED, true, ScreeningOutcome.CLEAN, RateLimitStatus.unlimited());
            case 7002 -> pullRequest(number, "Rotate the web certificate", "cert-rotation",
                    PullRequestObservation.STATE_OPEN, true, ScreeningOutcome.CLEAN,
                    new RateLimitStatus(60, 0, Instant.parse("2026-10-17T15:00:00Z"), true));
            case 7003 -> pullRequest(number, "Tighten the unix socket", "socket-permissions",
                    PullRequestObservation.STATE_OPEN, false, ScreeningOutcome.CLEAN, RateLimitStatus.unlimited());
            case 6677 -> pullRequest(number, "Document the Forgejo setup", "forgejo-docs",
                    PullRequestObservation.STATE_OPEN, true, ScreeningOutcome.FLAGGED, RateLimitStatus.unlimited());
            default -> pullRequest(number, "Add a Codeberg provider for issues", "codeberg-provider",
                    PullRequestObservation.STATE_OPEN, true, ScreeningOutcome.CLEAN, RateLimitStatus.unlimited());
        };
    }

    private static PullRequestObservation pullRequest(int number, String title, String branch, String state,
            boolean writable, ScreeningOutcome screening, RateLimitStatus rateLimit) {
        return new PullRequestObservation(
                "https://codeberg.org/plan-marshall/pm-mcp-clients/pulls/" + number, number, title, "octocat",
                branch, state, writable, pullRequestChangedFiles(), screening, rateLimit);
    }

    private static List<ChangedFile> pullRequestChangedFiles() {
        return List.of(
                new ChangedFile("doc/concepts/forgejo.adoc", 12, 3, true, false),
                new ChangedFile("pm-api/src/main/java/de/planmarshall/api/start/StartPlanRequest.java", 4, 1,
                        false, true));
    }

    private static List<ChangedFile> localChangedFiles() {
        return List.of(
                new ChangedFile("pm-operator/src/main/java/de/planmarshall/operator/GitSourceCommand.java", 88, 0,
                        false, true),
                new ChangedFile("doc/agy/runbook.md", 5, 2, false, true));
    }

    private static List<SourceInput> readSources(Map<String, Object> bodyMap) throws IOException {
        var raw = JsonTree.asArray(bodyMap.get("sources"));
        if (raw == null) {
            return List.of();
        }
        var sources = new ArrayList<SourceInput>();
        for (var item : raw) {
            var obj = JsonTree.asObject(item);
            if (obj != null) {
                sources.add(SourceInput.fromMap(obj));
            }
        }
        return sources;
    }

    private static Map<String, Object> readBodyObject(MockHttpRequest request) throws IOException {
        if (request.body().length == 0) {
            return new LinkedHashMap<>();
        }
        Map<String, Object> parsed;
        try {
            parsed = JsonTree.asObject(JsonTree.parse(request.body()));
        } catch (IOException e) {
            throw new InvalidBodyException("The request body is no JSON", e);
        }
        if (parsed == null) {
            // a body that is JSON but no object ([], a number, null) is refused like malformed JSON
            throw new InvalidBodyException("The request body is no JSON object", null);
        }
        return new LinkedHashMap<>(parsed);
    }

    /** A request body that is no JSON: the request is refused {@code invalid_arguments}, not a fault of the runtime. */
    private static final class InvalidBodyException extends IOException {
        private static final long serialVersionUID = 1L;

        InvalidBodyException(String message, @Nullable IOException cause) {
            super(message, cause);
        }
    }

    private static String deriveTitle(@Nullable String title, @Nullable String objective, @Nullable String issue,
            List<String> documents) {
        if (title != null && !title.isBlank()) {
            return title.trim();
        }
        if (objective != null && !objective.isBlank()) {
            return firstLine(objective);
        }
        if (issue != null && !issue.isBlank()) {
            return "issue-" + lastSegment(issue);
        }
        if (!documents.isEmpty() && !documents.getFirst().isBlank()) {
            return fileName(documents.getFirst());
        }
        return WORKSTREAM_NEW_WORK;
    }

    private static String firstLine(String text) {
        var trimmed = text.strip();
        int newline = trimmed.indexOf('\n');
        var line = newline >= 0 ? trimmed.substring(0, newline).strip() : trimmed;
        return line.isBlank() ? WORKSTREAM_NEW_WORK : line;
    }

    private static String lastSegment(String reference) {
        var clean = reference.strip();
        int slash = clean.lastIndexOf('/');
        return slash >= 0 ? clean.substring(slash + 1) : clean.replace("#", "");
    }

    private static String fileName(String path) {
        var clean = path.strip();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        int slash = clean.lastIndexOf('/');
        return slash >= 0 ? clean.substring(slash + 1) : clean;
    }

    private String uniquePlanId(String base) {
        synchronized (startLock) {
            var candidate = base;
            int suffix = 1;
            while (startedPlanIds.contains(candidate) || knowsPlan(candidate)) {
                suffix++;
                candidate = base + "-" + suffix;
            }
            startedPlanIds.add(candidate);
            return candidate;
        }
    }

    private String uniqueEpicId(String base) {
        synchronized (startLock) {
            var candidate = base;
            int suffix = 1;
            while (startedEpicIds.contains(candidate) || knowsEpic(candidate)) {
                suffix++;
                candidate = base + "-" + suffix;
            }
            startedEpicIds.add(candidate);
            return candidate;
        }
    }

    private static String slug(String text) {
        var sb = new StringBuilder();
        boolean pendingDash = false;
        for (char c : text.toLowerCase(Locale.ROOT).toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                if (pendingDash && !sb.isEmpty()) {
                    sb.append('-');
                }
                sb.append(c);
                pendingDash = false;
            } else {
                pendingDash = true;
            }
        }
        return sb.isEmpty() ? "started-work" : sb.toString();
    }

    private static String holdKey(String subjectId, String holdId) {
        return subjectId + ":" + holdId;
    }

    private static String controlSubjectId(String path, String prefix, @Nullable String suffix) {
        var sub = path.substring(prefix.length());
        if (suffix != null && sub.endsWith(suffix)) {
            sub = sub.substring(0, sub.length() - suffix.length());
        }
        return sub;
    }

    private WorkActions buildPlanActions(String planId) {
        var state = STATE_ENDED.equals(planActivities.get(planId))
                ? STATE_ENDED
                : controlPlanStates.getOrDefault(planId, ACTIVITY_RUNNING);
        var epicId = controlPlanEpics.get(planId);
        var actions = new ArrayList<ActionAvailability>();
        switch (state) {
            case ACTIVITY_PAUSING -> {
                actions.add(ActionAvailability.enabled(ACTION_START));
                actions.add(ActionAvailability.enabled(ACTION_CANCEL));
                addChatAndSettings(planId, actions);
            }
            case ACTIVITY_PAUSED -> {
                actions.add(ActionAvailability.enabled(ACTION_START));
                actions.add(ActionAvailability.enabled(ACTION_ABANDON));
                addChatAndSettings(planId, actions);
            }
            case STATE_ENDED -> actions.add(ActionAvailability.enabled(ACTION_CHAT));
            default -> {
                actions.add(ActionAvailability.enabled(ACTION_PAUSE));
                actions.add(ActionAvailability.enabled(ACTION_CANCEL));
                addChatAndSettings(planId, actions);
            }
        }
        var hold = holdFor(planId);
        return new WorkActions(planId, "plan", state, controlPlanPausePoints.get(planId),
                hold != null ? hold.kind() : null, epicId, actions);
    }

    private void addChatAndSettings(String planId, List<ActionAvailability> actions) {
        if ("relay-metrics".equals(planId)) {
            actions.add(ActionAvailability.disabled(ACTION_CHAT, "no configuration of replan qualifies yet"));
        } else {
            actions.add(ActionAvailability.enabled(ACTION_CHAT));
        }
        actions.add(ActionAvailability.enabled("settings"));
    }

    private WorkActions buildEpicActions(String epicId) {
        var state = controlEpicStates.getOrDefault(epicId, ACTIVITY_RUNNING);
        var actions = new ArrayList<ActionAvailability>();
        if (STATE_ENDED.equals(state)) {
            actions.add(ActionAvailability.enabled(ACTION_CHAT));
        } else {
            var resource = controlEpics.get(epicId);
            if (resource == null || epicRows(resource).isEmpty()) {
                actions.add(ActionAvailability.disabled(ACTION_NEXT, "the epic lists no row"));
            } else {
                actions.add(ActionAvailability.enabled(ACTION_NEXT));
            }
            actions.add(ActionAvailability.enabled(ACTION_AUTO));
            actions.add(ActionAvailability.enabled(ACTION_COMMON_FILES));
            actions.add(ActionAvailability.enabled("decompose"));
            actions.add(ActionAvailability.enabled(FIELD_FINDINGS));
            actions.add(ActionAvailability.enabled("watches"));
            actions.add(ActionAvailability.enabled(ACTION_CHAT));
            if (KEY_LANDING.equals(state)) {
                actions.add(ActionAvailability.disabled(ACTION_ARCHIVE, "the ledger is landing"));
            } else {
                actions.add(ActionAvailability.enabled(ACTION_ARCHIVE));
            }
            actions.add(ActionAvailability.enabled(ACTION_CANCEL));
        }
        var hold = holdFor(epicId);
        return new WorkActions(epicId, "epic", state, null, hold != null ? hold.kind() : null, null, actions);
    }

    private boolean handleControlRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        var method = request.method();
        var isPlan = path.startsWith(PATH_PLANS_PREFIX);
        var isEpic = path.startsWith(PATH_EPICS_PREFIX);
        if (!isPlan && !isEpic) {
            return false;
        }

        if ("GET".equals(method) && handleControlRead(response, path, isPlan)) {
            return true;
        }

        if (METHOD_POST.equals(method) && handleControlAction(request, response, isPlan)) {
            return true;
        }

        if (handleHoldRoutes(request, response, isPlan ? PATH_PLANS_PREFIX : PATH_EPICS_PREFIX)) {
            return true;
        }

        if (isPlan && handlePlanControlRoutes(request, response)) {
            return true;
        }

        if (isEpic && "PUT".equals(method) && path.endsWith(SETTINGS_PATH)) {
            handleUpdateEpicSettings(request, response, controlSubjectId(path, PATH_EPICS_PREFIX, SETTINGS_PATH));
            return true;
        }

        return isEpic && handleEpicControlReads(request, response);
    }

    /**
     * Answers a plain read of a control subject: the subject's acts and its token figure.
     *
     * @return {@code true} when a response was written
     */
    private boolean handleControlRead(MockHttpResponse response, String path, boolean isPlan) throws IOException {
        if (path.endsWith(SEGMENT_ACTIONS)) {
            if (isPlan) {
                handleGetPlanActions(response, controlSubjectId(path, PATH_PLANS_PREFIX, SEGMENT_ACTIONS));
            } else {
                handleGetEpicActions(response, controlSubjectId(path, PATH_EPICS_PREFIX, SEGMENT_ACTIONS));
            }
            return true;
        }
        if (path.endsWith(SEGMENT_TOKENS)) {
            var prefix = isPlan ? PATH_PLANS_PREFIX : PATH_EPICS_PREFIX;
            handleGetTokens(response, controlSubjectId(path, prefix, SEGMENT_TOKENS));
            return true;
        }
        return false;
    }

    /**
     * Answers a POST of a control act, at {@code /actions/<act>} or as a flat act the subject kind
     * offers; false when the path names no act.
     */
    private boolean handleControlAction(MockHttpRequest request, MockHttpResponse response, boolean isPlan)
            throws IOException {
        var prefix = isPlan ? PATH_PLANS_PREFIX : PATH_EPICS_PREFIX;
        var sub = request.path().substring(prefix.length());
        var action = controlActionOf(sub, isPlan);
        if (action == null || action.contains("/")) {
            return false;
        }
        var subjectId = controlSubjectOf(sub);
        if (isPlan) {
            handlePlanAction(request, response, subjectId, action);
        } else {
            handleEpicAction(request, response, subjectId, action);
        }
        return true;
    }

    /**
     * The act of a control sub-path, either after {@code /actions/} or as a flat act of the subject
     * kind.
     *
     * @param sub    the path below the subject kind's prefix
     * @param isPlan whether the subject is a plan
     * @return the act, or {@code null} when the path names none of that kind
     */
    private static @Nullable String controlActionOf(String sub, boolean isPlan) {
        var marker = sub.indexOf(SEGMENT_ACTIONS + "/");
        if (marker >= 0) {
            return sub.substring(marker + SEGMENT_ACTIONS.length() + 1);
        }
        var slash = sub.indexOf('/');
        if (slash <= 0 || sub.indexOf('/', slash + 1) >= 0) {
            return null;
        }
        var candidate = sub.substring(slash + 1);
        var flatActions = isPlan ? PLAN_CONTROL_ACTIONS : EPIC_FLAT_ACTIONS;
        return flatActions.contains(candidate) ? candidate : null;
    }

    /**
     * The subject of a control sub-path that {@link #controlActionOf} already accepted.
     *
     * @param sub the path below the subject kind's prefix
     * @return the subject's id
     */
    private static String controlSubjectOf(String sub) {
        var marker = sub.indexOf(SEGMENT_ACTIONS + "/");
        if (marker >= 0) {
            return sub.substring(0, marker);
        }
        return sub.substring(0, sub.indexOf('/'));
    }

    /** Answers the holds of a plan or an epic and the resolution of one of them; false for any other path. */
    private boolean handleHoldRoutes(MockHttpRequest request, MockHttpResponse response, String prefix)
            throws IOException {
        var path = request.path();
        if ("GET".equals(request.method()) && path.endsWith(SEGMENT_HOLDS)) {
            handleListHolds(response, controlSubjectId(path, prefix, SEGMENT_HOLDS), PATH_EPICS_PREFIX.equals(prefix));
            return true;
        }
        if (METHOD_POST.equals(request.method()) && path.contains(SEGMENT_HOLDS_PATH) && path.endsWith("/resolve")) {
            var sub = path.substring(prefix.length());
            var marker = sub.indexOf(SEGMENT_HOLDS_PATH);
            var holdId = sub.substring(marker + SEGMENT_HOLDS_PATH.length(), sub.length() - "/resolve".length());
            handleResolveHold(request, response, sub.substring(0, marker), holdId, PATH_EPICS_PREFIX.equals(prefix));
            return true;
        }
        return false;
    }

    /** Stores how many of the epic's plans run at once; the other settings of an epic are its own acts. */
    private void handleUpdateEpicSettings(MockHttpRequest request, MockHttpResponse response, String epicId)
            throws IOException {
        var scope = wholeNumber(readBodyMap(request));
        synchronized (controlLock) {
            if (!controlEpics.containsKey(epicId)) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, epicNotFound(epicId)));
                return;
            }
            if (scope == null || scope < 1) {
                response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(), KEY_MESSAGE,
                        "parallelization_scope is a number of at least 1"));
                return;
            }
            controlEpicScope.put(epicId, scope);
            response.json(200, Map.of(KEY_EPIC_ID, epicId, "parallelization_scope", scope));
        }
    }

    /** The scope as a whole number an {@code int} holds, read from the number as it was written, or {@code null}: a fraction is not cut off, a large one not wrapped. */
    private static @Nullable Integer wholeNumber(Map<String, Object> body) {
        try {
            return (int) JsonTree.integralNumber(body, "parallelization_scope", Integer.MIN_VALUE, Integer.MAX_VALUE);
        } catch (IOException _) {
            return null;
        }
    }

    /** Answers a plan's settings; false for any other path. */
    private boolean handlePlanControlRoutes(MockHttpRequest request, MockHttpResponse response)
            throws IOException {
        var path = request.path();
        var method = request.method();
        if (path.endsWith(SETTINGS_PATH)) {
            var planId = controlSubjectId(path, PATH_PLANS_PREFIX, SETTINGS_PATH);
            if ("GET".equals(method)) {
                handleGetPlanSettings(response, planId);
                return true;
            }
            if ("PUT".equals(method)) {
                handleUpdatePlanSettings(request, response, planId);
                return true;
            }
        }
        return false;
    }

    /** Answers the GET reads of an epic: archive check, decomposition, review, resource; false otherwise. */
    private boolean handleEpicControlReads(MockHttpRequest request, MockHttpResponse response)
            throws IOException {
        var path = request.path();
        if (!"GET".equals(request.method())) {
            return false;
        }
        if (path.endsWith("/archive-check")) {
            handleGetArchiveCheck(response, controlSubjectId(path, PATH_EPICS_PREFIX, "/archive-check"));
            return true;
        }

        if (path.endsWith(SEGMENT_DECOMPOSITION)) {
            handleGetControlDecomposition(response,
                    controlSubjectId(path, PATH_EPICS_PREFIX, SEGMENT_DECOMPOSITION));
            return true;
        }

        var epicId = path.substring(PATH_EPICS_PREFIX.length());
        var registers = epicId.indexOf(SEGMENT_REGISTERS);
        if (registers > 0) {
            var register = epicId.substring(registers + SEGMENT_REGISTERS.length());
            if (register.isEmpty() || register.contains("/")) {
                return false;
            }
            handleGetReview(response, epicId.substring(0, registers), register);
            return true;
        }

        if (!epicId.isEmpty() && !epicId.contains("/")) {
            handleGetEpicResource(response, epicId);
            return true;
        }
        return false;
    }

    private Map<String, Object> readBodyMap(MockHttpRequest request) {
        var body = request.body();
        var parsed = body.length == 0 ? null : parseBody(body);
        return parsed != null ? parsed : new LinkedHashMap<>();
    }

    private @Nullable Map<String, Object> parseBody(byte[] body) {
        try {
            return JsonTree.asObject(JsonTree.parse(body));
            // A body that is no JSON object reads as absent, whichever way the parser refuses it.
        } catch (IOException _) {
            return null;
        }
    }

    private @Nullable HoldRecord holdFor(String planId) {
        for (var hold : controlHolds.values()) {
            if (hold.subjectId().equals(planId)) {
                return hold;
            }
        }
        return null;
    }

    private void handleGetPlanActions(MockHttpResponse response, String planId) throws IOException {
        synchronized (controlLock) {
            response.json(200, buildPlanActions(planId).toMap());
        }
    }

    private void handleGetEpicActions(MockHttpResponse response, String epicId) throws IOException {
        synchronized (controlLock) {
            // The mode and the overlap limit ride beside the acts, as the operators of the epic's bar
            // read them: without them the panel cannot flip the mode it does not know.
            var body = new LinkedHashMap<String, Object>(buildEpicActions(epicId).toMap());
            body.put("auto_enabled", controlEpicAuto.getOrDefault(epicId, true));
            body.put(FIELD_OVERLAP_MAX_FILES, controlEpicOverlap.getOrDefault(epicId, 0));
            response.json(200, body);
        }
    }

    private void handlePlanAction(MockHttpRequest request, MockHttpResponse response, String planId, String action)
            throws IOException {
        var actionRequest = PlanActionRequest.fromMap(readBodyMap(request));
        var published = new ArrayList<Map.Entry<String, Object>>();
        Map<String, Object> resp;
        synchronized (controlLock) {
            if (!controlPlanStates.containsKey(planId)) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, MESSAGE_PLAN_NOT_FOUND + planId));
                return;
            }
            var availability = buildPlanActions(planId).action(action);
            if (availability == null) {
                response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(), KEY_MESSAGE,
                        planId + " is " + controlPlanStates.get(planId)));
                return;
            }
            if (!availability.available()) {
                response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                        KEY_REASON, availability.reason() != null ? availability.reason() : ""));
                return;
            }
            switch (action) {
                case ACTION_PAUSE -> {
                    var point = actionRequest.point() != null ? actionRequest.point() : "task";
                    controlPlanStates.put(planId, ACTIVITY_PAUSING);
                    controlPlanPausePoints.put(planId, point);
                    controlPlanOverrides.put(planId, ACTIVITY_PAUSING);
                    published.add(Map.entry(ActivityChangedEvent.EVENT_NAME,
                            planActivityEvent(planId, ACTIVITY_PAUSING, point)));
                }
                case ACTION_START -> {
                    controlPlanStates.put(planId, ACTIVITY_RUNNING);
                    controlPlanPausePoints.remove(planId);
                    controlPlanOverrides.put(planId, ACTIVITY_RUNNING);
                    published.add(Map.entry(ActivityChangedEvent.EVENT_NAME,
                            planActivityEvent(planId, ACTIVITY_RUNNING, null)));
                }
                case ACTION_CANCEL, ACTION_ABANDON -> endPlanByAction(
                        planId, actionRequest.reason(), published);
                default -> {
                    // chat and settings open a dialogue; the state is unchanged
                }
            }
            var built = new LinkedHashMap<String, Object>();
            built.put(KEY_STATUS, "ok");
            built.putAll(buildPlanActions(planId).toMap());
            resp = built;
        }
        // The transitions are published before the answer is written, and after the control lock is
        // released: the chat registry takes its own lock and calls back into these facts, so the two
        // must never be held in the other order, and a failed write must not silence the transitions.
        for (var transition : published) {
            broadcastEvent(transition.getKey(), transition.getValue());
        }
        response.json(200, resp);
    }

    private void handleEpicAction(MockHttpRequest request, MockHttpResponse response, String epicId, String action)
            throws IOException {
        var actionRequest = PlanActionRequest.fromMap(readBodyMap(request));
        // The transitions are published after the control lock is released: the chat registry takes
        // its own lock and calls back into these facts, so the two must never be held in the other order.
        var published = new ArrayList<Map.Entry<String, Object>>();
        Map<String, Object> resp;
        synchronized (controlLock) {
            if (!controlEpicStates.containsKey(epicId)) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, epicNotFound(epicId)));
                return;
            }
            var availability = buildEpicActions(epicId).action(action);
            if (availability == null) {
                response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(), KEY_MESSAGE,
                        epicId + " is " + controlEpicStates.get(epicId)));
                return;
            }
            if (!availability.available()) {
                response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                        KEY_REASON, availability.reason() != null ? availability.reason() : ""));
                return;
            }
            var answer = new LinkedHashMap<String, Object>();
            switch (action) {
                case ACTION_AUTO -> applyAuto(epicId, actionRequest, published);
                case ACTION_COMMON_FILES -> {
                    var value = actionRequest.extra().get(KEY_COUNT);
                    if (value instanceof Number number) {
                        controlEpicOverlap.put(epicId, number.intValue());
                    }
                }
                case ACTION_CANCEL -> {
                    controlEpicStates.put(epicId, STATE_ENDED);
                    // The end of the epic ends its own holds, with or without its plans.
                    clearHoldsOf(epicId).forEach(cleared ->
                            published.add(Map.entry(HoldChangedEvent.EVENT_CLEARED, cleared)));
                    if (Boolean.TRUE.equals(actionRequest.withPlans())) {
                        published.addAll(cancelEpicPlans(epicId, actionRequest.reason()));
                    }
                }
                case ACTION_NEXT -> answer.putAll(startNextEpicPlan(epicId,
                        Boolean.TRUE.equals(actionRequest.overScope()), published));
                default -> {
                    // decompose, findings, watches, archive, chat: the epic rests between its events
                }
            }
            var built = new LinkedHashMap<String, Object>();
            built.put(KEY_STATUS, "ok");
            built.put("auto_enabled", controlEpicAuto.getOrDefault(epicId, true));
            built.put(FIELD_OVERLAP_MAX_FILES, controlEpicOverlap.getOrDefault(epicId, 0));
            built.putAll(buildEpicActions(epicId).toMap());
            built.putAll(answer);
            resp = built;
        }
        for (var transition : published) {
            broadcastEvent(transition.getKey(), transition.getValue());
        }
        response.json(200, resp);
    }

    /**
     * Ends every plan of the epic that has not ended, each with its own {@code cancelled} event, so
     * that an ended epic lists no row still to run; a plan that already ended keeps the outcome it
     * ended with and is not told again.
     *
     * @param epicId the epic being cancelled
     * @param reason the operator's reason, or {@code null}
     * @return the transitions to publish once the control lock is released
     */
    private List<Map.Entry<String, Object>> cancelEpicPlans(String epicId, @Nullable String reason) {
        var transitions = new ArrayList<Map.Entry<String, Object>>();
        var cancelledReason = reason != null ? reason : "Cancelled by operator";
        for (var planId : epicPlanIds(epicId)) {
            if (planEnded(epicId, planId)) {
                if (!rowEnded(epicId, planId)) {
                    setRowStatus(epicId, planId, endedRowStatus(planId));
                }
                clearHoldsOf(planId).forEach(cleared ->
                        transitions.add(Map.entry(HoldChangedEvent.EVENT_CLEARED, cleared)));
                continue;
            }
            controlPlanStates.put(planId, STATE_ENDED);
            controlPlanPausePoints.remove(planId);
            setRowStatus(epicId, planId, STATUS_CANCELLED);
            transitions.add(Map.entry(EventName.SCOPE_ENDED.wire(), planCancelled(planId, cancelledReason)));
            clearHoldsOf(planId).forEach(cleared ->
                    transitions.add(Map.entry(HoldChangedEvent.EVENT_CLEARED, cleared)));
            controlPlanEpics.putIfAbsent(planId, epicId);
        }
        return transitions;
    }

    /**
     * The row status of a plan that ended before the epic's cancel: the outcome it ended with, so a
     * shipped or failed plan keeps its own result; a plan that ended without a recorded outcome falls
     * back to the cancel's word.
     *
     * @param planId the ended plan
     * @return the row status
     */
    private String endedRowStatus(String planId) {
        var outcome = startRegistry.endedOutcome(planId);
        return outcome == null ? STATUS_CANCELLED : outcome;
    }

    /**
     * @param epicId the epic
     * @param planId one of its plans
     * @return whether the plan has ended: by its control state, by the activity an event recorded for
     *         it, or by the status its row already shows
     */
    private boolean planEnded(String epicId, String planId) {
        return STATE_ENDED.equals(controlPlanStates.get(planId))
                || STATE_ENDED.equals(planActivities.get(planId))
                || rowEnded(epicId, planId);
    }

    /**
     * @param epicId the epic
     * @param planId one of its plans
     * @return whether the plan's row already shows an ended plan
     */
    private boolean rowEnded(String epicId, String planId) {
        var resource = controlEpics.get(epicId);
        if (resource == null) {
            return false;
        }
        for (var row : epicRows(resource)) {
            if (planId.equals(row.planId())) {
                return STATE_ENDED.equals(planStateOf(rowStatusOf(epicId, row)));
            }
        }
        return false;
    }

    /**
     * Starts the epic's next launchable row in the queue's order, when a place is free or the operator
     * starts it over the full scope, or answers why no row starts, per staged row. The scope stays as it
     * is either way.
     *
     * @param epicId    the epic whose next plan the operator asked for
     * @param overScope whether the row starts without a free place
     * @param published collects the transition of a started row
     * @return the members the answer carries: the started plan, or the rows that cannot start
     */
    private Map<String, Object> startNextEpicPlan(String epicId, boolean overScope,
            List<Map.Entry<String, Object>> published) {
        var answer = new LinkedHashMap<String, Object>();
        var resource = controlEpics.get(epicId);
        if (resource == null) {
            throw new IllegalStateException("next is unavailable when the epic lists no row: " + epicId);
        }
        var rows = epicRows(resource);
        var launchable = firstLaunchableRow(epicId, rows);
        var scope = controlEpicScope.getOrDefault(epicId, resource.scope());
        var place = overScope || countRunning(epicId, rows) < scope;
        if (launchable == null || !place) {
            answer.put(FIELD_NOT_STARTED, notStartedRows(epicId, rows));
            return answer;
        }
        startEpicRow(epicId, launchable.planId(), published);
        answer.put(FIELD_STARTED_PLAN, launchable.planId());
        return answer;
    }

    /**
     * Starts one row: the row and its plan run, and the transition is published as a plan resuming.
     *
     * @param epicId    the epic that lists the row
     * @param planId    the plan to start
     * @param published collects the transition
     */
    private void startEpicRow(String epicId, String planId, List<Map.Entry<String, Object>> published) {
        setRowStatus(epicId, planId, ACTIVITY_RUNNING);
        controlPlanStates.put(planId, ACTIVITY_RUNNING);
        controlPlanPausePoints.remove(planId);
        controlPlanEpics.put(planId, epicId);
        published.add(Map.entry(ActivityChangedEvent.EVENT_NAME,
                planActivityEvent(planId, ACTIVITY_RUNNING, null)));
        published.add(Map.entry(EventName.EPIC_ROW_CHANGED.wire(),
                Map.of(EventEnvelope.FIELD_SCOPE, new EventScope(EventScopeKind.EPIC, epicId, null).toMap(),
                        KEY_EPIC_ID, epicId, KEY_PLAN_ID, planId, KEY_STATUS, ACTIVITY_RUNNING)));
    }

    private Map<String, Object> planActivityEvent(String planId, String activity, @Nullable String point) {
        var seq = controlPlanActionSeq.merge(planId, 1, Integer::sum);
        return CatalogueEvents.withOwn(new ActivityChangedEvent(planId, activity, point).toMap(),
                Map.of(ACTION_SEQ_KEY, seq));
    }

    /**
     * @param epicId the epic
     * @param rows   the epic's rows in the queue's order
     * @return the first staged row that waits for nothing, or {@code null} when no row can start
     */
    private @Nullable WorkRow firstLaunchableRow(String epicId, List<WorkRow> rows) {
        for (var row : rows) {
            // A plan that ended by its own act may still show a staged row: it is not started again.
            if (STATUS_STAGED.equals(rowStatusOf(epicId, row)) && mayStartWhenAPlaceIsFree(row)
                    && !planEnded(epicId, row.planId())) {
                return row;
            }
        }
        return null;
    }

    /**
     * @param row one of the epic's rows
     * @return whether the row can start as soon as a place is free: it waits for nothing, or for the
     *         place itself; a dependency, an overlap, a lock or a wait the closed set refuses keeps it
     */
    private static boolean mayStartWhenAPlaceIsFree(WorkRow row) {
        var wait = row.waits();
        return row.waitReason() == null || EpicWaitReason.NONE == wait || EpicWaitReason.SCOPE == wait;
    }

    /**
     * @param epicId the epic
     * @param rows   the epic's rows
     * @return how many of its plans run, a pausing or paused one counted as running, as the engine's
     *         admission tests do
     */
    private int countRunning(String epicId, List<WorkRow> rows) {
        var running = 0;
        for (var row : rows) {
            var planId = row.planId();
            if (STATE_ENDED.equals(controlPlanStates.get(planId)) || STATE_ENDED.equals(planActivities.get(planId))) {
                // An ended plan occupies no place, whatever its row still shows.
                continue;
            }
            var status = rowStatusOf(epicId, row);
            if (ACTIVITY_RUNNING.equals(status) || ACTIVITY_PAUSING.equals(status) || ACTIVITY_PAUSED.equals(status)) {
                running++;
            }
        }
        return running;
    }

    /**
     * @param epicId the epic
     * @param rows   the epic's rows
     * @return one entry per staged row, naming why it does not start
     */
    private List<Map<String, Object>> notStartedRows(String epicId, List<WorkRow> rows) {
        var notStarted = new ArrayList<Map<String, Object>>();
        for (var row : rows) {
            // A plan that already ended waits for nothing: it is not one the answer names.
            if (!STATUS_STAGED.equals(rowStatusOf(epicId, row)) || planEnded(epicId, row.planId())) {
                continue;
            }
            var entry = new LinkedHashMap<String, Object>();
            entry.put(KEY_PLAN_ID, row.planId());
            if (mayStartWhenAPlaceIsFree(row)) {
                // The row could start if a place were free, so the place is what it waits for.
                entry.put(FIELD_WAIT_REASON, EpicWaitReason.SCOPE.value());
            } else if (row.waits() != null) {
                entry.put(FIELD_WAIT_REASON, row.waits().value());
                if (row.waitPlanId() != null) {
                    entry.put(FIELD_WAIT_PLAN_ID, row.waitPlanId());
                }
            } else {
                // The scenario's own word, which the closed set refuses: echoed, never read as "can start".
                entry.put(FIELD_WAIT_REASON, row.waitReason());
            }
            notStarted.add(entry);
        }
        return notStarted;
    }

    /**
     * @param epicId the epic
     * @return every plan the epic names: its rows' plans and the plans whose control entry names it
     */
    private List<String> epicPlanIds(String epicId) {
        var planIds = new LinkedHashSet<String>();
        var resource = controlEpics.get(epicId);
        if (resource != null) {
            for (var row : epicRows(resource)) {
                planIds.add(row.planId());
            }
        }
        controlPlanEpics.forEach((planId, epic) -> {
            if (epicId.equals(epic)) {
                planIds.add(planId);
            }
        });
        return List.copyOf(planIds);
    }

    /**
     * @param resource the epic's fixture resource
     * @return its rows in the queue's order, workstream after workstream
     */
    private static List<WorkRow> epicRows(EpicResource resource) {
        var rows = new ArrayList<WorkRow>();
        for (var workstream : resource.workstreams()) {
            rows.addAll(workstream.rows());
        }
        return rows;
    }

    /**
     * @param epicId the epic
     * @param row    one of its rows
     * @return the row's status as the mock now lists it, the fixture's when no act moved it
     */
    private String rowStatusOf(String epicId, WorkRow row) {
        var moved = controlEpicRowStates.get(epicId);
        var status = moved != null ? moved.get(row.planId()) : null;
        return status != null ? status : row.status();
    }

    /**
     * @param epicId the epic
     * @param planId the plan whose row moved
     * @param status the row's new status
     */
    private void setRowStatus(String epicId, String planId, String status) {
        controlEpicRowStates.computeIfAbsent(epicId, _ -> new LinkedHashMap<>()).put(planId, status);
    }

    /**
     * @param epicId   the epic
     * @param resource the epic's fixture resource
     * @return the epic's workstreams with every row at the status the mock now lists
     */
    private List<Map<String, Object>> overlaidWorkstreams(String epicId, EpicResource resource) {
        var workstreams = new ArrayList<Map<String, Object>>(resource.workstreams().size());
        for (var workstream : resource.workstreams()) {
            var map = new LinkedHashMap<>(workstream.toMap());
            var rows = new ArrayList<Map<String, Object>>(workstream.rows().size());
            for (var row : workstream.rows()) {
                var status = rowStatusOf(epicId, row);
                rows.add(status.equals(row.status()) ? row.toMap() : movedRow(row, status).toMap());
            }
            map.put("rows", rows);
            workstreams.add(map);
        }
        return workstreams;
    }

    /**
     * @param row    the fixture's row
     * @param status the row's status after an act
     * @return the row with that status and no wait left
     */
    private static WorkRow movedRow(WorkRow row, String status) {
        return new WorkRow(row.planId(), row.title(), status, null, null, null, List.of(),
                row.pullRequestNumber(), row.pullRequestUrl(), row.change(), row.objective(),
                row.deliverables(), row.surface(), row.dependencies());
    }

    private void applyAuto(String epicId, PlanActionRequest actionRequest,
            List<Map.Entry<String, Object>> published) {
        var enabled = actionRequest.extra().get(FIELD_ENABLED);
        var autoChanged = false;
        if (enabled instanceof Boolean flag) {
            controlEpicAuto.put(epicId, flag);
            autoChanged = true;
        } else {
            var mode = actionRequest.extra().get("mode");
            if (mode != null) {
                controlEpicAuto.put(epicId, "on".equalsIgnoreCase(String.valueOf(mode)));
                autoChanged = true;
            }
        }
        var commonFiles = actionRequest.extra().get(ACTION_COMMON_FILES);
        if (commonFiles instanceof Number number) {
            controlEpicOverlap.put(epicId, number.intValue());
        }
        if (autoChanged) {
            published.add(Map.entry(EventName.EPIC_AUTO_CHANGED.wire(), CatalogueEvents.withOwn(
                    Map.of(KEY_AUTO_START, controlEpicAuto.getOrDefault(epicId, true)), Map.of(KEY_EPIC_ID, epicId))));
        }
    }

    /** Whether the hold is one of the route's subject: an epic's route serves an epic's holds only, a plan's none of an epic. */
    private static boolean ofRoute(HoldRecord hold, boolean epicRoute) {
        return epicRoute == PlanStartResult.KIND_EPIC.equals(hold.subjectKind());
    }

    private void handleListHolds(MockHttpResponse response, String planId, boolean epicRoute) throws IOException {
        var list = new ArrayList<Map<String, Object>>();
        synchronized (controlLock) {
            for (var hold : controlHolds.values()) {
                if (hold.subjectId().equals(planId) && ofRoute(hold, epicRoute)) {
                    list.add(hold.toMap());
                }
            }
        }
        response.json(200, list);
    }

    private void handleResolveHold(MockHttpRequest request, MockHttpResponse response, String planId, String holdId,
            boolean epicRoute) throws IOException {
        var resolution = HoldResolutionRequest.fromMap(readBodyMap(request));
        // The events are published after the control lock is released: the chat registry takes its own
        // lock and calls back into these facts, so the two must never be held in the other order.
        var published = new ArrayList<Runnable>();
        HoldResolutionResult result;
        synchronized (controlLock) {
            var hold = controlHolds.get(holdKey(planId, holdId));
            if (hold == null || !ofRoute(hold, epicRoute)) {
                response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND, KEY_MESSAGE, "Hold not found: " + holdId));
                return;
            }
            if (!hold.offers(resolution.act())) {
                response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(), KEY_MESSAGE,
                        "Hold " + holdId + " does not offer act " + resolution.act()));
                return;
            }
            var act = resolution.act();
            if ((ACTION_CANCEL.equals(act) || "cancel_epic".equals(act))
                    && epicRoute && controlEpicStates.containsKey(planId)) {
                // The hold is an epic's: its ending act ends the epic, never a plan of the same id.
                clearHoldsOf(planId).forEach(cleared -> published.add(
                        () -> broadcastEvent(HoldChangedEvent.EVENT_CLEARED, cleared)));
                controlEpicStates.put(planId, STATE_ENDED);
                var given = resolution.reason();
                var ended = CatalogueEvents.withOwn(
                        CatalogueEvents.members(KEY_KIND, PlanStartResult.KIND_EPIC, KEY_ID, planId,
                                "terminal_reason", STATUS_CANCELLED, KEY_REASON, given == null ? "Ended by operator" : given),
                        Map.of());
                published.add(() -> broadcastEvent(EventName.SCOPE_ENDED.wire(), ended));
                result = new HoldResolutionResult(holdId, true, null, planId);
            } else if (isEndingHoldAct(act)) {
                result = endPlanByHold(planId, holdId, hold, act, resolution.reason(), published);
            } else if (ACTION_REBASELINE.equals(act)) {
                result = rebaselineProject(planId, holdId, published);
            } else if (releasesHold(hold, act) || observationReleases(planId, holdId, act)) {
                result = releaseHold(planId, holdId, hold, published);
            } else if (ACTION_OBSERVE_NOW.equals(act)) {
                // An observation that finds no change leaves the hold as it stands: it is no attempt.
                result = new HoldResolutionResult(holdId, false, hold.cause(), planId);
            } else {
                result = retryHold(planId, holdId, hold, published);
            }
        }
        published.forEach(Runnable::run);
        response.json(200, result.toMap());
    }

    /** True for an act that ends the plan the hold stops. */
    private static boolean isEndingHoldAct(String act) {
        return ACTION_ABORT.equals(act) || "end_plan".equals(act) || "cancel_epic".equals(act)
                || ACTION_CANCEL.equals(act);
    }

    /** True for an act that releases the hold; a retry of an integrity hold only counts an attempt. */
    private static boolean releasesHold(HoldRecord hold, String act) {
        var released = ACTION_ACCEPT.equals(act) || "accept".equals(act) || ACTION_REBASELINE.equals(act)
                || ACTION_RETRY.equals(act) || ACTION_RETRY_NOW.equals(act)
                || ACTION_RECYCLE_WORKER.equals(act) || "grant".equals(act)
                || "add_credential".equals(act) || "raise_budget".equals(act)
                || "give_up_removal".equals(act) || "give_up_landing".equals(act) || "give_up".equals(act)
                || "recycle".equals(act) || ACTION_CANCEL_RUN.equals(act);
        return released && !(HOLD_KIND_INTEGRITY.equals(hold.kind()) && ACTION_RETRY.equals(act));
    }

    /** True when the act observes an overdue wait whose awaited object the state scripts as changed. */
    private boolean observationReleases(String planId, String holdId, String act) {
        return ACTION_OBSERVE_NOW.equals(act) && controlObservedChanges.contains(holdKey(planId, holdId));
    }

    /** Ends the plan: clears its holds, then queues the cancellation; called under the control lock. */
    private HoldResolutionResult endPlanByHold(String planId, String holdId, HoldRecord hold, String act,
            @Nullable String reason, List<Runnable> published) {
        clearHoldsOf(planId).forEach(cleared -> published.add(
                () -> broadcastEvent(HoldChangedEvent.EVENT_CLEARED, cleared)));
        controlPlanStates.put(planId, STATE_ENDED);
        controlPlanPausePoints.remove(planId);
        var integrity = HOLD_KIND_INTEGRITY.equals(hold.kind()) || ACTION_ABORT.equals(act);
        var endReason = reason;
        if (endReason == null) {
            endReason = integrity ? "Integrity hold aborted" : "Ended by operator";
        }
        var ended = planEnded(planId, endReason, integrity ? STATUS_ABORTED : STATUS_CANCELLED);
        published.add(() -> broadcastEvent(EventName.SCOPE_ENDED.wire(), ended));
        return new HoldResolutionResult(holdId, true, null, planId);
    }

    /**
     * Accepts the project's changed git metadata as baseline: clears the matching metadata holds
     * of every plan of the same project, resumes each plan only once no hold remains, and leaves
     * unrelated holds untouched.
     */
    private HoldResolutionResult rebaselineProject(String planId, String holdId, List<Runnable> published) {
        var projects = planProjects();
        var project = projects.get(planId);
        var cleared = new ArrayList<HoldRecord>();
        var iterator = controlHolds.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var candidate = entry.getValue();
            var sameProject = planId.equals(candidate.subjectId())
                    || (project != null && project.equals(projects.get(candidate.subjectId())));
            if (sameProject && HOLD_KIND_INTEGRITY.equals(candidate.kind())
                    && "git_metadata_changed".equals(candidate.cause())) {
                cleared.add(candidate);
                iterator.remove();
            }
        }
        for (var entry : cleared) {
            var event = holdEvent(EventName.HOLD_CLEARED, entry);
            published.add(() -> broadcastEvent(HoldChangedEvent.EVENT_CLEARED, event));
        }
        var subjects = new LinkedHashSet<String>();
        subjects.add(planId);
        for (var entry : cleared) {
            subjects.add(entry.subjectId());
        }
        for (var subject : subjects) {
            var stillHeld = controlHolds.values().stream()
                    .anyMatch(held -> subject.equals(held.subjectId()));
            if (!stillHeld && "held".equals(controlPlanStates.get(subject))) {
                controlPlanStates.put(subject, ACTIVITY_RUNNING);
                planActivities.put(subject, ACTIVITY_RUNNING);
                controlPlanOverrides.put(subject, ACTIVITY_RUNNING);
                var event = planActivityEvent(subject, ACTIVITY_RUNNING, null);
                published.add(() -> broadcastEvent(ActivityChangedEvent.EVENT_NAME, event));
            }
        }
        return new HoldResolutionResult(holdId, true, null, planId);
    }

    /** Releases the hold and resumes a held plan; called under the control lock. */
    private HoldResolutionResult releaseHold(String planId, String holdId, HoldRecord hold,
            List<Runnable> published) {
        controlHolds.remove(holdKey(planId, holdId));
        if ("held".equals(controlPlanStates.get(planId))) {
            controlPlanStates.put(planId, ACTIVITY_RUNNING);
        }
        if ("held".equals(controlEpicStates.get(planId))) {
            controlEpicStates.put(planId, ACTIVITY_RUNNING);
        }
        var cleared = holdEvent(EventName.HOLD_CLEARED, hold);
        published.add(() -> broadcastEvent(HoldChangedEvent.EVENT_CLEARED, cleared));
        return new HoldResolutionResult(holdId, true, null, planId);
    }

    /** Keeps the hold and counts one more attempt; called under the control lock. */
    private HoldResolutionResult retryHold(String planId, String holdId, HoldRecord hold,
            List<Runnable> published) {
        var updated = new HoldRecord(hold.holdId(), hold.subjectId(), hold.subjectKind(), hold.kind(),
                hold.cause(), hold.attempts() + 1, Instant.now(), hold.filePath(), hold.recordedSize(),
                hold.recordedDigest(), hold.currentSize(), hold.currentDigest(), hold.acts(),
                hold.pullRequestUrl(), hold.since(), hold.awaited(), hold.planId());
        controlHolds.put(holdKey(planId, holdId), updated);
        var changed = holdEvent(EventName.HOLD_CHANGED, updated);
        published.add(() -> broadcastEvent(HoldChangedEvent.EVENT_CHANGED, changed));
        return new HoldResolutionResult(holdId, false, updated.cause(), planId);
    }

    /**
     * @param event the hold event's name
     * @param hold  the hold it is about
     * @return the event as it travels through the mock: the catalogue's members, a cleared hold as
     *         cleared by an act, and for the mock itself what the hold is on, which a client reads from
     *         the envelope's scope
     */
    private static Map<String, Object> holdEvent(EventName event, HoldRecord hold) {
        var declared = hold.kind();
        var kind = declared == null ? HOLD_KIND_CONDITION : declared;
        return CatalogueEvents.withOwn(
                new HoldChangedEvent(event, hold.holdId(), kind, event == EventName.HOLD_CLEARED ? "act" : null).toMap(),
                Map.of("subject_id", hold.subjectId(), "subject_kind", hold.subjectKind(),
                        KEY_REASON, hold.cause()));
    }

    /**
     * @param planId the plan the operator ended
     * @param reason the operator's reason
     * @return its {@code scope.ended} as it travels through the mock
     */
    private void endPlanByAction(String planId, @Nullable String given,
            List<Map.Entry<String, Object>> published) {
        var integrity = controlHolds.values().stream()
                .anyMatch(hold -> planId.equals(hold.subjectId())
                        && HOLD_KIND_INTEGRITY.equals(hold.kind()));
        controlPlanStates.put(planId, STATE_ENDED);
        controlPlanPausePoints.remove(planId);
        controlPlanOverrides.put(planId, STATE_ENDED);
        var reason = given;
        if (reason == null) {
            reason = integrity ? "Integrity hold aborted" : "Cancelled by operator";
        }
        published.add(Map.entry(EventName.SCOPE_ENDED.wire(),
                planEnded(planId, reason, integrity ? STATUS_ABORTED : STATUS_CANCELLED)));
        clearHoldsOf(planId).forEach(cleared ->
                published.add(Map.entry(HoldChangedEvent.EVENT_CLEARED, cleared)));
    }

    private static Map<String, Object> planCancelled(String planId, String reason) {
        return planEnded(planId, reason, STATUS_CANCELLED);
    }

    private static Map<String, Object> planEnded(String planId, String reason, String outcome) {
        return CatalogueEvents.withOwn(
                CatalogueEvents.members(KEY_KIND, PlanStartResult.KIND_PLAN, KEY_ID, planId,
                        "terminal_reason", outcome, KEY_REASON, reason),
                Map.of(KEY_PLAN_ID, planId, CONST_OUTCOME, outcome));
    }

    /**
     * Clears every hold the plan carries, because ending the plan ends all of them.
     *
     * @param planId the plan being ended
     * @return the {@code hold.cleared} payloads of the holds it cleared, to publish after the lock
     */
    private List<Map<String, Object>> clearHoldsOf(String planId) {
        var cleared = new ArrayList<Map<String, Object>>();
        var iterator = controlHolds.values().iterator();
        while (iterator.hasNext()) {
            var candidate = iterator.next();
            if (planId.equals(candidate.subjectId())) {
                cleared.add(holdEvent(EventName.HOLD_CLEARED, candidate));
                iterator.remove();
            }
        }
        return cleared;
    }

    private void handleGetPlanSettings(MockHttpResponse response, String planId) throws IOException {
        synchronized (controlLock) {
            var values = controlSettings.get(planId);
            var revision = controlSettingsRevisions.getOrDefault(planId, 1);
            var list = values != null ? new ArrayList<>(values.values()) : new ArrayList<PlanSettingsValue>();
            response.json(200, new PlanSettingsRecord(planId, revision, list).toMap());
        }
    }

    private void handleUpdatePlanSettings(MockHttpRequest request, MockHttpResponse response, String planId)
            throws IOException {
        var update = PlanSettingsUpdateRequest.fromMap(readBodyMap(request));
        synchronized (controlLock) {
            var revision = controlSettingsRevisions.getOrDefault(planId, 1);
            if (STATE_ENDED.equals(controlPlanStates.get(planId))) {
                response.json(409, PlanSettingsUpdateResult.tooLate(STATE_ENDED).toMap());
                return;
            }
            if (update.revision() != revision) {
                response.json(409, PlanSettingsUpdateResult.conflict(revision, currentValue(planId, update.aspect())).toMap());
                return;
            }
            if (KEY_LANDING.equals(update.aspect()) && "landing.main".equals(update.value())) {
                // plan-settings.validate refuses a value the project does not allow; the catalogue's
                // code for a request value the endpoint refuses is invalid_arguments (400).
                response.json(ApiErrorCode.INVALID_ARGUMENTS.status(),
                        Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(),
                                KEY_REASON, "the base branch of pm-mcp-clients is protected",
                                "value", update.value()));
                return;
            }
            var values = controlSettings.computeIfAbsent(planId, _ -> new LinkedHashMap<>());
            var newRevision = revision + 1;
            values.put(update.aspect(), new PlanSettingsValue(update.aspect(), update.value(), "plan", List.of()));
            controlSettingsRevisions.put(planId, newRevision);
            response.json(200, PlanSettingsUpdateResult.applied(newRevision).toMap());
        }
    }

    private String currentValue(String planId, String aspect) {
        var values = controlSettings.get(planId);
        var setting = values != null ? values.get(aspect) : null;
        var value = setting != null ? setting.value() : null;
        return value != null ? value : "";
    }

    private void handleGetEpicResource(MockHttpResponse response, String epicId) throws IOException {
        synchronized (controlLock) {
            var held = controlEpics.get(epicId);
            // An epic only a project's row lists is served from that row.
            var resource = held != null ? held : listedEpicResource(epicId);
            if (resource == null) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, epicNotFound(epicId)));
                return;
            }
            var map = new LinkedHashMap<>(resource.toMap());
            map.put(KEY_STATE, controlEpicStates.getOrDefault(epicId, resource.state()));
            map.put("workstreams", overlaidWorkstreams(epicId, resource));
            var overlap = controlEpicOverlap.get(epicId);
            if (overlap != null) {
                map.put(FIELD_OVERLAP_MAX_FILES, overlap);
            }
            map.put(SCOPE_KEY, controlEpicScope.getOrDefault(epicId, resource.scope()));
            response.json(200, map);
        }
    }

    private void handleGetTokens(MockHttpResponse response, String subjectId) throws IOException {
        synchronized (controlLock) {
            var epic = controlEpics.get(subjectId);
            if (epic != null) {
                response.json(200, epic.tokens().toMap());
                return;
            }
            for (var resource : controlEpics.values()) {
                for (var plan : resource.tokens().plans()) {
                    if (plan.planId().equals(subjectId)) {
                        response.json(200, plan.figure().toMap());
                        return;
                    }
                }
            }
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, "No tokens for " + subjectId));
        }
    }

    private void handleGetArchiveCheck(MockHttpResponse response, String epicId) throws IOException {
        synchronized (controlLock) {
            var check = controlArchiveChecks.get(epicId);
            if (check == null) {
                response.json(404, Map.of(KEY_ERROR, epicKnownUnderControlLock(epicId)
                                ? ERR_TARGET_NOT_FOUND : ERR_SCOPE_NOT_FOUND,
                        KEY_MESSAGE, "No archive check for epic: " + epicId));
                return;
            }
            response.json(200, check.toMap());
        }
    }

    private void handleGetReview(MockHttpResponse response, String epicId, String register) throws IOException {
        synchronized (controlLock) {
            var review = controlReviews.get(reviewKey(epicId, register));
            if (review == null) {
                response.json(404, Map.of(KEY_ERROR, epicKnownUnderControlLock(epicId)
                                ? ERR_TARGET_NOT_FOUND : ERR_SCOPE_NOT_FOUND,
                        KEY_MESSAGE, "No " + register + " review for epic: " + epicId));
                return;
            }
            response.json(200, review.toMap());
        }
    }

    /**
     * @param epicId an epic id
     * @return whether the scenario carries that epic, so a missing sub-resource is its target rather
     *     than the scope the address names; the caller holds {@code controlLock}
     */
    private boolean epicKnownUnderControlLock(String epicId) {
        return controlEpics.containsKey(epicId);
    }

    /**
     * @param epicId an epic id
     * @return the code a missing decomposition stands for: the target when the epic exists, the scope
     *     when the address names an epic the scenario does not carry
     */
    private String decompositionMissingCode(String epicId) {
        synchronized (controlLock) {
            return controlEpics.containsKey(epicId) ? ERR_TARGET_NOT_FOUND : ERR_SCOPE_NOT_FOUND;
        }
    }

    private void handleGetControlDecomposition(MockHttpResponse response, String epicId) throws IOException {
        synchronized (decompositionLock) {
            var cut = decompositions.get(epicId);
            if (cut == null) {
                response.json(404, Map.of(KEY_ERROR, decompositionMissingCode(epicId),
                        KEY_MESSAGE, MESSAGE_NO_DECOMPOSITION + epicId));
                return;
            }
            response.json(200, toControlDecomposition(cut).toMap());
        }
    }

    private static DecompositionResource toControlDecomposition(EpicDecomposition cut) {
        var workstreams = new ArrayList<DecompositionWorkstream>();
        var workstreamOrder = 1;
        for (var workstream : cut.workstreams()) {
            var plans = new ArrayList<DecompositionPlan>();
            var planOrder = 1;
            for (var plan : workstream.stagedPlans()) {
                var change = StagedPlanRecord.STATUS_STAGED.equals(plan.status()) ? null : plan.status();
                plans.add(new DecompositionPlan(plan.planId(), plan.title(), plan.objective(), List.of(),
                        plan.expectedSurface(), plan.dependencies(), planOrder, change, plan.isLocked()));
                planOrder++;
            }
            workstreams.add(new DecompositionWorkstream(workstream.id(), workstream.name(),
                    workstream.description(), workstreamOrder, plans));
            workstreamOrder++;
        }
        var checks = new ArrayList<DecompositionCheck>();
        for (var finding : cut.findings()) {
            var planId = finding.affectedPlans().isEmpty() ? null : finding.affectedPlans().getFirst();
            checks.add(new DecompositionCheck(planId, finding.severity().wireValue(), finding.message()));
        }
        return new DecompositionResource(cut.epicId(), cut.status().wireValue(), cut.revision(), workstreams,
                checks);
    }

    private static @Nullable String queryValue(MockHttpRequest request, String name) {
        var query = request.query();
        if (query == null) {
            return null;
        }
        for (var part : query.split("&")) {
            var separator = part.indexOf('=');
            var key = separator < 0 ? part : part.substring(0, separator);
            if (key.equals(name)) {
                return separator < 0 ? "" : URLDecoder.decode(part.substring(separator + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private void initDefaultReports() {
        var fixture = startRuntimeFixture();
        var reportsDeclared = fixture != null && fixture.containsKey(FIXTURE_REPORTS);
        synchronized (reportsLock) {
            mockReports.clear();
            var fixtureReports = fixtureObjects(fixture, FIXTURE_REPORTS);
            if (!reportsDeclared) {
                mockReports.add(new ReportItem(
                        "rep-0142",
                        new ReportFrom(CONST_PM_MCP_CLIENTS, CONST_RELAY_HARDENING, CONST_FIX_RELAY),
                        ReportKind.PLAN_ENDED,
                        "ended: merged (#214)",
                        Map.of("plan", CONST_FIX_RELAY, CONST_OUTCOME, "merged (#214)"),
                        "3 of 3 deliverables · 2 h 40 min",
                        Instant.parse(CONST_TIME_11_20),
                        Instant.parse(CONST_TIME_11_20),
                        null, null, null,
                        "/api/v1/plans/fix-relay/completion"
                ));
                mockReports.add(new ReportItem(
                        "rep-0143",
                        new ReportFrom(CONST_PM_MCP_CLIENTS, CONST_RELAY_HARDENING, CONST_RELAY_TOKEN_STORE),
                        ReportKind.PLAN_STARTED,
                        "relay-token-store started by relay-hardening (2 of 3 at once)",
                        Map.of("plan", CONST_RELAY_TOKEN_STORE, "epic", CONST_RELAY_HARDENING, ACTIVITY_RUNNING, 2, SCOPE_KEY, 3, "by", "epic"),
                        null,
                        Instant.parse(CONST_TIME_11_21),
                        Instant.parse(CONST_TIME_11_21),
                        null, null, null,
                        "/api/v1/plans/relay-token-store"
                ));
                mockReports.add(new ReportItem(
                        "rep-0144",
                        new ReportFrom(CONST_PM_MCP_CLIENTS, CONST_RELAY_HARDENING, CONST_RELAY_DOCS),
                        ReportKind.EPIC_WAITS_OVERLAP,
                        "relay-docs waits: overlap with relay-auth-v2 (2 files)",
                        Map.of("plan", CONST_RELAY_DOCS, "other", CONST_RELAY_AUTH_V2, "files", 2),
                        null,
                        Instant.parse(CONST_TIME_11_21),
                        Instant.parse(CONST_TIME_11_21),
                        null, null, null,
                        "/api/v1/epics/relay-hardening"
                ));
                mockReports.add(new ReportItem(
                        "rep-0139",
                        new ReportFrom(CONST_PM_MCP_CLIENTS, null, CONST_DOCS_TYPO),
                        ReportKind.PLAN_ENDED,
                        "ended: no change",
                        Map.of("plan", CONST_DOCS_TYPO, CONST_OUTCOME, OUTCOME_NO_CHANGE),
                        null,
                        Instant.parse("2026-10-16T09:02:00Z"),
                        Instant.parse("2026-10-16T09:40:00Z"),
                        null, null, null,
                        "/api/v1/plans/docs-typo/completion"
                ));
                mockReports.add(new ReportItem(
                        "rep-0131",
                        new ReportFrom(CONST_PM_MCP_CORE, null, null),
                        ReportKind.PROJECT_ONBOARDED,
                        "pm-mcp-core is onboarded",
                        Map.of(KEY_PROJECT, CONST_PM_MCP_CORE),
                        null,
                        Instant.parse("2026-10-15T18:40:00Z"),
                        Instant.parse("2026-10-15T18:40:00Z"),
                        null, null, null,
                        "/api/v1/projects/pm-mcp-core"
                ));
                mockReports.add(new ReportItem(
                        "rep-0120",
                        new ReportFrom(CONST_PM_MCP_CLIENTS, CONST_RELAY_HARDENING, CONST_RELAY_AUTH_V2),
                        ReportKind.PLAN_ENDED,
                        "ended: merged (#210)",
                        Map.of("plan", CONST_RELAY_AUTH_V2, CONST_OUTCOME, "merged (#210)"),
                        null,
                        Instant.parse(CONST_TIME_10_14),
                        Instant.parse(CONST_TIME_10_14),
                        null, null, null,
                        "/api/v1/plans/relay-auth-v2/completion"
                ));
                mockReports.add(new ReportItem(
                        "rep-0110",
                        new ReportFrom(CONST_PM_MCP_CORE, null, null),
                        ReportKind.SOURCE_FLAGGED,
                        "A source of codeberg-issues was flagged: issue #4711",
                        Map.of("item", "codeberg-issues", KEY_SOURCE, "issue #4711"),
                        null,
                        Instant.parse("2026-10-13T08:00:00Z"),
                        Instant.parse("2026-10-13T08:00:00Z"),
                        null, null, null,
                        "/api/v1/sources/codeberg-issues"
                ));
            } else {
                for (var report : fixtureReports) {
                    mockReports.add(readFixture(() -> ReportItem.fromMap(report), "facts.runtime.reports"));
                }
            }
        }

        completionReports.clear();
        if (seedCompletionReportsFromFixture(fixture)) {
            return;
        }
        var fixRelayDeliverables = List.of(
                new DeliverableSummary("cursor write order", "done"),
                new DeliverableSummary("a test per transport, websocket and SSE", "done"),
                new DeliverableSummary("fsync of the cursor file", "done")
        );
        var fixRelayReplanning = List.of(
                new ReplanningRecord("the base moved", "09:55", "TASK-5 added", null)
        );
        var fixRelayDecisions = List.of(
                new DecisionRecord("Q-003", REBASE_ONTO_MAIN, DECISION_REBASE, OPERATOR_FIELD, "web", "iPad", null),
                new DecisionRecord("Q-005", "Pick transport", "sse", "delegated", null, null, null)
        );
        var fixRelayOwnCalls = List.of(
                new OwnCallRecord("shortcut", "reuse the existing SSE adapter for the websocket path",
                        "the single-subscriber path only", "a second subscriber connects", "conflicts",
                        "a test per transport, websocket and SSE"),
                new OwnCallRecord("design", "the relay writes the cursor, the client never does",
                        null, null, "consistent", null),
                new OwnCallRecord("dependency", "a file-backed cursor replaces the in-memory one",
                        null, null, "consistent", null)
        );
        var fixRelayChangeMap = new ChangeMapRecord(
                "relay ──> cursor ──> fsync\n  └────> sse ──────> websocket (not traced)",
                "partial", "the vendored tree is not tracked");
        var fixRelayComponents = new TokenComponentRecord(310000L, 62000L, 8000L, 29000L, 3000L);
        var fixRelayPhase = List.of(
                new TokenBreakdownItem("refine", 38000, 35000, 3000, 0, false, null, null),
                new TokenBreakdownItem("outline", 96000, 90000, 6000, 0, false, null, null),
                new TokenBreakdownItem(PHASE_EXECUTE, 241000, 222000, 19000, 3, true, null, fixRelayComponents),
                new TokenBreakdownItem("finalize", 37000, 33000, 4000, 0, false, null, null)
        );
        var fixRelayRole = List.of(
                new TokenBreakdownItem(ROLE_PLANNER, 128000, 120000, 8000, 0, false, "claude:opus-5.5 · high", null),
                new TokenBreakdownItem(ROLE_IMPLEMENTER, 270000, 247000, 23000, 0, false, "claude:sonnet-5.5 · medium", null),
                new TokenBreakdownItem(ROLE_REVIEWER, 14000, 13000, 1000, 3, true, "codex:gpt-5 · low", null)
        );
        var fixRelayModel = List.of(
                new TokenBreakdownItem("claude:opus-5.5", 128000, 120000, 8000, 0, false, null, null),
                new TokenBreakdownItem("claude:sonnet-5.5", 270000, 247000, 23000, 0, false, null, null),
                new TokenBreakdownItem(MODEL_CODEX_GPT_5, 14000, 13000, 1000, 3, true, null, null)
        );
        var fixRelayWaste = List.of(
                new TokenWasteRecord("no_product", 18000, 4, 2, "2 tasks"),
                new TokenWasteRecord("retries", 21000, 5, 2, "retryable 1 · stall 1"),
                new TokenWasteRecord("remediation", 13000, 4, 1, "returned with findings 1")
        );
        var fixRelayTokens = new TokenUsageRecord(
                412000, 380000, 32000, 9600, 6, 3, 38, 41, true,
                "their worker was terminated",
                fixRelayPhase, fixRelayRole, fixRelayModel, fixRelayWaste, 52000, 13
        );
        keepCompletionReport(new PlanCompletionReport(
                CONST_FIX_RELAY,
                CONST_FIX_RELAY,
                new ReportFrom(CONST_PM_MCP_CLIENTS, CONST_RELAY_HARDENING, CONST_FIX_RELAY),
                STATE_MERGED,
                "the pull request #214 was merged into main",
                214,
                "https://github.com/plan-marshall/pm-mcp-clients/pull/214",
                "—",
                Instant.parse("2026-10-16T08:40:00Z"),
                Instant.parse(CONST_TIME_11_20),
                9600,
                1200,
                "you",
                fixRelayDeliverables,
                fixRelayReplanning,
                fixRelayDecisions,
                fixRelayTokens,
                fixRelayOwnCalls,
                fixRelayChangeMap,
                null,
                null,
                new ChangeSize(12, 340, 27, 2), null
        ));

        keepCompletionReport(new PlanCompletionReport(
                CONST_DOCS_TYPO,
                CONST_DOCS_TYPO,
                new ReportFrom(CONST_PM_MCP_CLIENTS, null, CONST_DOCS_TYPO),
                "no_change",
                "no changes produced",
                null,
                null,
                "—",
                Instant.parse("2026-10-16T08:40:00Z"),
                Instant.parse("2026-10-16T09:00:00Z"),
                1200,
                0,
                null,
                List.of(),
                List.of(),
                List.of(),
                null
        ));
    }

    /**
     * Seeds the completion reports from the active scenario's {@code facts.runtime.completion_reports}
     * fixture, so a case state serves the outcome, waivers, phase timeline, and token breakdown it
     * declares.
     *
     * @param fixture the start state's runtime fixture, or {@code null}
     * @return {@code true} when the fixture declares the completion reports, so the Java defaults are
     *         not used; an explicitly empty array declares none
     */
    private boolean seedCompletionReportsFromFixture(@Nullable Map<String, Object> fixture) {
        if (fixture == null || !fixture.containsKey(FIXTURE_COMPLETION_REPORTS)) {
            return false;
        }
        for (var entry : fixtureObjects(fixture, FIXTURE_COMPLETION_REPORTS)) {
            keepCompletionReport(readFixture(() -> PlanCompletionReport.fromMap(entry), PATH_COMPLETION_REPORTS));
        }
        return true;
    }

    private void keepCompletionReport(PlanCompletionReport report) {
        completionReports.put(report.planId(), report);
    }

    /**
     * Helper to inject and broadcast a new report (for tests or simulations).
     *
     * @param item report item
     */
    public void addReportAndBroadcast(ReportItem item) {
        synchronized (reportsLock) {
            mockReports.add(0, item);
        }
        broadcastEvent(ReportSentEvent.EVENT_NAME,
                new ReportSentEvent(item.id(), item.kind().value(), item.from()).toMap());
    }

    /**
     * Serves the intent and outline records. The fixtures are static routes of a scenario; a request
     * for another plan or epic id is answered from the same fixture with its id replaced, so the
     * client's dynamic address is exercised without a fixture per id.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} if the request was answered here
     * @throws IOException on write failure
     */
    private boolean handleIntentRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!"GET".equals(request.method())) {
            return false;
        }
        var path = request.path();
        if (hasIdBetween(path, PATH_PLANS_PREFIX, SUFFIX_INTENT)) {
            var sub = path.substring(PATH_PLANS_PREFIX.length());
            var planId = sub.substring(0, sub.length() - SUFFIX_INTENT.length());
            if (planId.contains("/")) {
                return false;
            }
            // A scenario may carry a record of its own for one plan — the light lane's record carries
            // no non-goal list, one plan's builder check never ran, one plan has no record at all — and
            // every other plan is answered from the shared fixture with its id.
            var route = activeRoute("GET", PATH_PLANS_PREFIX + planId + SUFFIX_INTENT);
            if (route == null) {
                route = activeRoute("GET", FIXTURE_PLAN_INTENT);
            }
            return route != null
                    && serveIntentFixture(response, route, PlanIntentResource::fromMap,
                    PlanIntentResource.FIELD_PLAN_ID, planId);
        }
        if (hasIdBetween(path, PATH_PLANS_PREFIX, SUFFIX_OUTLINE)) {
            var sub = path.substring(PATH_PLANS_PREFIX.length());
            var planId = sub.substring(0, sub.length() - SUFFIX_OUTLINE.length());
            return !planId.contains("/")
                    && serveIntentFixture(response, FIXTURE_PLAN_OUTLINE, OutlineResource::fromMap,
                    OutlineResource.FIELD_PLAN_ID, planId);
        }
        if (hasIdBetween(path, PATH_EPICS_PREFIX, SUFFIX_INTENT)) {
            var sub = path.substring(PATH_EPICS_PREFIX.length());
            var epicId = sub.substring(0, sub.length() - SUFFIX_INTENT.length());
            return !epicId.contains("/")
                    && serveIntentFixture(response, FIXTURE_EPIC_INTENT, EpicIntentResource::fromMap,
                    EpicIntentResource.FIELD_EPIC_ID, epicId);
        }
        return false;
    }

    /**
     * @param path   the request path
     * @param prefix the fixed prefix
     * @param suffix the fixed suffix
     * @return {@code true} if the path carries at least one character between prefix and suffix
     */
    private static boolean hasIdBetween(String path, String prefix, String suffix) {
        return path.startsWith(prefix) && path.endsWith(suffix)
                && path.length() > prefix.length() + suffix.length();
    }

    private boolean serveIntentFixture(MockHttpResponse response, String fixturePath, FixtureReader reader,
            String idField, String id) throws IOException {
        var route = activeRoute("GET", fixturePath);
        return route != null && serveIntentFixture(response, route, reader, idField, id);
    }

    private boolean serveIntentFixture(MockHttpResponse response, RouteDefinition route, FixtureReader reader,
            String idField, String id) throws IOException {
        var representation = JsonTree.asObject(route.representation());
        if (representation == null) {
            return false;
        }
        if (route.status() < 200 || route.status() >= 300) {
            // A record the scenario does not serve answers with its error body, as the runtime does.
            response.json(route.status(), representation);
            return true;
        }
        reader.read(representation);
        var copy = new LinkedHashMap<String, Object>(representation);
        copy.put(idField, id);
        response.json(200, copy);
        return true;
    }

    @FunctionalInterface
    private interface FixtureReader {

        /**
         * @param representation the fixture's representation
         * @throws IOException if the fixture is not the contract's shape
         */
        void read(Map<String, Object> representation) throws IOException;
    }

    private boolean handleReportRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var path = request.path();
        var method = request.method();

        if ("GET".equals(method) && ("/api/v1/reports".equals(path) || PATH_REPORTS_PREFIX.equals(path))) {
            handleListReports(request, response);
            return true;
        }
        if (METHOD_POST.equals(method) && handleReportsAct(request, response, isWeb)) {
            return true;
        }
        if (path.startsWith(PATH_REPORTS_PREFIX)) {
            var sub = path.substring(PATH_REPORTS_PREFIX.length());
            if (sub.endsWith("/read") && METHOD_POST.equals(method)) {
                var reportId = sub.substring(0, sub.length() - "/read".length());
                handleMarkSingleReportRead(response, reportId, isWeb);
                return true;
            }
            if ("GET".equals(method) && !sub.contains("/")) {
                handleGetReport(response, sub);
                return true;
            }
        }
        if ("GET".equals(method) && path.startsWith(PATH_PLANS_PREFIX) && path.endsWith("/completion")) {
            return handleCompletionRoute(path, response);
        }
        return false;
    }

    /**
     * Serves the two acts on several reports: marking them read, and taking that back.
     *
     * @return whether the path is one of them
     */
    private boolean handleReportsAct(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        switch (request.path()) {
            case "/api/v1/reports/read" -> handleMarkReportsRead(request, response, isWeb);
            case "/api/v1/reports/unread" -> handleTakeReadingBack(request, response);
            default -> {
                return false;
            }
        }
        return true;
    }

    /**
     * Serves the completion report of a plan, unless the mock holds none and a route answers the path:
     * what a cleanup left of a plan is such a route, as every other answer about that plan is. A state
     * that declares its completion reports says which plans have one, so only a route of that state
     * answers for another plan there; a route of the scenario does not, and the plan has no report.
     */
    private boolean handleCompletionRoute(String path, MockHttpResponse response) throws IOException {
        var planId = path.substring(PATH_PLANS_PREFIX.length(), path.length() - "/completion".length());
        if (!completionReports.containsKey(planId) && completionRouteOfTheState(path)) {
            return false;
        }
        handleGetPlanCompletion(response, planId);
        return true;
    }

    /**
     * @param path the path of a plan's completion report
     * @return whether a route answers the path in the current state: one the state declares itself, or
     *         one of the scenario where the state does not declare its completion reports
     */
    private boolean completionRouteOfTheState(String path) {
        var runtime = currentRuntimeFixture();
        if (runtime == null || !runtime.containsKey(FIXTURE_COMPLETION_REPORTS)) {
            return activeRoute("GET", path) != null;
        }
        return runtime.get(FIXTURE_ROUTES) instanceof Map<?, ?> own && own.get("GET " + path) instanceof Map<?, ?>;
    }

    private void handleListReports(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var query = Objects.requireNonNullElse(request.query(), "");
        boolean older = query.contains("older=true");
        String projectFilter = null;
        for (var part : query.split("&")) {
            if (part.startsWith(QUERY_PROJECT_PREFIX)) {
                projectFilter = part.substring(QUERY_PROJECT_PREFIX.length());
            }
        }
        if (".".equals(projectFilter)) {
            projectFilter = CONST_PM_MCP_CLIENTS;
        }

        List<ReportItem> allUnread = new ArrayList<>();
        synchronized (reportsLock) {
            for (var rep : mockReports) {
                if (!rep.isRead() && (projectFilter == null || projectFilter.isBlank() || projectFilter.equals(rep.from().projectId()))) {
                    allUnread.add(rep);
                }
            }
        }

        allUnread.sort((a, b) -> b.createdAt().compareTo(a.createdAt()));

        var pagedResult = paginateUnread(allUnread, older, 5);

        Instant oldestUnread = null;
        if (!allUnread.isEmpty()) {
            oldestUnread = allUnread.getLast().createdAt();
        }

        var page = new ReportsPage(pagedResult.paged(), allUnread.size(), oldestUnread, pagedResult.hasOlder(), pagedResult.olderCount());
        response.json(200, page.toMap());
    }

    private record PagedResult(List<ReportItem> paged, boolean hasOlder, int olderCount) {
    }

    private static PagedResult paginateUnread(List<ReportItem> allUnread, boolean older, int pageSize) {
        if (!older) {
            if (allUnread.size() > pageSize) {
                return new PagedResult(new ArrayList<>(allUnread.subList(0, pageSize)), true, allUnread.size() - pageSize);
            }
            return new PagedResult(new ArrayList<>(allUnread), false, 0);
        }
        if (allUnread.size() > pageSize) {
            return new PagedResult(new ArrayList<>(allUnread.subList(pageSize, allUnread.size())), false, 0);
        }
        return new PagedResult(List.of(), false, 0);
    }

    private void handleGetReport(MockHttpResponse response, String reportId) throws IOException {
        ReportItem target = null;
        synchronized (reportsLock) {
            for (var rep : mockReports) {
                if (rep.id().equals(reportId)) {
                    target = rep;
                    break;
                }
            }
        }
        if (target != null) {
            response.json(200, target.toMap());
        } else {
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, "Report not found: " + reportId));
        }
    }

    private static ReportItem markAsRead(ReportItem rep, boolean isWeb) {
        return new ReportItem(
                rep.id(), rep.from(), rep.kind(), rep.subject(), rep.subjectParams(),
                rep.body(), rep.createdAt(), rep.sentAt(), Instant.now(),
                isWeb ? "web" : "cli", isWeb ? "iPad" : KEY_TERMINAL, rep.detail()
        );
    }

    private static ReportItem withoutReading(ReportItem rep) {
        return new ReportItem(
                rep.id(), rep.from(), rep.kind(), rep.subject(), rep.subjectParams(),
                rep.body(), rep.createdAt(), rep.sentAt(), null, null, null, rep.detail()
        );
    }

    /** Announces the reports one marking read, all of them in one {@code report.read}. */
    private void broadcastReportsRead(List<String> reportIds) {
        broadcastEvent(ReportReadEvent.EVENT_NAME, new ReportReadEvent(reportIds).toMap());
    }

    private void handleMarkSingleReportRead(MockHttpResponse response, String reportId, boolean isWeb) throws IOException {
        ReportItem target;
        synchronized (reportsActLock) {
            target = readReport(reportId, isWeb);
            if (target != null && !target.isRead()) {
                broadcastReportsRead(List.of(target.id()));
            }
        }
        if (target == null) {
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, "Report not found: " + reportId));
            return;
        }
        if (target.isRead()) {
            response.json(200, new ReadReportsResponse(0, List.of(), "already_read").toMap());
            return;
        }
        response.json(200, new ReadReportsResponse(1, List.of(target.id()), "ok").toMap());
    }

    private void handleMarkReportsRead(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var ids = namedReports(request, response);
        if (ids.isEmpty()) {
            return;
        }
        List<String> marked;
        synchronized (reportsActLock) {
            marked = readReports(ids, isWeb);
            if (!marked.isEmpty()) {
                broadcastReportsRead(marked);
            }
        }
        response.json(200, new ReadReportsResponse(marked.size(), marked, "ok").toMap());
    }

    /**
     * Marks one report read.
     *
     * @return the report as it was before, or {@code null} where there is none of that id
     */
    private @Nullable ReportItem readReport(String reportId, boolean isWeb) {
        synchronized (reportsLock) {
            for (int i = 0; i < mockReports.size(); i++) {
                var rep = mockReports.get(i);
                if (rep.id().equals(reportId)) {
                    if (!rep.isRead()) {
                        mockReports.set(i, markAsRead(rep, isWeb));
                    }
                    return rep;
                }
            }
        }
        return null;
    }

    /** Marks the named reports read and answers the ids of those that were unread. */
    private List<String> readReports(List<String> ids, boolean isWeb) {
        var marked = new ArrayList<String>();
        synchronized (reportsLock) {
            for (int i = 0; i < mockReports.size(); i++) {
                var rep = mockReports.get(i);
                if (!rep.isRead() && ids.contains(rep.id())) {
                    mockReports.set(i, markAsRead(rep, isWeb));
                    marked.add(rep.id());
                }
            }
        }
        return List.copyOf(marked);
    }

    /** Makes exactly the named reports unread again; one that is gone is left out of the answer. */
    private void handleTakeReadingBack(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var ids = namedReports(request, response);
        if (ids.isEmpty()) {
            return;
        }
        var unread = new ArrayList<String>();
        var changed = new ArrayList<String>();
        synchronized (reportsActLock) {
            takeReadingBack(ids, unread, changed);
            if (!changed.isEmpty()) {
                broadcastEvent(ReportUnreadEvent.EVENT_NAME, new ReportUnreadEvent(changed).toMap());
            }
        }
        response.json(200, new UnreadReportsResponse(unread).toMap());
    }

    /**
     * @param ids     the reports to make unread
     * @param unread  takes each of them that is there
     * @param changed takes each of them that was read
     */
    private void takeReadingBack(List<String> ids, List<String> unread, List<String> changed) {
        synchronized (reportsLock) {
            for (int i = 0; i < mockReports.size(); i++) {
                var rep = mockReports.get(i);
                if (!ids.contains(rep.id())) {
                    continue;
                }
                unread.add(rep.id());
                if (rep.isRead()) {
                    mockReports.set(i, withoutReading(rep));
                    changed.add(rep.id());
                }
            }
        }
    }

    /**
     * Reads the reports a request names. The contract carries the ids alone: a body without them, the
     * removed {@code all} form and a malformed one among them, changes nothing and is refused here, so
     * a caller cannot believe that it did.
     *
     * @return the named ids, empty when the request was refused
     */
    private static List<String> namedReports(MockHttpRequest request, MockHttpResponse response) throws IOException {
        List<String> ids = List.of();
        if (request.body().length > 0) {
            try {
                var body = JsonTree.asObject(JsonTree.parse(request.bodyText()));
                // The record leaves out a member that is no id; the runtime does not act on the rest.
                if (body != null && body.get("report_ids") instanceof List<?> named
                        && named.stream().allMatch(String.class::isInstance)) {
                    ids = ReadReportsRequest.fromMap(body).reportIds();
                }
            } catch (IOException _) {
                // A malformed body carries no ids either; it is refused below with them.
                ids = List.of();
            }
        }
        if (ids.isEmpty()) {
            response.json(400, Map.of(
                    KEY_ERROR, ERR_INVALID_ARGUMENTS,
                    KEY_MESSAGE, "POST " + request.path() + " needs a non-empty report_ids list"));
        }
        return ids;
    }

    private void handleGetPlanCompletion(MockHttpResponse response, String planId) throws IOException {
        if (CONST_RELAY_TOKEN_STORE.equals(planId) || "running-plan".equals(planId)) {
            // A running plan does not offer its completion report yet: the catalogue's act_not_available.
            response.json(409, Map.of(
                    KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                    KEY_MESSAGE, planId + " is running; its completion report follows when it ends",
                    "plan", planId,
                    KEY_STATE, ACTIVITY_RUNNING
            ));
            return;
        }
        var report = completionReports.get(planId);
        if (report != null) {
            response.json(200, report.toMap());
            return;
        }
        response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, "Completion report not found for plan: " + planId));
    }

    /**
     * Serves {@code GET /api/v1/status}: the route's representation with the live listener and
     * device data, and the onboarding fixture of the current state where the scenario has one.
     *
     * @param route    the status route
     * @param map      the route representation
     * @param response the response
     * @throws IOException on write failure
     */
    private void handleStatusRoute(RouteDefinition route, Map<?, ?> map, MockHttpResponse response)
            throws IOException {
        response.json(route.status(), servedStatus(map));
    }

    /**
     * @param map the status route's representation, as the request found it
     * @return the status the mock serves for it: the route completed with the live members, and in
     *         the onboarding scenario with what the current state implies
     */
    private Map<String, Object> servedStatus(Map<?, ?> map) {
        var copy = statusOfTheScenario(map);
        copy.put(KEY_LIFECYCLE_STATE, lifecycleState.name().toLowerCase());
        copy.put("listeners", listenerMaps());
        copy.put(KEY_NEEDS_OPERATOR, waitingCounts());
        synchronized (devicesLock) {
            copy.put("paired_devices_count", pairedDevices.size());
        }
        if (drainingBy != null) {
            copy.put(KEY_DRAINING_BY, drainingBy);
            copy.put(KEY_CAN_WITHDRAW, canWithdrawStop);
        }
        var step = upgradeStep;
        if (lifecycleState == RuntimeLifecycleState.UPGRADING && step != null) {
            // The status names the step of an upgrade (system.adoc, "upgrading with its step"); the
            // withdrawal is offered until the links are switched.
            copy.put("upgrade_step", step);
            copy.put("upgrade_withdrawable", true);
        }
        if (lifecycleState == RuntimeLifecycleState.DRAINING) {
            // The live form names what it still runs and what follows the drain: the count is the
            // list's own length, so the clients never derive a figure the runtime did not send.
            var items = drainRemainingItems.get();
            copy.put("drain_remaining_items", items);
            copy.put("drain_remaining_count", items.size());
            copy.put(KEY_THEN, drainThen);
        }
        return copy;
    }

    /**
     * Counts what waits for the operator, by the kind the clients badge it as
     * (04-console.adoc#prompt). A scenario that declares the one list of what waits is counted from
     * that list — one source, so a badge and a row can never disagree. A scenario that declares no
     * list is counted from the stores it serves (the open decisions, the holds, and the machine's
     * own summary), which is what it can answer from.
     *
     * @return the waiting count per kind, in the order the kinds appear
     */
    private Map<String, Object> waitingCounts() {
        var listed = kindsOfTheServedList();
        if (listed != null) {
            return listed;
        }
        var kinds = new LinkedHashMap<String, Integer>();
        synchronized (decisionsLock) {
            for (var decision : openDecisions.values()) {
                kinds.merge(decision.isWaiver() ? NeedsOperatorKind.WAIVER.value() : NeedsOperatorKind.DECISION.value(),
                        1, Integer::sum);
            }
        }
        synchronized (controlLock) {
            for (var hold : controlHolds.values()) {
                var kind = hold.kind() != null && !hold.kind().isBlank() ? hold.kind() : "held";
                kinds.merge(kind, 1, Integer::sum);
            }
        }
        mergeMachineNeeds(kinds);
        return new LinkedHashMap<>(kinds);
    }

    /**
     * @return the kinds of the list the scenario serves, or {@code null} when it declares none
     */
    private @Nullable Map<String, Object> kindsOfTheServedList() {
        var route = activeRoute("GET", MachineApiPaths.NEEDS_OPERATOR);
        if (route == null) {
            return null;
        }
        if (route.status() < 200 || route.status() >= 300) {
            return new LinkedHashMap<>();
        }
        var kinds = new LinkedHashMap<String, Integer>();
        var rep = JsonTree.asObject(route.representation());
        for (var raw : rowsOf(rep, KEY_ITEMS)) {
            var item = JsonTree.asObject(raw);
            if (item != null && item.get(KEY_KIND) instanceof String kind) {
                kinds.merge(NeedsOperatorKind.fromWireOrOther(kind).value(), 1, Integer::sum);
            }
        }
        return new LinkedHashMap<>(kinds);
    }

    /**
     * Adds the machine's own items to a store-derived count: a scenario that declares no list still
     * says what the machine itself waits for. Each item counts under the contract's kind, so a
     * fixture that spells a kind the specification's way ({@code waiver_request}) still adds to the
     * one count of that kind ({@code waiver}) and the mock serves one list of kinds.
     *
     * @param kinds the counts to extend
     */
    private void mergeMachineNeeds(Map<String, Integer> kinds) {
        var machineRoute = activeRoute("GET", MachineApiPaths.MACHINE);
        if (machineRoute == null || !(machineRoute.representation() instanceof Map<?, ?> mMap)) {
            return;
        }
        if (!(mMap.get(KEY_NEEDS_OPERATOR) instanceof Map<?, ?> mNeeds)) {
            return;
        }
        if (!(mNeeds.get(KEY_ITEMS) instanceof List<?> items)) {
            return;
        }
        for (var item : items) {
            if (item instanceof Map<?, ?> itemMap && itemMap.get(KEY_KIND) instanceof String k) {
                kinds.merge(NeedsOperatorKind.fromWireOrOther(k).value(), 1, Integer::sum);
            }
        }
    }

    /**
     * Serves one scenario route, applying the one stable order of running work to the overview
     * families: what needs the operator first, then the newest started; projects by the start of
     * their oldest active work, the oldest first. The mock derives the order on every read from the
     * records it serves rather than trusting the fixture's spelling of it, so an activity event
     * moves no row while a row moves as soon as its item starts or ends, or starts or stops needing
     * the operator.
     */
    private void handleRouteWithDynamicStatus(RouteDefinition route, String path, MockHttpResponse response) throws IOException {
        var rep = route.representation();
        if (!(rep instanceof Map<?, ?> map)) {
            response.json(route.status(), rep);
            return;
        }
        if (PATH_STATUS.equals(path)) {
            handleStatusRoute(route, map, response);
            return;
        }
        if ((PATH_PROJECTS.equals(path) || "/api/v1/overview".equals(path))
                && map.get(CONST_PROJECTS) instanceof List<?> list) {
            var copy = orderedMap(map);
            copy.put(CONST_PROJECTS, orderedProjects(withStartedEpicsCounted(list.stream().map(this::underItsName).toList())));
            response.json(route.status(), copy);
            return;
        }
        // A project's detail: its plans and its epics. The ended work of a project (.../ended) never
        // reaches here as a read (handleProjectOverviewRoutes serves it) and lists items, not plans.
        if (path.startsWith(PREFIX_PROJECTS) && !path.endsWith(SEGMENT_ENDED)
                && (map.get(KEY_PLANS) instanceof List<?> || map.get(KEY_EPICS) instanceof List<?>)) {
            answerProjectDetail(route, path, map, response);
            return;
        }
        response.json(route.status(), rep);
    }

    /** A project the scenario lists, under the name it was given since. */
    private Object underItsName(Object row) {
        var renamed = row instanceof Map<?, ?> project && project.get(KEY_PROJECT_ID) instanceof String id
                ? projectNames.get(id) : null;
        if (renamed == null) {
            return row;
        }
        var copy = orderedMap((Map<?, ?>) row);
        copy.put(KEY_DISPLAY_NAME, renamed);
        return copy;
    }

    private void answerProjectDetail(RouteDefinition route, String path, Map<?, ?> map, MockHttpResponse response)
            throws IOException {
        var copy = orderedMap(map);
        var renamed = projectNames.get(path.substring(PREFIX_PROJECTS.length()));
        if (renamed != null) {
            copy.put(KEY_DISPLAY_NAME, renamed);
        }
        copy.put(KEY_PLANS, withQueuedRevisions(orderedActiveWork(rowsOf(copy, KEY_PLANS))));
        var epics = new ArrayList<Object>();
        for (var epicRow : rowsOf(copy, KEY_EPICS)) {
            epics.add(epicWithPlans(epicRow));
        }
        epics.addAll(startedEpicRows(path.substring(PREFIX_PROJECTS.length()), epics));
        copy.put(KEY_EPICS, orderedActiveWork(epics));
        response.json(route.status(), copy);
    }

    private Object epicWithPlans(Object epicRow) {
        if (!(epicRow instanceof Map<?, ?> epicMap) || !(epicMap.get(KEY_PLANS) instanceof List<?> epicPlans)) {
            return epicRow;
        }
        var epicCopy = orderedMap(epicMap);
        var orderedPlans = withQueuedRevisions(orderedActiveWork(epicPlans));
        epicCopy.put(KEY_PLANS, orderedPlans);
        if (!epicCopy.containsKey("running_plans_count")) {
            epicCopy.put("running_plans_count", runningPlanCount(orderedPlans));
        }
        return epicCopy;
    }

    /**
     * The epics started in the run that belong to a project and have not ended, as rows of the
     * project's detail: the scenario's fixture cannot name them, so the mock adds them, each with
     * its title. The mark of a row is the one the read's overlay finds for its id.
     *
     * @param projectId the project
     * @param listed    the rows the detail holds already
     * @return one row per started epic the detail does not hold yet, in the order of their ids
     */
    private List<Map<String, Object>> startedEpicRows(String projectId, List<?> listed) {
        var held = new HashSet<String>();
        for (var row : listed) {
            if (row instanceof Map<?, ?> map && map.get(KEY_EPIC_ID) instanceof String id) {
                held.add(id);
            }
        }
        var rows = new ArrayList<Map<String, Object>>();
        for (var id : startedEpicsOf(projectId)) {
            var started = startedEpics.get(id);
            if (started != null && !held.contains(id)) {
                rows.add(new ActiveEpicSummary(id, started.title(), started.startedAt(), 0, 0, 0, 0, null, null,
                        List.of(), null)
                        .toMap());
            }
        }
        return rows;
    }

    /**
     * @param projectId the project
     * @return the ids of the epics started in the run that belong to the project and have not ended,
     *         sorted; an epic the scenario seeds is the scenario's own to list and to count
     */
    private List<String> startedEpicsOf(String projectId) {
        var ids = new ArrayList<String>();
        synchronized (controlLock) {
            startedEpics.forEach((id, epic) -> {
                if (projectId.equals(epic.projectId()) && !controlEpics.containsKey(id) && !epicEnded(id)) {
                    ids.add(id);
                }
            });
        }
        Collections.sort(ids);
        return ids;
    }

    /**
     * @param projectId a project
     * @return the epics the scenario lists for the project, in the detail it serves and in the
     *         fixture of its projects; empty where it lists none
     */
    private List<?> listedEpics(String projectId) {
        var detail = Optional.ofNullable(activeRoute("GET", PREFIX_PROJECTS + projectId))
                .map(RouteDefinition::representation)
                .map(JsonTree::asObject)
                .orElse(null);
        var listed = new ArrayList<Object>(rowsOf(detail, KEY_EPICS));
        listed.addAll(projectWork.getOrDefault(projectId, ProjectWork.NONE).epics());
        return listed;
    }

    /**
     * @param projects the projects of the overview as the scenario serves them
     * @return the projects, each counting the epics started in it during the run among its active
     *         ones
     */
    private List<Object> withStartedEpicsCounted(List<?> projects) {
        var counted = new ArrayList<Object>();
        var counts = startedEpicCounts();
        for (var row : projects) {
            int started = row instanceof Map<?, ?> map && map.get(KEY_PROJECT_ID) instanceof String id
                    ? counts.getOrDefault(id, 0) : 0;
            if (started == 0) {
                counted.add(row);
                continue;
            }
            var copy = orderedMap((Map<?, ?>) row);
            var before = JsonTree.number(copy, EnrolledProject.FIELD_ACTIVE_EPICS_COUNT);
            copy.put(EnrolledProject.FIELD_ACTIVE_EPICS_COUNT, (before == null ? 0 : before.intValue()) + started);
            counted.add(copy);
        }
        return counted;
    }

    /**
     * @return the number of epics started in the run that a project's detail adds as rows, by the id
     *         of the project: what is counted is what is listed, so an epic the detail of the scenario
     *         holds already is not counted again
     */
    private Map<String, Integer> startedEpicCounts() {
        var counts = new HashMap<String, Integer>();
        var projects = new HashSet<String>();
        startedEpics.values().forEach(epic -> {
            if (epic.projectId() != null) {
                projects.add(epic.projectId());
            }
        });
        for (var projectId : projects) {
            int added = startedEpicRows(projectId, listedEpics(projectId)).size();
            if (added > 0) {
                counts.put(projectId, added);
            }
        }
        return counts;
    }

    /**
     * @param project an enrolled project
     * @param counts  the started epics by project, of {@link #startedEpicCounts()}
     * @return the project, counting the epics started in it during the run among its active ones
     */
    private static EnrolledProject withStartedEpicsCounted(EnrolledProject project, Map<String, Integer> counts) {
        // A released project reports no active work: its record and its release say so.
        int started = project.isReleased() ? 0 : counts.getOrDefault(project.projectId(), 0);
        if (started == 0) {
            return project;
        }
        return new EnrolledProject(project.projectId(), project.displayName(), project.remoteUrl(),
                project.readiness(), project.setupNeedsSummary(), project.needsOperatorCount(),
                project.activePlansCount(), project.activeEpicsCount() + started, project.lastActive(),
                project.isFavourite(), project.isReleased(), project.mark());
    }

    /**
     * @param projects the projects of the overview as the scenario serves them
     * @return the projects in the one stable order: what needs the operator first, then the project
     *         whose oldest active work started first
     */
    private List<Object> orderedProjects(List<?> projects) {
        var ordered = new ArrayList<Object>(projects);
        ordered.sort((a, b) -> {
            var needsA = needsTheOperator(a);
            var needsB = needsTheOperator(b);
            if (needsA != needsB) {
                return needsA ? -1 : 1;
            }
            return oldestActiveWorkStart(a).compareTo(oldestActiveWorkStart(b));
        });
        return ordered;
    }

    /**
     * @param rows the plans or epics of one project or epic as the scenario serves them
     * @return the rows in the one stable order: an ended row last, then what needs the operator
     *         first, then the newest started
     */
    private List<Object> orderedActiveWork(List<?> rows) {
        var ordered = new ArrayList<Object>(rows);
        ordered.sort((a, b) -> {
            var endedA = ended(a);
            var endedB = ended(b);
            if (endedA != endedB) {
                return endedA ? 1 : -1;
            }
            var needsA = needsTheOperator(a);
            var needsB = needsTheOperator(b);
            if (needsA != needsB) {
                return needsA ? -1 : 1;
            }
            var startA = createdAt(a);
            var startB = createdAt(b);
            var undatedA = Instant.MAX.equals(startA);
            var undatedB = Instant.MAX.equals(startB);
            if (undatedA != undatedB) {
                return undatedA ? 1 : -1;
            }
            return startB.compareTo(startA);
        });
        return ordered;
    }

    /**
     * @param epics the epics of one project as its fixture lists them
     * @return the epics in the one stable order, the plans below each of them in the same order
     */
    private List<Object> orderedEpicRows(List<Map<String, Object>> epics) {
        var rows = new ArrayList<Object>();
        for (var epic : epics) {
            if (epic.get(KEY_PLANS) instanceof List<?> plans) {
                var copy = new LinkedHashMap<String, Object>(epic);
                copy.put(KEY_PLANS, orderedActiveWork(plans));
                rows.add(copy);
            } else {
                rows.add(epic);
            }
        }
        return orderedActiveWork(rows);
    }

    private static boolean needsTheOperator(@Nullable Object row) {
        var map = JsonTree.asObject(row);
        if (map == null) {
            return false;
        }
        var count = JsonTree.integer(map, "needs_operator_count");
        return (count != null && count > 0)
                || JsonTree.string(map, "needs_operator_kind") != null
                || Boolean.TRUE.equals(map.get("setup_needs_operator"));
    }

    private static boolean ended(@Nullable Object row) {
        var map = JsonTree.asObject(row);
        return map != null && STATE_ENDED.equals(JsonTree.string(map, KEY_PHASE_STATE));
    }

    /**
     * @param row a plan, an epic, or a project row
     * @return the row's {@code created_at}, the start it fell back to, or the far future when the
     *         fixture measures neither, so an unmeasurable row never jumps ahead. The rows of
     *         {@code typical-run} carry {@code created_at} and keep their place when the plan starts;
     *         those of the other scenarios carry {@code running_since} only.
     */
    private static Instant createdAt(@Nullable Object row) {
        var map = JsonTree.asObject(row);
        if (map == null) {
            return Instant.MAX;
        }
        var created = JsonTree.string(map, "created_at");
        if (created == null) {
            created = JsonTree.string(map, "running_since");
        }
        if (created == null) {
            return Instant.MAX;
        }
        try {
            return Instant.parse(created);
        } catch (DateTimeParseException _) {
            return Instant.MAX;
        }
    }

    /**
     * @param projectRow a project row of the overview
     * @return the start of the project's oldest active work, read from the project's own record;
     *         the far future when the scenario serves no work for it
     */
    private Instant oldestActiveWorkStart(@Nullable Object projectRow) {
        var map = JsonTree.asObject(projectRow);
        if (map == null) {
            return Instant.MAX;
        }
        var projectId = JsonTree.string(map, KEY_PROJECT_ID);
        if (projectId == null) {
            return Instant.MAX;
        }
        var detail = Optional.ofNullable(activeRoute("GET", PREFIX_PROJECTS + projectId))
                .map(RouteDefinition::representation)
                .map(JsonTree::asObject)
                .orElse(null);
        if (detail == null) {
            return Instant.MAX;
        }
        var oldest = Instant.MAX;
        for (var row : rowsOf(detail, KEY_PLANS)) {
            if (ended(row)) {
                continue;
            }
            var start = createdAt(row);
            if (start.isBefore(oldest)) {
                oldest = start;
            }
        }
        for (var row : rowsOf(detail, KEY_EPICS)) {
            if (ended(row)) {
                continue;
            }
            var start = createdAt(row);
            if (start.isBefore(oldest)) {
                oldest = start;
            }
        }
        return oldest;
    }

    private static List<?> rowsOf(@Nullable Map<String, Object> map, String key) {
        return map != null && map.get(key) instanceof List<?> list ? list : List.of();
    }

    private static Map<String, Object> orderedMap(Map<?, ?> map) {
        var copy = new LinkedHashMap<String, Object>();
        for (var entry : map.entrySet()) {
            copy.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return copy;
    }

    /**
     * @param plans the plans of one epic, as its overview row lists them
     * @return how many of them are running
     */
    private static int runningPlanCount(List<?> plans) {
        var running = 0;
        for (var element : plans) {
            var plan = JsonTree.asObject(element);
            if (plan != null && ACTIVITY_RUNNING.equals(JsonTree.string(plan, KEY_PHASE_STATE))) {
                running++;
            }
        }
        return running;
    }

    private boolean handleProjectOverviewRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        if ("GET".equals(request.method()) && path.startsWith(PREFIX_PROJECTS)) {
            var route = activeRoute("GET", path);
            if (route != null) {
                if (path.endsWith(SEGMENT_ENDED)) {
                    var query = request.query();
                    handleEndedPageQuery(route, query != null ? query : "page=1", response);
                    return true;
                }
                return false;
            }
            if (path.endsWith(SEGMENT_ENDED)) {
                var sub = path.substring(PREFIX_PROJECTS.length());
                var prj = sub.substring(0, sub.length() - SEGMENT_ENDED.length());
                response.json(200, Map.of(
                        KEY_PROJECT_ID, prj,
                        "page", 1,
                        "total_pages", 1,
                        "has_newer", false,
                        "has_older", false,
                        KEY_ITEMS, List.of()
                ));
                return true;
            }
            var prj = path.substring(PREFIX_PROJECTS.length());
            if (!prj.contains("/")) {
                response.json(200, Map.of(
                        KEY_PROJECT_ID, prj,
                        KEY_DISPLAY_NAME, projectNames.getOrDefault(prj, prj),
                        KEY_PLANS, List.of(),
                        KEY_EPICS, startedEpicRows(prj, List.of()),
                        "alongside_landings", List.of()
                ));
                return true;
            }
        }
        return false;
    }

    /**
     * Serves the two machine resources of UC-PLN-7 and UC-PLN-8 from the active state's fixtures:
     * the one list of everything that waits, in the runtime's order (the items that block running
     * work first, then the oldest), and the search by name over running and ended work.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} when the path is one of the two
     * @throws IOException on write failure
     */
    private boolean handleNeedsAndFindRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!"GET".equals(request.method())) {
            return false;
        }
        var path = request.path();
        if (MachineApiPaths.NEEDS_OPERATOR.equals(path)) {
            serveNeedsOperatorPage(request, response);
            return true;
        }
        if (MachineApiPaths.FIND.equals(path)) {
            serveFind(request, response);
            return true;
        }
        return false;
    }

    /**
     * Serves the page of the one list of what waits: the fixture's items, parsed through the
     * contract's own record, in the runtime's order — the items that block running work first, then
     * the oldest.
     * <p>
     * Unchanged since the page was introduced (PR #284), which is the answer PLAN-95 D3 asked for:
     * the mock serves a scenario, and the scenario names its needs list in the route's
     * representation. Answering a decision or resolving a hold changes the scenario's stores, not
     * that list; a scenario that wants the list to shrink after an answer declares the smaller list
     * in the state it moves to. Deriving the list from the stores here would make the mock a second
     * implementation of the runtime's derivation and disagree with the fixtures the tests pin. The
     * item id is absent as well: the contract's {@link NeedsOperatorItem} has none, and that was the
     * operator's decision (2026-11-05). The title of a decision is a member of that record, so it
     * is served as the record writes it.
     */
    private void serveNeedsOperatorPage(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var route = activeRoute("GET", MachineApiPaths.NEEDS_OPERATOR);
        if (route == null) {
            response.json(200, new NeedsOperatorPage(1, 1, false, false, 0, List.of()).toMap());
            return;
        }
        if (route.status() < 200 || route.status() >= 300) {
            response.json(route.status(), route.representation());
            return;
        }
        var items = new ArrayList<NeedsOperatorItem>();
        var rep = JsonTree.asObject(route.representation());
        for (var raw : rowsOf(rep, KEY_ITEMS)) {
            var fixture = JsonTree.asObject(raw);
            if (fixture != null) {
                items.add(NeedsOperatorItem.fromMap(fixture));
            }
        }
        items.sort((a, b) -> {
            var aBlocks = !"nothing".equals(a.blocks());
            var bBlocks = !"nothing".equals(b.blocks());
            if (aBlocks != bBlocks) {
                return aBlocks ? -1 : 1;
            }
            return sinceOf(a).compareTo(sinceOf(b));
        });
        response.json(200, pageOf(items, request).toMap());
    }

    /**
     * The page the request asks for, out of the list the scenario declares: the runtime serves the
     * list a page at a time and names the pages around it, so a client can step through it
     * ({@code needs --page}, {@code Show more}).
     *
     * @param items   the whole list, in the runtime's order
     * @param request the request, whose {@code page} parameter is 1-based
     * @return the page
     */
    private static NeedsOperatorPage pageOf(List<NeedsOperatorItem> items, MockHttpRequest request) {
        var page = 1;
        try {
            var requested = queryParameter(request, "page");
            if (requested != null && !requested.isBlank()) {
                page = Math.max(1, Integer.parseInt(requested.trim()));
            }
        } catch (IllegalArgumentException _) {
            // A malformed page parameter asks for the first page, never for an error.
        }
        var total = items.size();
        var totalPages = Math.max(1, (total + NEEDS_PAGE_SIZE - 1) / NEEDS_PAGE_SIZE);
        var from = Math.min((page - 1) * NEEDS_PAGE_SIZE, total);
        var to = Math.min(from + NEEDS_PAGE_SIZE, total);
        return new NeedsOperatorPage(page, totalPages, page > 1, page < totalPages, total,
                List.copyOf(items.subList(from, to)));
    }

    private static Instant sinceOf(NeedsOperatorItem item) {
        var since = item.since();
        return since != null ? since : Instant.MAX;
    }

    /**
     * Answers {@code GET /api/v1/find?q=} over the running and the ended work the state serves.
     * Running work comes first, ended work after it, marked; within each by kind, in the order
     * project, epic, plan, decision, report. An empty text is refused.
     */
    private void serveFind(MockHttpRequest request, MockHttpResponse response) throws IOException {
        String query;
        try {
            query = queryParameter(request, MachineApiPaths.QUERY_PARAM);
        } catch (IllegalArgumentException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                    KEY_MESSAGE, "The search text has malformed percent-encoding"));
            return;
        }
        if (query == null || query.isBlank()) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "An empty search text is refused"));
            return;
        }
        var text = query.trim();
        var matches = new ArrayList<FindMatch>();
        collectRunningProjects(text, matches);
        collectRunningEpics(text, matches);
        collectRunningPlans(text, matches);
        collectOpenDecisions(text, matches);
        collectReports(text, matches);
        collectEndedWork(text, matches);
        matches.sort((a, b) -> {
            if (a.ended() != b.ended()) {
                return a.ended() ? 1 : -1;
            }
            return Integer.compare(a.kind().ordinal(), b.kind().ordinal());
        });
        response.json(200, new FindPage(1, 1, false, false, text, matches).toMap());
    }

    private void collectRunningProjects(String text, List<FindMatch> matches) {
        var seen = new HashSet<String>();
        synchronized (projectsLock) {
            for (var project : enrolledProjects) {
                seen.add(project.projectId());
                var title = project.displayName();
                if (!project.isReleased() && matchesText(text, project.projectId(), title, null)) {
                    matches.add(new FindMatch(FindKind.PROJECT, project.projectId(), title,
                            location(project.projectId(), title), null, null, false, null));
                }
            }
        }
        for (var row : rowsOfRoute("GET", PATH_PROJECTS, CONST_PROJECTS)) {
            var id = JsonTree.string(row, KEY_PROJECT_ID);
            var isReleased = Boolean.TRUE.equals(JsonTree.bool(row, "is_released"))
                    || WORD_RELEASED.equals(JsonTree.string(row, "readiness"));
            if (id != null && !seen.contains(id) && !isReleased) {
                var title = projectNames.getOrDefault(id, JsonTree.string(row, KEY_DISPLAY_NAME));
                if (matchesText(text, id, title, null)) {
                    matches.add(new FindMatch(FindKind.PROJECT, id, requireText(title, id), location(id, title),
                            null, null, false, null));
                }
            }
        }
    }

    private void collectRunningEpics(String text, List<FindMatch> matches) {
        var seen = new HashSet<String>();
        for (var entry : startedEpics.entrySet()) {
            var id = entry.getKey();
            var epic = entry.getValue();
            if (matchesText(text, id, epic.title(), null)) {
                seen.add(id);
                matches.add(new FindMatch(FindKind.EPIC, id, requireText(epic.title(), id),
                        location(epic.projectId(), null), location(id, epic.title()), null, false, null));
            }
        }
        for (var row : rowsOfRoute("GET", PATH_EPICS, KEY_EPICS)) {
            var id = JsonTree.string(row, KEY_ID);
            if (id != null && !seen.contains(id)) {
                var title = JsonTree.string(row, KEY_TITLE);
                if (matchesText(text, id, title, null)) {
                    seen.add(id);
                    matches.add(new FindMatch(FindKind.EPIC, id, requireText(title, id),
                            location(JsonTree.string(row, KEY_PROJECT), null), location(id, title), null, false, null));
                }
            }
        }
        // An epic the control fixture serves by its own resource is known to the runtime although the
        // collection does not list it: the palette opens it like any other, under its id.
        collectControlEpics(text, seen, matches);
    }

    /**
     * Adds the control-fixture epics the collection does not list, each under its id and its own state.
     *
     * @param text    the search text
     * @param seen    the ids the collection already answered
     * @param matches the matches collected so far
     */
    private void collectControlEpics(String text, Set<String> seen, List<FindMatch> matches) {
        synchronized (controlLock) {
            for (var entry : controlEpics.entrySet()) {
                var id = entry.getKey();
                if (seen.contains(id) || !matchesText(text, id, null, null)) {
                    continue;
                }
                seen.add(id);
                var state = controlEpicStates.getOrDefault(id, entry.getValue().state());
                var ended = STATE_ENDED.equals(state);
                matches.add(new FindMatch(FindKind.EPIC, id, id,
                        location(entry.getValue().projectId(), null), location(id, id), null, ended,
                        ended ? state : null));
            }
        }
    }

    private void collectRunningPlans(String text, List<FindMatch> matches) {
        var seen = new HashSet<String>();
        for (var entry : startedPlans.entrySet()) {
            var id = entry.getKey();
            var title = entry.getValue().title();
            if (!matchesText(text, id, title, null)) {
                continue;
            }
            seen.add(id);
            matches.add(new FindMatch(FindKind.PLAN, id, requireText(title, id),
                    location(entry.getValue().projectId(), null), null, location(id, title), false, null));
        }
        for (var entry : mergedRoutes().entrySet()) {
            if (!isProjectDetailRoute(entry.getKey())) {
                continue;
            }
            var detail = JsonTree.asObject(entry.getValue().representation());
            if (detail != null) {
                var project = projectLocation(JsonTree.string(detail, KEY_PROJECT_ID),
                        JsonTree.string(detail, KEY_DISPLAY_NAME));
                for (var raw : rowsOf(detail, KEY_PLANS)) {
                    var row = JsonTree.asObject(raw);
                    if (row != null) {
                        addPlanMatch(text, row, project, seen, matches);
                    }
                }
            }
        }
    }

    private static void addPlanMatch(String text, Map<String, Object> row, @Nullable WorkLocation project,
            Set<String> seen, List<FindMatch> matches) {
        var id = JsonTree.string(row, KEY_PLAN_ID);
        if (id == null || seen.contains(id)
                || !matchesText(text, id, JsonTree.string(row, KEY_TITLE), JsonTree.integer(row, KEY_PULL_REQUEST))) {
            return;
        }
        var title = JsonTree.string(row, KEY_TITLE);
        var epic = location(JsonTree.string(row, KEY_EPIC_ID), JsonTree.string(row, KEY_EPIC_TITLE));
        matches.add(new FindMatch(FindKind.PLAN, id, requireText(title, id), project, epic, location(id, title),
                false, null));
    }

    private void collectOpenDecisions(String text, List<FindMatch> matches) {
        synchronized (decisionsLock) {
            for (var decision : openDecisions.values()) {
                if (!matchesText(text, decision.id(), decision.title(), null)) {
                    continue;
                }
                var asked = scopeIdOf(decision);
                var scope = decision.scope();
                matches.add(new FindMatch(FindKind.DECISION, decision.id(), decision.title(),
                        scope == DecisionScope.MACHINE ? null : location(extractProject(decision), null),
                        scope == DecisionScope.EPIC ? location(asked, null) : null,
                        scope == DecisionScope.PLAN ? location(asked, null) : null, false, null));
            }
        }
    }

    private void collectReports(String text, List<FindMatch> matches) {
        synchronized (reportsLock) {
            for (var report : mockReports) {
                if (!matchesText(text, report.id(), report.subject(), null)) {
                    continue;
                }
                var from = report.from();
                matches.add(new FindMatch(FindKind.REPORT, report.id(), report.subject(),
                        location(from.projectId(), from.projectTitle()),
                        location(from.epicId(), from.epicTitle()),
                        location(from.planId(), from.planTitle()), false, null));
            }
        }
    }

    private void collectEndedWork(String text, List<FindMatch> matches) {
        for (var entry : mergedRoutes().entrySet()) {
            if (!isEndedRoute(entry.getKey())) {
                continue;
            }
            var rep = JsonTree.asObject(entry.getValue().representation());
            if (rep != null) {
                var project = projectLocation(endedProjectOf(entry.getKey()), JsonTree.string(rep, KEY_DISPLAY_NAME));
                for (var raw : endedRowsOf(rep)) {
                    var row = JsonTree.asObject(raw);
                    if (row != null) {
                        addEndedMatch(text, row, project, matches);
                    }
                }
            }
        }
    }

    private static void addEndedMatch(String text, Map<String, Object> row, @Nullable WorkLocation project,
            List<FindMatch> matches) {
        var id = JsonTree.string(row, KEY_ID);
        var title = JsonTree.string(row, KEY_TITLE);
        if (id == null || !matchesText(text, id, title, JsonTree.integer(row, KEY_PULL_REQUEST))) {
            return;
        }
        var declaredKind = FindKind.fromValue(JsonTree.string(row, KEY_KIND));
        var kind = declaredKind != null ? declaredKind : FindKind.PLAN;
        matches.add(new FindMatch(kind, id, requireText(title, id), project, null, null, true,
                JsonTree.string(row, CONST_OUTCOME)));
    }

    private static final String KEY_PAGES = "pages";

    /**
     * @param page the ended-work representation of one project
     * @return the rows of every page it declares: page 1 from {@code pages["1"]} where it exists,
     *         the {@code items} member otherwise, then the later pages in their order
     */
    private static List<?> endedRowsOf(Map<String, Object> page) {
        if (!(page.get(KEY_PAGES) instanceof Map<?, ?> pages)) {
            return rowsOf(page, KEY_ITEMS);
        }
        var rows = new ArrayList<Object>();
        if (pages.get("1") instanceof List<?> first) {
            rows.addAll(first);
        } else {
            rows.addAll(rowsOf(page, KEY_ITEMS));
        }
        for (var entry : pages.entrySet()) {
            if (!"1".equals(String.valueOf(entry.getKey())) && entry.getValue() instanceof List<?> later) {
                rows.addAll(later);
            }
        }
        return rows;
    }

    private static String requireText(@Nullable String title, String id) {
        return title != null ? title : id;
    }

    private static boolean isProjectDetailRoute(String routeKey) {
        return ScenarioLoader.isProjectDetailRoute(routeKey);
    }

    private static boolean isEndedRoute(String routeKey) {
        return routeKey.startsWith(PROJECT_ROUTE_PREFIX) && routeKey.endsWith(SEGMENT_ENDED);
    }

    private static String endedProjectOf(String routeKey) {
        return routeKey.substring(PROJECT_ROUTE_PREFIX.length(), routeKey.length() - SEGMENT_ENDED.length());
    }

    /** The place of a project, under the name it was given in the run. */
    private @Nullable WorkLocation projectLocation(@Nullable String id, @Nullable String title) {
        return id == null ? null : location(id, projectNames.getOrDefault(id, title));
    }

    private static @Nullable WorkLocation location(@Nullable String id, @Nullable String title) {
        return id == null || id.isBlank() ? null : new WorkLocation(id, title, null);
    }

    private static boolean matchesText(String text, String id, @Nullable String title, @Nullable Integer prNumber) {
        var lower = text.toLowerCase(Locale.ROOT);
        if (id.toLowerCase(Locale.ROOT).contains(lower)) {
            return true;
        }
        if (title != null && title.toLowerCase(Locale.ROOT).contains(lower)) {
            return true;
        }
        return prNumber != null && String.valueOf(prNumber).equals(text);
    }

    /**
     * @return the routes the current state serves: the state's own declarations over the scenario's,
     *         by key
     */
    private Map<String, RouteDefinition> mergedRoutes() {
        var merged = new LinkedHashMap<String, RouteDefinition>(currentScenario.get().routes());
        var runtime = currentRuntimeFixture();
        if (runtime != null && runtime.get(FIXTURE_ROUTES) instanceof Map<?, ?> overrides) {
            for (var entry : overrides.entrySet()) {
                if (entry.getValue() instanceof Map<?, ?> representation) {
                    merged.put(String.valueOf(entry.getKey()), RouteDefinition.of(representation));
                }
            }
        }
        return merged;
    }

    /**
     * @return the project details the current state serves
     */
    private List<RouteDefinition> projectDetails() {
        return mergedRoutes().entrySet().stream().filter(entry -> isProjectDetailRoute(entry.getKey()))
                .map(Map.Entry::getValue).toList();
    }

    private List<Map<String, Object>> rowsOfRoute(String method, String path, String key) {
        var route = activeRoute(method, path);
        if (route == null) {
            return List.of();
        }
        var rep = JsonTree.asObject(route.representation());
        return rep == null ? List.of() : fixtureObjects(rep, key);
    }

    private void handleEndedPageQuery(RouteDefinition route, String query, MockHttpResponse response) throws IOException {
        if (route.status() < 200 || route.status() >= 300) {
            response.json(route.status(), route.representation());
            return;
        }
        int page = requestedPage(query);
        var rep = route.representation();
        if (rep instanceof Map<?, ?> map) {
            response.json(route.status(), endedPageOf(map, page));
            return;
        }
        response.json(route.status(), rep);
    }

    /** The page a query asks for: the last {@code page=} part wins, and one that is no number reads as 1. */
    private static int requestedPage(String query) {
        int page = 1;
        for (var part : query.split("&")) {
            if (part.startsWith("page=")) {
                try {
                    page = Integer.parseInt(part.substring(5));
                } catch (NumberFormatException _) {
                    page = 1;
                }
            }
        }
        return page;
    }

    /** The ended list's representation cut to one page: its items, its page flags, no page table. */
    private static Map<String, Object> endedPageOf(Map<?, ?> map, int page) {
        var copy = new LinkedHashMap<String, Object>();
        for (var entry : map.entrySet()) {
            copy.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        var totalNum = JsonTree.number(JsonTree.asObject(map), "total_pages");
        int total = totalNum != null ? totalNum.intValue() : 1;
        copy.put("page", page);
        copy.put("has_newer", page > 1);
        copy.put("has_older", page < total);
        if (map.get(KEY_PAGES) instanceof Map<?, ?> pagesMap) {
            var pageItems = pagesMap.get(String.valueOf(page));
            if (pageItems instanceof List<?> list) {
                copy.put(KEY_ITEMS, list);
            } else if (page == 1 && map.get(KEY_ITEMS) instanceof List<?> list) {
                copy.put(KEY_ITEMS, list);
            } else {
                copy.put(KEY_ITEMS, List.of());
            }
        }
        copy.remove(KEY_PAGES);
        return copy;
    }

    private void handleMessages(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!"GET".equalsIgnoreCase(request.method())) {
            // A transport answer of HTTP, outside the catalogue of /api/v1 refusals: the route is GET-only.
            response.json(405, Map.of(KEY_ERROR, "method_not_allowed", KEY_MESSAGE, "Only GET is supported for messages"));
            return;
        }

        var path = request.path();
        if ("/api/v1/messages".equals(path)) {
            response.json(200, MessageCatalogue.getAvailableLocalesAndAreas());
            return;
        }

        var sub = path.substring("/api/v1/messages/".length());
        var parts = sub.split("/");
        if (parts.length > 2) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "Unexpected path segments"));
            return;
        }
        var locale = parts[0];
        var area = parts.length > 1 ? parts[1] : "all";

        var messages = MessageCatalogue.getMessages(locale, area);
        response.json(200, messages);
    }

    /**
     * The relay-facing MCP endpoint ({@code POST /mcp}). The relay sends the JSON-RPC request body and
     * names the method in the {@code Mcp-Method} header; a plain client may omit the header and carry
     * the method in the body. {@code initialize} and {@code tools/call} answer with one JSON-RPC
     * object, {@code tools/list} with a chunked SSE progress notification followed by the
     * {@code message} frame, and a notification with {@code 202} and no body. A scenario may fix any
     * answer with a static {@code POST /mcp} route.
     *
     * @param request  the request
     * @param response the response
     * @throws IOException on write failure
     */
    private void handleMcp(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!METHOD_POST.equals(request.method())) {
            response.send(405, "application/json",
                    JsonTree.write(Map.of(KEY_ERROR, "method_not_allowed", KEY_MESSAGE, "POST /mcp only")));
            return;
        }

        var body = request.bodyText();
        Map<String, Object> message;
        try {
            message = JsonTree.asObject(JsonTree.parse(body));
        } catch (IOException _) {
            response.json(200, jsonRpcError(null, -32700, "parse_error"));
            return;
        }
        if (message == null) {
            response.json(200, jsonRpcError(null, -32600, "invalid_request"));
            return;
        }

        var method = request.header("Mcp-Method");
        if (method == null || method.isBlank()) {
            method = JsonTree.string(message, KEY_METHOD);
        }
        var id = message.get("id");
        var params = JsonTree.object(message, KEY_PARAMS);

        if (method == null || method.isBlank()) {
            response.json(200, jsonRpcError(id, -32600, "invalid_request"));
            return;
        }

        if (method.startsWith("notifications/")) {
            response.send(202, null, "");
            return;
        }

        var scenarioRoute = currentScenario.get().route(METHOD_POST, request.path());
        if (scenarioRoute != null && !"tools/list".equals(method)) {
            response.json(scenarioRoute.status(), scenarioRoute.representation());
            return;
        }

        switch (method) {
            case "initialize" -> response.json(200, jsonRpcResult(id, Map.of(
                    "protocolVersion", protocolVersionOf(params),
                    "capabilities", Map.of("tools", Map.of()),
                    "serverInfo", Map.of("name", "pm-mock-runtime", FIELD_VERSION, "0.1.0-SNAPSHOT"))));
            case "tools/list" -> {
                try (var events = response.events(200)) {
                    events.send(null, JsonTree.write(Map.of(
                            KEY_JSONRPC, "2.0",
                            KEY_METHOD, "notifications/progress",
                            KEY_PARAMS, Map.of("progress", 1, "total", 1))));
                    events.send(KEY_MESSAGE, JsonTree.write(jsonRpcResult(id, Map.of(
                            "tools", List.of(Map.of(
                                    "name", "pm_wait",
                                    "inputSchema", Map.of("type", "object", "properties", Map.of())))))));
                }
            }
            case "tools/call" -> response.json(200, jsonRpcResult(id, Map.of("content", List.of())));
            default -> response.json(200, jsonRpcResult(id, Map.of()));
        }
    }

    private static Map<String, Object> jsonRpcResult(@Nullable Object id, Object result) {
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_JSONRPC, "2.0");
        body.put("id", id);
        body.put("result", result);
        return body;
    }

    private static Map<String, Object> jsonRpcError(@Nullable Object id, int code, String message) {
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_JSONRPC, "2.0");
        body.put("id", id);
        body.put(KEY_ERROR, Map.of("code", code, KEY_MESSAGE, message));
        return body;
    }

    private static String protocolVersionOf(@Nullable Map<String, Object> params) {
        var version = params == null ? null : JsonTree.string(params, "protocolVersion");
        return version == null || version.isBlank() ? "2025-11-25" : version;
    }

    /**
     * Serves one scoped Server-Sent Events stream. The stream is registered in the response's
     * pre-head callback, so a broadcast that follows the request cannot be missed. A
     * {@code Last-Event-ID} that the scope's ring buffer still holds replays every later event in
     * order; a stale, evicted, or unknown id receives one {@code reset} envelope instead, as does a
     * client that reconnects after {@code /mock/reset} or a scenario switch.
     *
     * @param request  the request carrying the optional {@code Last-Event-ID}
     * @param response the response to write
     * @param scope    the subscription scope key
     * @throws IOException on write failure
     */
    private void handleEventStream(MockHttpRequest request, MockHttpResponse response, String scope) throws IOException {
        final @Nullable Long activityCursor;
        try {
            activityCursor = scope.startsWith(STREAM_ACTIVITY_PREFIX) ? activityCursorOf(request) : null;
        } catch (IllegalArgumentException refused) {
            response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(),
                    KEY_MESSAGE, String.valueOf(refused.getMessage())));
            return;
        }
        serveEventStream(request, response, scope, activityCursor);
    }

    /**
     * Opens the stream {@link #handleEventStream} serves, once the request's position is read.
     *
     * @param request        the request carrying the optional {@code Last-Event-ID}
     * @param response       the response to write
     * @param scope          the subscription scope key
     * @param activityCursor the last position of a task's activity the client holds, or {@code null} where the
     *                       request names none or the stream is no activity stream
     * @throws IOException on write failure
     */
    private void serveEventStream(MockHttpRequest request, MockHttpResponse response, String scope,
            @Nullable Long activityCursor) throws IOException {
        var lastEventId = parseLastEventId(request.header("Last-Event-ID"));
        MockEventStream stream;
        synchronized (eventLock) {
            if (streamDropped) {
                response.json(503, Map.of(KEY_ERROR, "stream_dropped"));
                return;
            }
            // Register before the head is written, so a broadcast that the client issues right after it
            // reads the head is queued for this stream instead of being missed. The snapshot is taken in
            // the same lock section as the registration: a broadcast either lands in the buffer and the
            // replay, or is queued live after it, never both.
            stream = response.events(200, created -> {
                created.scope(scope);
                replayPlans.put(created, replayPlanFor(scope, lastEventId));
                activeStreams.put(created, scope);
            });
            var plan = replayPlans.remove(stream);
            if (plan != null) {
                if (plan.reset()) {
                    var resetId = nextBufferedReset(scope);
                    tryWrite(new FramedEvent(stream, resetId, EventName.RESET.wire(),
                            envelopeJson(EventName.RESET.wire(), resetId, resetScopeOf(scope),
                                    new LinkedHashMap<>())));
                } else {
                    for (var item : plan.events()) {
                        tryWrite(new FramedEvent(stream, item.id(), item.event(), item.json()));
                    }
                }
            }
            readyStreams.add(stream);
            var queued = pendingFrames.remove(stream);
            if (queued != null) {
                queued.forEach(this::tryWrite);
            }
        }

        try {
            stream.sendComment("connected to mock runtime");
            if (scope.startsWith(STREAM_ACTIVITY_PREFIX)) {
                sendActivityEntries(stream, scope, activityCursor);
            }
        } catch (IOException _) {
            dropStream(stream);
            return;
        }

        // Keep the stream alive until client disconnects or closed
        while (!closed && !stream.isClosed()) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        dropStream(stream);
    }

    /**
     * Computes the replay a stream owes. Must be called under {@link #eventLock}, in the same section
     * that registers the stream.
     */
    private ReplayPlan replayPlanFor(String scope, @Nullable Long lastEventId) {
        if (lastEventId == null) {
            return new ReplayPlan(List.of(), false);
        }
        var buffer = eventBuffers.get(scope);
        var found = buffer != null && buffer.stream().anyMatch(item -> item.id() == lastEventId);
        if (!found) {
            return new ReplayPlan(List.of(), true);
        }
        var replay = new ArrayList<BufferedEvent>();
        for (var item : buffer) {
            if (item.id() > lastEventId) {
                replay.add(item);
            }
        }
        return new ReplayPlan(List.copyOf(replay), false);
    }

    private static @Nullable Long parseLastEventId(@Nullable String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(header.trim());
        } catch (NumberFormatException _) {
            return -1L;
        }
    }

    private long nextBufferedReset(String scope) {
        synchronized (eventLock) {
            var id = nextStreamId(scope);
            var buffer = eventBuffers.computeIfAbsent(scope, key -> new ArrayDeque<>());
            var envelope = envelopeJson(EventName.RESET.wire(), id, resetScopeOf(scope), new LinkedHashMap<>());
            buffer.addLast(new BufferedEvent(id, EventName.RESET.wire(), envelope));
            while (buffer.size() > EVENT_BUFFER_CAPACITY) {
                buffer.removeFirst();
            }
            return id;
        }
    }

    private static EventScope resetScopeOf(String scope) {
        if (scope.startsWith(STREAM_PLAN_PREFIX)) {
            return new EventScope(EventScopeKind.PLAN, scope.substring(STREAM_PLAN_PREFIX.length()), null);
        }
        if (scope.startsWith(STREAM_EPIC_PREFIX)) {
            return new EventScope(EventScopeKind.EPIC, scope.substring(STREAM_EPIC_PREFIX.length()), null);
        }
        if (scope.startsWith(STREAM_ENTRY_PREFIX)) {
            return new EventScope(EventScopeKind.ENTRY, scope.substring(STREAM_ENTRY_PREFIX.length()), null);
        }
        if (scope.startsWith(STREAM_ACTIVITY_PREFIX)) {
            var rest = scope.substring(STREAM_ACTIVITY_PREFIX.length());
            var separator = rest.indexOf(':');
            var planId = separator > 0 ? rest.substring(0, separator) : rest;
            return new EventScope(EventScopeKind.PLAN, planId, null);
        }
        if (scope.startsWith(STREAM_WORKSPACE_PREFIX)) {
            return new EventScope(EventScopeKind.WORKSPACE, null,
                    scope.substring(STREAM_WORKSPACE_PREFIX.length()));
        }
        if (STREAM_REPORTS.equals(scope)) {
            return new EventScope(EventScopeKind.MACHINE, null, null);
        }
        return new EventScope(EventScopeKind.RUNTIME, null, null);
    }

    /**
     * Sends what a task's activity stream opens with, each as the event {@code activity} whose payload
     * is one entry of the task's journal in the journal's own form and whose SSE id is the entry's
     * position: every entry of the journal after the {@code cursor} the request names, so that nothing
     * is lost between the read and the connect, and then the one live entry, one position above the
     * last entry the task's activity read answers (that of its own route, or that of the template
     * route a task without one is answered from). A request without a cursor is sent the live entry
     * alone; a cursor at or above the live entry's position is sent nothing.
     *
     * @param stream the stream that just opened
     * @param scope  the stream's scope, which names the plan and the task
     * @param cursor the last position the client holds, or {@code null} where the request names none
     */
    private void sendActivityEntries(MockEventStream stream, String scope, @Nullable Long cursor) {
        var rest = scope.substring(STREAM_ACTIVITY_PREFIX.length());
        var separator = rest.indexOf(':');
        var planId = separator > 0 ? rest.substring(0, separator) : rest;
        var taskId = separator > 0 ? rest.substring(separator + 1) : null;
        if (taskId != null && hasEmptyActivityRoute(planId, taskId)) {
            return;
        }
        var live = lastServedActivityPosition(planId, taskId) + 1;
        var entries = new ArrayList<Map<String, Object>>();
        if (cursor != null) {
            entries.addAll(servedActivityEntriesAfter(planId, taskId, cursor));
        }
        if (cursor == null || live > cursor) {
            var payload = new LinkedHashMap<String, Object>();
            payload.put("format_version", 1);
            payload.put("seq", live);
            payload.put("attempt", 1);
            payload.put(KEY_SOURCE, "harness");
            payload.put(KEY_KIND, FIELD_TEXT);
            payload.put(EventEnvelope.FIELD_AT, Instant.now().toString());
            payload.put(FIELD_TEXT, "Analyzing module dependencies...");
            entries.add(payload);
        }
        var event = EventName.ACTIVITY.wire();
        var planScope = new EventScope(EventScopeKind.PLAN, planId, null);
        var envelopes = new LinkedHashMap<Long, String>();
        synchronized (eventLock) {
            // An event the mock announces on this stream stands above the whole journal: the position is raised
            // once, before the first entry leaves, so that no announcement takes the id of an entry still to send.
            for (var entry : entries) {
                var seq = JsonTree.number(entry, "seq");
                if (seq != null) {
                    var id = seq.longValue();
                    streamSequences.merge(scope, id, Math::max);
                    envelopes.put(id, envelopeJson(event, id, planScope, entry));
                }
            }
        }
        try {
            for (var envelope : envelopes.entrySet()) {
                stream.sendJson(event, envelope.getKey(), envelope.getValue());
            }
        } catch (IOException _) {
            dropStream(stream);
        }
    }

    /**
     * @param planId the plan named by the activity scope
     * @param taskId the task named by the activity scope, or {@code null}
     * @param cursor the last position the client holds
     * @return the entries after that position the task's activity read answers: those of its own
     *         route, or those of the template route a task without one is answered from
     */
    private List<Map<String, Object>> servedActivityEntriesAfter(String planId, @Nullable String taskId,
            long cursor) {
        if (taskId == null) {
            return List.of();
        }
        var own = activeRoute("GET", activityPath(planId, taskId));
        var route = own != null ? own : activeRoute("GET", TEMPLATE_ACTIVITY_PATH);
        return route != null && route.representation() instanceof Map<?, ?> activity
                ? activityEntriesAfter(activity, cursor)
                : List.of();
    }

    /**
     * @param planId the plan named by the activity scope
     * @param taskId the task named by the activity scope, or {@code null}
     * @return the position of the last entry the task's activity read answers: that of its own
     *         route, or that of the template route a task without one is answered from; {@code 0}
     *         where neither is declared
     */
    private long lastServedActivityPosition(String planId, @Nullable String taskId) {
        if (taskId == null) {
            return 0;
        }
        var own = activeRoute("GET", activityPath(planId, taskId));
        var route = own != null ? own : activeRoute("GET", TEMPLATE_ACTIVITY_PATH);
        return route != null ? lastActivityPosition(route.representation()) : 0;
    }

    /**
     * @param representation the representation of an activity route
     * @return the highest position ({@code seq}) of its entries, which is not their count where the
     *         journal's bound trimmed the older ones; {@code 0} without an entry
     */
    static long lastActivityPosition(@Nullable Object representation) {
        if (!(representation instanceof Map<?, ?> activity && activity.get(KEY_ENTRIES) instanceof List<?> entries)) {
            return 0;
        }
        return entries.stream()
                .map(entry -> JsonTree.number(JsonTree.asObject(entry), "seq"))
                .filter(Objects::nonNull)
                .mapToLong(Number::longValue)
                .max()
                .orElse(0);
    }

    private static String activityPath(String planId, String taskId) {
        return PATH_PLANS_PREFIX + planId + SEGMENT_TASKS + taskId + SUFFIX_ACTIVITY;
    }

    /**
     * @param planId the plan named by the activity scope
     * @param taskId the task named by the activity scope
     * @return {@code true} when the scenario declares an explicit activity route with no entries
     */
    boolean hasEmptyActivityRoute(String planId, String taskId) {
        var route = activeRoute("GET", activityPath(planId, taskId));
        return route != null
                && route.representation() instanceof Map<?, ?> representation
                && representation.get(KEY_ENTRIES) instanceof List<?> entries
                && entries.isEmpty();
    }

    /**
     * Emits one {@code reset} to every open stream and clears every ring buffer. Called by
     * {@code /mock/reset} and by a scenario switch: the envelopes of the previous scenario must not
     * be replayed into the new one.
     */
    private void broadcastReset() {
        var framed = new ArrayList<FramedEvent>();
        synchronized (eventLock) {
            eventBuffers.clear();
            // Sequences stay monotonic across a reset: a client that reconnects with an old id must
            // not find that id in the new buffer and mistake the new scenario's events for a replay.
            var resetEvents = new HashMap<String, BufferedEvent>();
            for (var entry : activeStreams.entrySet()) {
                var scope = entry.getValue();
                var reset = resetEvents.computeIfAbsent(scope, key -> {
                    var id = nextStreamId(key);
                    var envelope = envelopeJson(EventName.RESET.wire(), id, resetScopeOf(key),
                            new LinkedHashMap<>());
                    var buffered = new BufferedEvent(id, EventName.RESET.wire(), envelope);
                    eventBuffers.computeIfAbsent(key, ignored -> new ArrayDeque<>()).addLast(buffered);
                    return buffered;
                });
                framed.add(new FramedEvent(entry.getKey(), reset.id(), reset.event(), reset.json()));
            }
        }
        framed.forEach(this::writeOrDrop);
    }

    /**
     * Derives the subscription scope of an SSE path.
     *
     * @param path the request path
     * @return the scope key, or {@code null} when the path is not an event stream
     */
    private static @Nullable String streamScopeOf(String path) {
        if ("/api/v1/events".equals(path) || "/api/v1/machine/events".equals(path)) {
            return STREAM_MACHINE;
        }
        if ("/api/v1/reports/events".equals(path)) {
            return STREAM_REPORTS;
        }
        var activity = ACTIVITY_EVENTS_PATH.matcher(path);
        if (activity.matches()) {
            return STREAM_ACTIVITY_PREFIX + activity.group(1) + ":" + activity.group(2);
        }
        var plan = PLAN_EVENTS_PATH.matcher(path);
        if (plan.matches()) {
            return STREAM_PLAN_PREFIX + plan.group(1);
        }
        var epic = EPIC_EVENTS_PATH.matcher(path);
        if (epic.matches()) {
            return STREAM_EPIC_PREFIX + epic.group(1);
        }
        var entry = ENTRY_EVENTS_PATH.matcher(path);
        if (entry.matches()) {
            return STREAM_ENTRY_PREFIX + entry.group(1);
        }
        var workspace = WORKSPACE_EVENTS_PATH.matcher(path);
        if (workspace.matches()) {
            return STREAM_WORKSPACE_PREFIX + workspace.group(1);
        }
        return path.endsWith(SEGMENT_EVENTS) ? STREAM_MACHINE : null;
    }

    private static final Pattern ACTIVITY_EVENTS_PATH =
            Pattern.compile("^/api/v1/plans/([^/]+)/tasks/([^/]+)/activity/events$");
    private static final Pattern PLAN_EVENTS_PATH =
            Pattern.compile("^/api/v1/plans/([^/]+)/events$");
    private static final Pattern EPIC_EVENTS_PATH =
            Pattern.compile("^/api/v1/epics/([^/]+)/events$");
    private static final Pattern ENTRY_EVENTS_PATH =
            Pattern.compile("^/api/v1/entries/([^/]+)/events$");
    private static final Pattern WORKSPACE_EVENTS_PATH =
            Pattern.compile("^/api/v1/projects/([^/]+)/workspace/events$");

    private void handleControlRequest(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        var method = request.method();
        if (METHOD_POST.equals(method) && handlePostControlRequest(path, request, response)) {
            return;
        }
        if ("GET".equals(method)) {
            if ("/mock/state".equals(path)) {
                handleControlState(response);
                return;
            }
            if ("/mock/acts".equals(path)) {
                handleControlActs(response);
                return;
            }
        }
        response.json(404, Map.of(KEY_ERROR, "unknown_control_endpoint"));
    }

    /**
     * Handles a POST control route, including the stream-only drop and restore hook that drops the
     * event streams while the HTTP API keeps answering.
     *
     * @return {@code true} when the path is a known POST control route
     */
    private boolean handlePostControlRequest(String path, MockHttpRequest request, MockHttpResponse response)
            throws IOException {
        if (path.startsWith("/mock/goto/")) {
            // `?hold=auto` shows the state itself: its automatic move does not start.
            handleControlGoto(path.substring("/mock/goto/".length()), "hold=auto".equals(request.query()),
                    response);
            return true;
        }
        return switch (path) {
            case "/mock/reset" -> {
                handleControlReset(response);
                yield true;
            }
            case "/mock/scenario" -> {
                handleControlScenario(request, response);
                yield true;
            }
            case "/mock/broadcast" -> {
                handleControlBroadcast(request, response);
                yield true;
            }
            case "/mock/stream/drop" -> {
                handleStreamDrop(response);
                yield true;
            }
            case "/mock/stream/restore" -> {
                handleStreamRestore(response);
                yield true;
            }
            // The development loop has no terminal client to ask for a replacement code. This route
            // returns the open code or issues a fresh one; it never makes a consumed code valid again.
            case "/mock/pairing" -> {
                handleCreatePairing(response);
                yield true;
            }
            default -> false;
        };
    }

    private void handleStreamDrop(MockHttpResponse response) throws IOException {
        synchronized (eventLock) {
            streamDropped = true;
            for (var stream : List.copyOf(activeStreams.keySet())) {
                try {
                    stream.close();
                } catch (IOException _) {
                    // The connection is already gone; dropping it below still clears its registration.
                }
            }
            activeStreams.clear();
            readyStreams.clear();
            pendingFrames.clear();
            replayPlans.clear();
        }
        response.json(200, Map.of(KEY_STATUS, "dropped"));
    }

    private void handleStreamRestore(MockHttpResponse response) throws IOException {
        synchronized (eventLock) {
            streamDropped = false;
        }
        response.json(200, Map.of(KEY_STATUS, "restored"));
    }

    private void handleControlState(MockHttpResponse response) throws IOException {
        StateDefinition state;
        String stateId;
        String scenarioName;
        String pairingCode;
        synchronized (this) {
            stateId = this.currentStateId.get();
            scenarioName = this.currentScenario.get().name();
            // The live code, never the scenario's static one: after a redemption the scenario
            // code is consumed, and a freshly issued code replaces it.
            var code = this.currentPairingCode;
            pairingCode = code != null ? code : "";
            state = currentScenario.get().state(stateId);
        }
        var offered = state != null ? new ArrayList<>(state.links().keySet()) : List.<String>of();
        response.json(200, Map.of(
                KEY_SCENARIO, scenarioName,
                KEY_STATE, stateId,
                "pairing_code", pairingCode,
                "offered_links", offered,
                "streams", activeStreams.size()
        ));
    }

    private void handleControlReset(MockHttpResponse response) throws IOException {
        reset();
        response.json(200, Map.of(
                KEY_STATUS, "reset",
                KEY_SCENARIO, currentScenario.get().name(),
                KEY_STATE, currentStateId.get()
        ));
    }

    private void handleControlScenario(MockHttpRequest request, MockHttpResponse response) throws IOException {
        String scenarioName = extractScenarioName(request);
        if (scenarioName == null || scenarioName.isBlank()) {
            response.json(400, Map.of(KEY_ERROR, "missing_scenario_name"));
            return;
        }
        try {
            switchScenario(scenarioName);
            response.json(200, Map.of(
                    KEY_STATUS, "switched",
                    KEY_SCENARIO, currentScenario.get().name(),
                    KEY_STATE, currentStateId.get()
            ));
        } catch (IllegalArgumentException e) {
            response.json(404, Map.of(KEY_ERROR, "scenario_not_found", KEY_MESSAGE, e.getMessage()));
        } catch (IllegalStateException e) {
            response.json(500, Map.of(KEY_ERROR, "scenario_fixture_invalid", KEY_MESSAGE, e.getMessage()));
        }
    }

    private @Nullable String extractScenarioName(MockHttpRequest request) {
        String scenarioName = null;
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                if (parsed != null) {
                    scenarioName = JsonTree.string(parsed, KEY_SCENARIO);
                }
            } catch (IOException _) {
                // Ignore parse errors when extracting scenario name from body
            }
        }
        var queryString = request.query();
        if (scenarioName == null && queryString != null) {
            for (var part : queryString.split("&")) {
                if (part.startsWith("name=") || part.startsWith("scenario=")) {
                    scenarioName = part.substring(part.indexOf('=') + 1);
                    break;
                }
            }
        }
        return scenarioName;
    }

    private void handleControlGoto(String targetState, boolean held, MockHttpResponse response)
            throws IOException {
        try {
            if (held) {
                goToStateHeld(targetState);
            } else {
                goToState(targetState);
            }
            response.json(200, Map.of(
                    KEY_STATUS, "transitioned",
                    KEY_SCENARIO, currentScenario.get().name(),
                    KEY_STATE, currentStateId.get()
            ));
        } catch (IllegalArgumentException e) {
            response.json(404, Map.of(KEY_ERROR, "state_not_found", KEY_MESSAGE, e.getMessage()));
        } catch (IllegalStateException e) {
            response.json(500, Map.of(KEY_ERROR, "state_fixture_invalid", KEY_MESSAGE, e.getMessage()));
        }
    }

    /**
     * What the body of {@code POST /mock/broadcast} says.
     *
     * @param event the event's name
     * @param data  the event as a client is sent it: the catalogue's members, and the envelope's own
     *              where the sender names them
     * @param own   what only the mock is to know of the event
     */
    private record BroadcastBody(String event, Object data, Map<String, Object> own) {
    }

    private static BroadcastBody readBroadcast(MockHttpRequest request) {
        Map<String, Object> body = null;
        if (request.body().length > 0) {
            try {
                body = JsonTree.asObject(JsonTree.parse(request.body()));
            } catch (IOException _) {
                // A body that is no JSON names no event, which the catalogue refuses.
            }
        }
        if (body == null) {
            return new BroadcastBody(KEY_MESSAGE, Map.of(), Map.of());
        }
        var event = JsonTree.string(body, KEY_EVENT);
        var data = body.get("data");
        var own = JsonTree.object(body, "mock");
        return new BroadcastBody(event == null ? KEY_MESSAGE : event, data == null ? Map.of() : data,
                own == null ? Map.of() : own);
    }

    private static void refuseArguments(MockHttpResponse response, String reason) throws IOException {
        response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(), KEY_MESSAGE, reason));
    }

    private void handleControlBroadcast(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var body = readBroadcast(request);
        var event = body.event();
        // The body's data is the event as a client is sent it, so it holds the catalogue's members
        // only; what the mock is to know beside them (the decision an opened one serves, the capture
        // of a changed plan, the items a drain waits for) stands in the body's own member "mock", and
        // nothing a client is sent stands there.
        var unusable = body.data() instanceof Map<?, ?> ? CatalogueEvents.refusalOfOwn(event, body.own())
                : CatalogueMembers.DATA_IS_NO_OBJECT;
        if (unusable != null) {
            refuseArguments(response, unusable);
            return;
        }
        // A chat event plays another device: the chat registry reads it through its strict record,
        // applies it and sends it on the chat's stream.
        if (chatRegistry.handleBroadcast(event, body.data(), response)) {
            return;
        }
        var said = payloadOf(body.data());
        var outside = CatalogueEvents.refusalOf(event, said);
        if (outside == null && (said.containsKey(CatalogueEvents.OWN_KEY)
                || said.containsKey(CatalogueEvents.INTERNAL_KEY))) {
            outside = "the members $mock and $internal are the mock's own";
        }
        if (outside != null) {
            refuseArguments(response, outside);
            return;
        }
        var known = CatalogueEvents.viewOf(CatalogueEvents.withOwn(said, body.own()));
        var refusal = PlanChangeCapturedEvent.EVENT_NAME.equals(event) ? applyCapturedChange(known)
                : ambiguousEnd(event, known);
        if (refusal != null) {
            refuseArguments(response, refusal);
            return;
        }
        var announced = payloadOf(applyDecisionEffect(event, known));
        broadcastEvent(event, isDecisionEvent(event) ? decisionEvent(event, announced)
                : CatalogueEvents.sorted(event, announced));
        response.json(200, Map.of(KEY_STATUS, "broadcasted", KEY_EVENT, event));
    }

    /**
     * Applies a simulated decision event, so that it leaves a coherent runtime: an opened decision joins the
     * open ones, an answer or a close removes it, and the console's badge therefore follows. The event then
     * names the decision as every event of the runtime does, also where the body says no scope.
     *
     * @param event the event name
     * @param data  the data as the body carries it
     * @return the data to announce; unchanged for another event and where it names no decision
     */
    private Object applyDecisionEffect(String event, Object data) {
        var payload = isDecisionEvent(event) ? JsonTree.asObject(data) : null;
        if (payload == null) {
            return data;
        }
        var id = decisionIdIn(payload);
        if (id == null) {
            return data;
        }
        return DECISION_OPENED.equals(event) ? opened(payload, envelopeIn(payload), id) : ended(payload, id);
    }

    private static boolean isDecisionEvent(String event) {
        return Set.of(DECISION_OPENED, DECISION_ANSWERED, DECISION_CLOSED).contains(event);
    }

    private static Map<String, Object> envelopeIn(Map<String, Object> payload) {
        var decision = JsonTree.object(payload, CONST_DECISION);
        if (decision != null) {
            return decision;
        }
        var question = JsonTree.object(payload, "question");
        return question != null ? question : payload;
    }

    private Object opened(Map<String, Object> payload, Map<String, Object> said, String id) {
        var source = new LinkedHashMap<>(said);
        source.put(KEY_ID, id);
        if (JsonTree.string(source, EventEnvelope.FIELD_SCOPE) == null) {
            var named = JsonTree.string(source, "plan");
            var plan = named != null ? named : afterPrefix(JsonTree.string(source, "subject"), SUBJECT_PLAN);
            if (plan != null) {
                source.put(EventEnvelope.FIELD_SCOPE, DecisionScope.PLAN.value());
                source.put("plan", plan);
            }
        }
        final DecisionEnvelope decision;
        final Map<String, Object> announced;
        try {
            decision = DecisionEnvelope.fromMap(source);
            announced = new LinkedHashMap<>(payload);
            announced.putAll(namedIn(decision));
        } catch (IOException | IllegalArgumentException _) {
            // a payload that is not a decision envelope opens nothing; the notice still goes out
            return payload;
        }
        var path = pathOf(decision);
        synchronized (decisionsLock) {
            var held = openDecisions.get(path);
            if (held == null) {
                // A decision this path inserts is no fixture of the state: a jump that re-seeds
                // the decisions without it closes it for the live clients.
                operatorCreatedDecisions.add(path);
            }
            // A newer revision is served as it is announced; a late event of an older one changes nothing.
            if (held == null || decision.revision() > held.revision()) {
                openDecisions.put(path, decision);
            }
        }
        source.put(KEY_ADDRESS, addressOf(decision));
        announced.put(CONST_DECISION, source);
        return announced;
    }

    /**
     * @param event the event name
     * @param data  the data as the body carries it
     * @return why the simulated end of a decision cannot be applied: several open decisions fit it, and
     *         announcing it would close one for the clients that the runtime still serves; else {@code null}
     */
    private @Nullable String ambiguousEnd(String event, Object data) {
        var payload = Set.of(DECISION_ANSWERED, DECISION_CLOSED).contains(event) ? JsonTree.asObject(data) : null;
        var id = payload == null ? null : decisionIdIn(payload);
        if (id == null) {
            return null;
        }
        var named = openNamed(payload, id);
        return named.size() < 2 ? null : "several open decisions have the id " + id + ", name one by its address: "
                + String.join(", ", named.stream().map(MockRuntimeEngine::addressOf).toList());
    }

    private static @Nullable String decisionIdIn(Map<String, Object> payload) {
        var innerId = JsonTree.string(envelopeIn(payload), KEY_ID);
        return innerId != null ? innerId : JsonTree.string(payload, KEY_ID);
    }

    /** @return the open decisions an event fits: of its id, and of the address and the scope it names, if any */
    private List<DecisionEnvelope> openNamed(Map<String, Object> payload, String id) {
        var address = JsonTree.string(payload, KEY_ADDRESS);
        var scope = JsonTree.object(payload, EventEnvelope.FIELD_SCOPE);
        synchronized (decisionsLock) {
            return openDecisions.values().stream().filter(open -> open.id().equals(id)
                    && (address == null || addressOf(open).equals(address))
                    && (scope == null || isAskedBy(open, scope))).toList();
        }
    }

    private static boolean isAskedBy(DecisionEnvelope decision, Map<String, Object> scope) {
        var asking = eventScopeOf(decision, scopeIdOf(decision));
        return asking.kind().wire().equals(JsonTree.string(scope, "kind"))
                && Objects.equals(asking.id(), JsonTree.string(scope, KEY_ID))
                && (asking.kind() != EventScopeKind.WORKSPACE
                || Objects.equals(asking.projectId(), JsonTree.string(scope, KEY_PROJECT_ID)));
    }

    /** Closes the open decision the event names. */
    private Object ended(Map<String, Object> payload, String id) {
        final DecisionEnvelope decision;
        synchronized (decisionsLock) {
            var named = openNamed(payload, id);
            if (named.size() != 1) {
                return payload;
            }
            decision = named.getFirst();
            openDecisions.remove(pathOf(decision));
        }
        var announced = new LinkedHashMap<>(payload);
        announced.putAll(namedIn(decision));
        return announced;
    }

    /**
     * Applies a broadcast {@code plan.change_captured} to the plan's served list, so the read that
     * follows the event shows the capture the event announced
     * ({@code 01-processes-and-transport.adoc#plan-changes}).
     * <p>
     * The announcement may carry the new capture as its {@code capture} member — a plan's changes in
     * the shape {@code facts.runtime.plan_changes} holds, a {@code state}, the {@code files} and
     * {@code contents} of a capture, or the {@code reason} of an {@code unavailable} one — and the mock
     * then serves it: a plan before its first capture becomes captured, a captured plan may turn
     * unavailable, and a new list and size replace the old. The announcement's plan, head and size must
     * agree with that capture, and the capture must add up to itself, so the mock never serves a list
     * and a size that contradict each other.
     * <p>
     * Without the member the announcement only moves the head of a capture the fixture already holds.
     * The list's totals are derived from its files, so an announcement of a different size than the
     * files the fixture serves cannot be shown without inventing files: it is refused rather than
     * served as a list and a size that contradict each other.
     *
     * @param data the event's payload
     * @return the reason the announcement cannot be served, or {@code null} when it was applied
     */
    private @Nullable String applyCapturedChange(@Nullable Object data) {
        var payload = JsonTree.asObject(data);
        if (payload == null) {
            return "a captured change is a JSON object";
        }
        final PlanChangeCapturedEvent announced;
        try {
            announced = PlanChangeCapturedEvent.fromMap(payload);
        } catch (IOException | IllegalArgumentException e) {
            return e.getMessage();
        }
        var capture = JsonTree.asObject(payload.get(FIELD_CAPTURE));
        if (capture != null) {
            return applyCarriedCapture(announced, capture);
        }
        synchronized (planChangesLock) {
            if (!(planChanges.get(announced.planId()) instanceof PlanChangesCaptured captured)) {
                return "the plan " + announced.planId()
                        + " has no capture in the fixture for the announcement to move";
            }
            var kept = planChangeSizes.get(announced.planId());
            if (kept == null || !kept.equals(announced.size())) {
                return "the announced size of " + announced.planId()
                        + " contradicts the size the mock serves";
            }
            planChanges.put(announced.planId(), new PlanChangesCaptured(captured.planId(),
                    announced.head(), captured.baseRef(), captured.files(),
                    captured.truncated(), captured.filesOmitted(), captured.commits()));
        }
        return null;
    }

    /**
     * Serves the capture an announcement carries, exactly as a fixture's {@code plan_changes} entry
     * seeds it: the plan's answer and the hunks of each of its files. The capture is held to the
     * contract by the same reader the scenario load uses, so a broadcast and a scheduled event can
     * never serve a list, a size and a file's hunks that disagree.
     *
     * @param announced the announcement, already read
     * @param capture   the capture it carries
     * @return the reason the capture cannot be served, or {@code null} when it replaced the plan's
     *         answer
     */
    private @Nullable String applyCarriedCapture(PlanChangeCapturedEvent announced, Map<String, Object> capture) {
        final ScenarioLoader.DecodedCapture decoded;
        try {
            decoded = ScenarioLoader.readCapture(capture, "broadcast");
        } catch (ScenarioValidationException e) {
            return e.getMessage();
        }
        var answer = decoded.answer();
        var disagreement = disagreementOf(announced, answer);
        if (disagreement != null) {
            return disagreement;
        }
        synchronized (planChangesLock) {
            var refusal = transitionRefusal(announced, answer, planChanges.get(answer.planId()));
            if (refusal != null) {
                return refusal;
            }
            planChanges.put(answer.planId(), answer);
            planChangeFiles.put(answer.planId(), new LinkedHashMap<>(decoded.contents()));
            planCommitChanges.put(answer.planId(), decoded.commits());
            applyCaptureSize(answer, announced.size());
        }
        return null;
    }

    /**
     * @param announced the announcement
     * @param answer    the capture it carries
     * @return the reason the announcement and the capture disagree, or {@code null} when they agree
     */
    private static @Nullable String disagreementOf(PlanChangeCapturedEvent announced, PlanChangesAnswer answer) {
        if (!announced.planId().equals(answer.planId())) {
            return ANNOUNCEMENT_OF + announced.planId() + " carries the capture of " + answer.planId();
        }
        if (answer instanceof PlanChangesCaptured captured) {
            if (!announced.head().equals(captured.head())) {
                return ANNOUNCEMENT_OF + announced.planId() + " names the head " + announced.head()
                        + ", its capture " + captured.head();
            }
            if (!agreesWith(captured, announced.size())) {
                return "the announced size of " + announced.planId()
                        + " contradicts the files its capture carries";
            }
            return null;
        }
        if (answer instanceof PlanChangesNotCaptured && !namesNoSize(announced)) {
            return ANNOUNCEMENT_OF + announced.planId() + " names a size of change beside "
                    + answer.state();
        }
        return null;
    }

    /**
     * @param announced the announcement
     * @return whether its figures say that nothing was captured
     */
    private static boolean namesNoSize(PlanChangeCapturedEvent announced) {
        return announced.filesTotal() == 0 && announced.insertionsTotal() == 0
                && announced.deletionsTotal() == 0 && announced.unplannedTotal() == 0;
    }

    /**
     * Holds the capture to the transitions the contract names: a capture moves on to a new capture or to
     * a capture that is gone, never back to the plan's first capture, and a gone capture keeps the figures
     * of the plan's last successful capture, which the announcement must name.
     *
     * @param announced the announcement
     * @param answer    the capture it carries
     * @param previous  the answer the plan serves now, or {@code null}
     * @return the reason the transition cannot be served, or {@code null} when it can
     */
    private @Nullable String transitionRefusal(PlanChangeCapturedEvent announced, PlanChangesAnswer answer,
            @Nullable PlanChangesAnswer previous) {
        if ((previous instanceof PlanChangesCaptured || previous instanceof PlanChangesUnavailable)
                && answer instanceof PlanChangesNotCaptured) {
            return "the capture of " + announced.planId() + " does not go back to " + answer.state();
        }
        if (answer instanceof PlanChangesUnavailable) {
            var retained = planChangeSizes.get(answer.planId());
            if (retained == null) {
                // A state may start on a capture that is gone and declare its figures: they are the
                // plan's last capture, so an announcement of them is coherent before the first read.
                retained = declaredChangeOf(answer.planId());
            }
            if (!announced.size().equals(retained)) {
                return ANNOUNCEMENT_OF + announced.planId() + " names the size "
                        + sizeText(announced.size()) + " beside " + answer.state()
                        + ", its last capture " + sizeText(retained);
            }
        }
        return null;
    }

    /**
     * @param planId a plan's id
     * @return the size the plan's process route declares, or {@code null} when it declares none
     */
    private @Nullable ChangeSize declaredChangeOf(String planId) {
        var runtime = currentRuntimeFixture();
        if (runtime != null && runtime.get(FIXTURE_ROUTES) instanceof Map<?, ?> overrides) {
            var declared = sizeDeclaredIn(planId, overrides.values());
            if (declared != null) {
                return declared;
            }
        }
        for (var route : currentScenario.get().routes().values()) {
            var declared = sizeDeclaredIn(planId, route.representation());
            if (declared != null) {
                return declared;
            }
        }
        return null;
    }

    /**
     * @param planId the plan's id
     * @param value  a route representation, or a collection, list or map of them
     * @return the size the tree declares for the plan, or {@code null} when it declares none
     */
    private static @Nullable ChangeSize sizeDeclaredIn(String planId, @Nullable Object value) {
        if (value instanceof Map<?, ?> raw) {
            return sizeDeclaredInMap(planId, JsonTree.asObject(raw));
        }
        if (value instanceof Iterable<?> members) {
            for (var member : members) {
                var declared = sizeDeclaredIn(planId, member);
                if (declared != null) {
                    return declared;
                }
            }
        }
        return null;
    }

    /**
     * @param planId the plan's id
     * @param map    one route representation, or {@code null}
     * @return the size the map, or a tree below it, declares for the plan, or {@code null}
     */
    private static @Nullable ChangeSize sizeDeclaredInMap(String planId, @Nullable Map<String, Object> map) {
        if (map == null) {
            return null;
        }
        if (planId.equals(JsonTree.string(map, KEY_PLAN_ID))) {
            var own = sizeOfChangeMember(map);
            if (own != null) {
                return own;
            }
        }
        for (var member : map.values()) {
            var declared = sizeDeclaredIn(planId, member);
            if (declared != null) {
                return declared;
            }
        }
        return null;
    }

    /**
     * @param map an object that may carry a {@code change}
     * @return the size the member names, or {@code null}
     */
    private static @Nullable ChangeSize sizeOfChangeMember(Map<String, Object> map) {
        try {
            return ChangeSize.fromMap(JsonTree.asObject(map.get(FIELD_CHANGE)));
        } catch (IllegalArgumentException _) {
            // A size the codec refuses is no measurement; a deeper declaration may stand.
            return null;
        }
    }

    /**
     * The size of change a capture stands for. A whole list is its own measurement; a cut list
     * answers part of its files, so its plan's whole size is the declared one.
     *
     * @param captured the capture
     * @param declared the size the plan declares, or {@code null} when it declares none
     * @return the plan's size of change
     */
    private static ChangeSize sizeOf(PlanChangesCaptured captured, @Nullable ChangeSize declared) {
        return captured.truncated() && declared != null ? declared : captured.totals();
    }

    /**
     * Whether a capture can stand for the declared size. A whole list is exactly the declared
     * measurement; a cut list answers the listed files and names the rest, so the listed files plus
     * the files left out are the declared count, and no listed figure exceeds the declared one.
     *
     * @param captured the capture
     * @param declared the size an announcement names, or the plan's own
     * @return whether the capture agrees with it
     */
    private static boolean agreesWith(PlanChangesCaptured captured, ChangeSize declared) {
        if (!captured.truncated()) {
            return captured.totals().equals(declared);
        }
        var listed = captured.totals();
        return (long) listed.files() + captured.filesOmitted() == declared.files()
                && listed.insertions() <= declared.insertions()
                && listed.deletions() <= declared.deletions()
                && listed.unplanned() <= declared.unplanned()
                && (long) listed.unplanned() + captured.filesOmitted() >= declared.unplanned();
    }

    /**
     * @param size a size of change, or {@code null}
     * @return its four figures for a refusal message
     */
    private static String sizeText(@Nullable ChangeSize size) {
        if (size == null) {
            return "none";
        }
        return size.files() + " files, " + size.insertions() + " insertions, "
                + size.deletions() + " deletions, " + size.unplanned() + " unplanned";
    }

    /**
     * Records the figures a capture leaves the plan with: the capture's own where it is captured, the
     * last successful capture's where it is gone, and none where the plan was never captured. A cut
     * capture leaves the whole size its announcement names, never the listed files alone.
     *
     * @param answer   the answer just served
     * @param declared the plan's whole size the announcement names
     */
    private void applyCaptureSize(PlanChangesAnswer answer, ChangeSize declared) {
        if (answer instanceof PlanChangesCaptured captured) {
            planChangeSizes.put(answer.planId(), sizeOf(captured, declared));
        } else if (answer instanceof PlanChangesNotCaptured) {
            planChangeSizes.remove(answer.planId());
        }
    }

    /**
     * Records one operator act: an authenticated request that is not a read. A dialogue sends one
     * when it sends what the operator chose. A request is recorded whether the runtime accepts or
     * refuses it, so the log proves what was sent, not what took effect. The channel is the listener's
     * — {@code cli} on the Unix socket, {@code web} with the device on the web listener — never a
     * request's own default. The log is what {@code GET /mock/acts} serves.
     *
     * @param request the authenticated request
     * @param isWeb   {@code true} if the request arrived on the web listener
     */
    private void recordOperatorAct(MockHttpRequest request, boolean isWeb) {
        var method = request.method().toUpperCase(Locale.ROOT);
        if ("GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method)) {
            return;
        }
        if (request.path().startsWith("/mcp")) {
            // A JSON-RPC call of the relay's MCP endpoint is no operator act.
            return;
        }
        var act = new LinkedHashMap<String, Object>();
        act.put(KEY_METHOD, method);
        act.put("path", request.path());
        act.put(KEY_STATE, currentStateId.get());
        act.put(KEY_CHANNEL, isWeb ? CHANNEL_WEB : CHANNEL_CLI);
        var deviceId = isWeb ? webListenerDevice() : null;
        if (deviceId != null) {
            act.put(KEY_DEVICE_ID, deviceId);
        }
        if (recordActBodies && carriesDecisionBody(request.path())) {
            act.put("body", request.bodyText());
        }
        operatorActs.add(act);
    }

    /**
     * @return the id of the device the web listener's secret belongs to, or {@code null} when no
     *         device is paired
     */
    private @Nullable String webListenerDevice() {
        synchronized (devicesLock) {
            return pairedDevices.isEmpty() ? null : pairedDevices.getFirst().deviceId();
        }
    }

    /**
     * @param path a request path
     * @return whether the act is a decision answer, withdrawal or interpretation whose body a
     *         dialogue test asserts; every other body (credentials, device secrets, decision chat)
     *         stays out of the act log
     */
    private static boolean carriesDecisionBody(String path) {
        if (!path.contains(SEGMENT_DECISIONS)) {
            return false;
        }
        // A credential or device route that happens to carry a decision segment stays out: its body
        // is a secret, never a decision the act log may show.
        if (path.startsWith(PATH_CREDENTIALS) || path.startsWith(PATH_DEVICES)
                || path.startsWith("/api/v1/devices")) {
            return false;
        }
        return path.endsWith("/answer") || path.endsWith("/withdraw")
                || path.endsWith("/interpret");
    }

    private void handleControlActs(MockHttpResponse response) throws IOException {
        var acts = List.copyOf(operatorActs);
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_COUNT, acts.size());
        body.put("acts", acts);
        response.json(200, body);
    }

    /** A run that starts at the move of the tokens holds the stores its state declares; any other has none to move. */
    private void seedStoreMove() {
        var stateId = fixtureStateId.get();
        var moving = STATE_STORE_CONFIRM_MOVE.equals(stateId) || STATE_STORE_MOVE.equals(stateId);
        var declared = moving ? stateFacts(stateId) : null;
        var from = declared == null ? null : JsonTree.string(declared, "from");
        var to = declared == null ? null : JsonTree.string(declared, "to");
        storeMoveFrom = from == null ? STORE_OS : from;
        storeMoveTo = to == null ? STORE_OS : to;
        // A move that runs was confirmed: the store it leads to is the recorded one.
        machineCredentialStore = STATE_STORE_MOVE.equals(stateId) ? storeMoveTo : STORE_OS;
    }

    private void initDefaultOnboarding() {
        synchronized (onboardingLock) {
            machineSettingsRevision = 4;
            machineDocumentsMode = DocumentsMode.ASK.wireValue();
            machineLanguageInterface = LANGUAGE_CODE_ENGLISH;
            machineLanguageModel = LANGUAGE_CODE_ENGLISH;
            roleAnswers.reset();
            seedStoreMove();
            verifiedCredential = null;
            machineVerifiedProviders.clear();
            recordedChoices.clear();
            machineProviders = List.of(new ProviderChoice(CONST_GITHUB, "gh"));
            machineProvidersChosen = false;
            machineDefaultsChosen = false;
            machineHarnesses.clear();
            machineHarnessDefault = null;
            onboardingAuto = false;
            // A later run of another scenario starts no Change: the origin never outlives its run.
            onboardingChangeFromResult = false;
            machinePlanDefaults = new LinkedHashMap<>();
            machinePlanDefaults.put(KEY_LANDING, PlanDefaults.LANDING_PULL_REQUEST);
            machinePlanDefaults.put(KEY_METHOD, PlanDefaults.METHOD_TEST_FIRST);
            machinePlanDefaults.put(KEY_ASKING, PlanDefaults.ASK_KEY_POINTS);
            machineRememberedConsents.clear();
            var fixture = startRuntimeFixture();
            reservedConsentIds.clear();
            declaredConsentIds(fixture).forEach(reservedConsentIds::add);
            if (fixture != null && fixture.containsKey(FIXTURE_CONSENTS)) {
                // A state that declares its remembered consents says all of them, also one of a kind
                // this contract does not know, which the clients list by its wire name. Each gets the
                // id its withdrawal is addressed to, where the fixture names none: one no record declares.
                for (var declared : fixtureObjects(fixture, FIXTURE_CONSENTS)) {
                    var consent = new LinkedHashMap<>(declared);
                    consent.computeIfAbsent(KEY_CONSENT_ID, _ -> nextConsentId());
                    machineRememberedConsents.add(consent);
                }
            } else {
                machineRememberedConsents.add(rememberedConsent(ConsentKind.SCAN_HARNESSES.wireValue(),
                        KEY_TERMINAL, SEEDED_GRANTED_AT));
                machineRememberedConsents.add(rememberedConsent(ConsentKind.PROBE_HARNESS_LOGIN.wireValue(),
                        "Firefox", "2026-10-12T09:12:00Z"));
            }
            for (var seeded : fixtureObjects(fixture, FIXTURE_PROJECT_CONSENTS)) {
                machineRememberedConsents.add(seededConsent(seeded));
            }
            machineCredentials.clear();
            machineCredentials.add(acceptingKinds(credential(CONST_GITHUB, PROVIDER_NAME_GITHUB, "fine-grained", 9, false),
                    List.of("fine-grained", "classic")));
            machineCredentials.add(acceptingKinds(credential(CONST_SONAR, PROVIDER_NAME_SONAR, "user token", null, false),
                    List.of("user token")));
        }
    }

    /**
     * @param isWeb whether the step came through the web listener
     * @return the channel a consent given by the step is recorded with: the label of the paired
     *         device, or the terminal
     */
    private String consentChannel(boolean isWeb) {
        if (!isWeb) {
            return KEY_TERMINAL;
        }
        synchronized (devicesLock) {
            return pairedDevices.isEmpty() ? CHANNEL_WEB : pairedDevices.getFirst().label();
        }
    }

    private boolean isConsentRemembered(ConsentKind kind, @Nullable String provider) {
        synchronized (onboardingLock) {
            return machineRememberedConsents.stream().anyMatch(consent -> isConsentOf(consent, kind, provider));
        }
    }

    private static boolean isConsentOf(Map<String, Object> consent, ConsentKind kind, @Nullable String provider) {
        return kind.wireValue().equals(consent.get("kind"))
                && (provider == null || provider.equals(consent.get(KEY_PROVIDER)));
    }

    /**
     * Announces a changed setting of the machine with the record's new revision ({@code settings.changed},
     * level {@code machine}); call under the onboarding lock, after the revision moved.
     *
     * @param key     the key that changed
     * @param channel the channel of the client that changed it
     */
    private void broadcastMachineSetting(String key, String channel) {
        broadcastEvent(SETTINGS_CHANGED, Map.of(
                KEY_LEVEL, FIELD_MACHINE,
                "keys", List.of(key),
                KEY_REVISION, machineSettingsRevision,
                KEY_CHANNEL, channel));
    }

    private void rememberConsent(ConsentKind kind, @Nullable String provider, String channel) {
        synchronized (onboardingLock) {
            machineRememberedConsents.removeIf(consent -> kind.wireValue().equals(consent.get(KEY_KIND)));
            var consent = rememberedConsent(kind.wireValue(), channel, Instant.now().toString());
            if (provider != null) {
                consent.put(KEY_PROVIDER, provider);
            }
            machineRememberedConsents.add(consent);
            // The remembered consents are part of the settings snapshot: a change moves its revision,
            // and a settings view open in another client reads the list and the role again.
            machineSettingsRevision++;
            broadcastMachineSetting(CONSENT_PREFIX + kind.wireValue(), channel);
        }
    }

    /**
     * Serves the machine's answer ({@code GET /api/v1/machine}): what the scenario's route names,
     * with the speech role's methods as they stand now, so a withdrawn consent takes its method out
     * of use at once.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} if the request read the machine
     * @throws IOException on I/O error
     */
    private boolean handleInject(MockHttpRequest request, MockHttpResponse response) throws IOException {
        return speechRegistry.handleInject(request, response) || chatRegistry.handleInject(request, response);
    }

    private boolean handleMcpOrSpeech(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if ("/mcp".equals(request.path())) {
            handleMcp(request, response);
            return true;
        }
        return speechRegistry.handle(request, response) || handleMachineRoute(request, response);
    }

    private boolean handleMachineRoute(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!"GET".equals(request.method()) || !MachineApiPaths.MACHINE.equals(request.path())) {
            return false;
        }
        var route = activeRoute("GET", MachineApiPaths.MACHINE);
        var body = new LinkedHashMap<String, Object>();
        if (route != null && route.representation() instanceof Map<?, ?> declared) {
            declared.forEach((key, value) -> body.put(String.valueOf(key), value));
        }
        body.put(SpeechRole.MEMBER, speechRegistry.role().toMap());
        response.json(route != null ? route.status() : 200, body);
        return true;
    }

    /** @return an id no other remembered consent of this run carries, also none the scenario's fixture declares */
    private String nextConsentId() {
        String id;
        do {
            id = "con-%06d".formatted(consentSequence.incrementAndGet());
        } while (reservedConsentIds.contains(id));
        return id;
    }

    /**
     * @param fixture the runtime fixture the consents are seeded from, may be {@code null}
     * @return the ids its remembered consents declare, which no generated id may repeat
     */
    private static List<String> declaredConsentIds(@Nullable Map<String, Object> fixture) {
        var ids = new ArrayList<String>();
        for (var member : List.of(FIXTURE_CONSENTS, FIXTURE_PROJECT_CONSENTS)) {
            for (var consent : fixtureObjects(fixture, member)) {
                var id = JsonTree.string(consent, KEY_CONSENT_ID);
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    /**
     * @param kind      the kind's wire value
     * @param channel   the channel that gave the consent
     * @param grantedAt when it was given
     * @return the record the settings serve for it, with an id of its own ({@code consent_id}): a kind
     *         is remembered once per project, so only the id addresses one record
     */
    private Map<String, Object> rememberedConsent(String kind, String channel, String grantedAt) {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_CONSENT_ID, nextConsentId());
        map.put("kind", kind);
        map.put(KEY_STATUS, VALUE_REMEMBERED);
        map.put(KEY_REMEMBER, true);
        map.put(KEY_GRANTED_AT, grantedAt);
        map.put(KEY_CHANNEL, channel);
        return map;
    }

    /**
     * @param seeded a remembered consent as a scenario's fixture names it ({@code facts.runtime.project_consents}):
     *               its kind, when and where it was given, and for a kind of a project the project and
     *               the number of scripts it covers
     * @return the record the settings serve for it
     */
    private Map<String, Object> seededConsent(Map<String, Object> seeded) {
        var named = JsonTree.string(seeded, KEY_KIND);
        var kind = named == null ? null : ConsentKind.fromWire(named);
        if (kind == null) {
            throw new IllegalStateException(PATH_PROJECT_CONSENTS + " names no consent kind: " + named);
        }
        var channel = JsonTree.string(seeded, KEY_CHANNEL);
        var grantedAt = JsonTree.string(seeded, KEY_GRANTED_AT);
        var consent = rememberedConsent(kind.wireValue(), channel == null ? KEY_TERMINAL : channel,
                grantedAt == null ? SEEDED_GRANTED_AT : grantedAt);
        var declaredId = JsonTree.string(seeded, KEY_CONSENT_ID);
        if (declaredId != null) {
            // The id the fixture names is the record's: the validation refused one named twice.
            consent.put(KEY_CONSENT_ID, declaredId);
        }
        for (var member : List.of(KEY_PROJECT, KEY_SCRIPT_COUNT, "scripts")) {
            if (seeded.get(member) != null) {
                consent.put(member, seeded.get(member));
            }
        }
        return consent;
    }

    private static Map<String, Object> credential(String key, String provider, String kind,
            @Nullable Integer expiresInDays, boolean expired) {
        var map = new LinkedHashMap<String, Object>();
        map.put("key", key);
        map.put(KEY_PROVIDER, provider);
        map.put("kind", kind);
        if (expiresInDays != null) {
            map.put(KEY_EXPIRES_IN_DAYS, expiresInDays);
        }
        map.put(KEY_EXPIRED, expired);
        return map;
    }

    /**
     * @param credential a credential's status
     * @param kinds the kinds its provider accepts, which a replacement chooses from
     * @return the status with the accepted kinds
     */
    private static Map<String, Object> acceptingKinds(Map<String, Object> credential, List<String> kinds) {
        credential.put("accepted_kinds", kinds);
        return credential;
    }

    private boolean handleOnboardingRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var path = request.path();
        var method = request.method();
        if ("/api/v1/onboarding/state".equals(path) && "GET".equals(method)) {
            handleOnboardingState(response);
            return true;
        }
        if ("/api/v1/onboarding/step".equals(path) && METHOD_POST.equals(method)) {
            handleOnboardingStep(request, response, isWeb);
            return true;
        }
        if ("/api/v1/onboarding/auto".equals(path) && METHOD_POST.equals(method)) {
            handleOnboardingAuto(response);
            return true;
        }
        return false;
    }

    private void handleOnboardingState(MockHttpResponse response) throws IOException {
        Map<String, Object> served;
        synchronized (this) {
            var stateId = currentStateId.get();
            served = mergeRepresentation(currentScenario.get().state(stateId), stateId);
        }
        response.json(200, served);
    }

    /**
     * Serves the current onboarding state. The state's representation is the operator state the
     * scenario file carries; this endpoint keeps the flat member names the onboarding clients read
     * (the summary, the domain facts, the state's revision, the state id, the link map) and preserves
     * the whole operator envelope under {@code operator}.
     *
     * @param state   the state definition, may be {@code null}
     * @param stateId the state id
     * @return the response body
     */
    private Map<String, Object> mergeRepresentation(@Nullable StateDefinition state, @Nullable String stateId) {
        var body = new LinkedHashMap<String, Object>();
        if (state != null && state.representation() instanceof Map<?, ?> declared) {
            var rep = representedNow(stateId, declared);
            copyOperatorFacts(rep, body);
            copyOperatorScope(rep, body);
            var revision = rep.get(OperatorStateResource.FIELD_REVISION);
            if (revision != null) {
                body.put(OperatorStateResource.FIELD_REVISION, revision);
            }
            body.put(OPERATOR_FIELD, rep);
        }
        var links = onboardingLinkMap(state);
        links.keySet().removeIf(linkId -> !speechRegistry.offersLink(stateId, linkId));
        if (!links.isEmpty()) {
            body.put(KEY_LINKS, links);
        }
        body.put(KEY_STATE, stateId == null ? null : servedStateId(stateId));
        body.put("completed_steps", completedStepsFor(stateId));
        body.put("auto", onboardingAuto);
        body.put("step_summaries", stepSummariesFor(stateId));
        return body;
    }

    /**
     * A later run of the language proposes what the machine has recorded: the interface language and
     * the model language as it was chosen, {@code same} where it follows the interface.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    private void proposeRecordedLanguage(@Nullable String stateId, Map<Object, Object> representation) {
        if (!STATE_LANGUAGE_LATER.equals(stateId)) {
            return;
        }
        var facts = new LinkedHashMap<String, Object>();
        var declared = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (declared != null) {
            facts.putAll(declared);
        }
        synchronized (onboardingLock) {
            facts.put(KEY_INTERFACE, machineLanguageInterface);
            facts.put(KEY_MODEL, machineLanguageModel);
        }
        representation.put(OperatorStateResource.FIELD_FACTS, facts);
    }

    /**
     * A later run of the harnesses proposes what the machine has enrolled: the recorded harnesses
     * are ticked and the recorded default is marked, a removed harness is not ticked and one
     * enrolled in an earlier run is no longer new.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    private void proposeRecordedHarnesses(@Nullable String stateId,
            Map<Object, Object> representation) {
        if (!STATE_HARNESS_CHOOSE_LATER.equals(stateId)) {
            return;
        }
        List<String> recorded;
        String defaultId;
        synchronized (onboardingLock) {
            if (machineHarnesses.isEmpty()) {
                return;
            }
            recorded = List.copyOf(machineHarnesses);
            defaultId = machineHarnessDefault;
        }
        var facts = factsWithDeclared(representation);
        if (facts.get(KEY_CHOSEN_HARNESSES) instanceof List<?> rows) {
            facts.put(KEY_CHOSEN_HARNESSES, tickRecordedHarnesses(rows, recorded, defaultId));
        }
        if (defaultId != null && !defaultId.isBlank()) {
            facts.put(KEY_DEFAULT_HARNESS, defaultId);
        }
        representation.put(OperatorStateResource.FIELD_FACTS, facts);
    }

    /**
     * A later run of the models proposes what an earlier one recorded, and the harnesses say how many
     * roles use each of them, which a harness in use cannot be removed from.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    private void proposeRecordedChoices(@Nullable String stateId, Map<Object, Object> representation) {
        var facts = factsWithDeclared(representation);
        if (STATE_MODELS_LATER.equals(stateId)) {
            recordedChoices.proposeModels(facts);
        } else if (STATE_HARNESS_CHOOSE_LATER.equals(stateId)) {
            RecordedChoices.countRoles(facts, roleAnswers.answeredRoles(stateFacts(STATE_ROLES_LATER)));
        } else {
            return;
        }
        representation.put(OperatorStateResource.FIELD_FACTS, facts);
    }

    /**
     * @param representation the representation to serve
     * @return its facts with any declared ones kept
     */
    private static Map<String, Object> factsWithDeclared(Map<Object, Object> representation) {
        var facts = new LinkedHashMap<String, Object>();
        var declared = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (declared != null) {
            facts.putAll(declared);
        }
        return facts;
    }

    /**
     * @param rows      the offered harness rows
     * @param recorded  the harnesses the machine recorded
     * @param defaultId the recorded default harness, or {@code null}
     * @return the rows with the recorded harnesses and default marked
     */
    private static List<Map<String, Object>> tickRecordedHarnesses(List<?> rows, List<String> recorded,
            @Nullable String defaultId) {
        var updated = new ArrayList<Map<String, Object>>();
        for (var entry : rows) {
            if (!(entry instanceof Map<?, ?> row)) {
                continue;
            }
            var copy = new LinkedHashMap<String, Object>();
            row.forEach((key, value) -> copy.put(String.valueOf(key), value));
            var id = JsonTree.string(copy, "harness_id");
            copy.put("enrolled", id != null && recorded.contains(id));
            if (defaultId != null && !defaultId.isBlank()) {
                copy.put(KEY_DEFAULT_HARNESS, defaultId.equals(id));
            }
            updated.add(copy);
        }
        return updated;
    }

    /**
     * A later run of the credential store proposes the store the machine uses now.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    private void proposeRecordedStore(@Nullable String stateId, Map<Object, Object> representation) {
        if (!STATE_STORE_CHOOSE_LATER.equals(stateId)) {
            return;
        }
        var facts = new LinkedHashMap<String, Object>();
        var declared = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (declared != null) {
            facts.putAll(declared);
        }
        synchronized (onboardingLock) {
            facts.put(KEY_CURRENT, machineCredentialStore);
        }
        representation.put(OperatorStateResource.FIELD_FACTS, facts);
    }

    /**
     * A later run of the plan defaults proposes the values the machine recorded in an earlier run.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    private void proposeRecordedDefaults(@Nullable String stateId,
            Map<Object, Object> representation) {
        if (!STATE_DEFAULTS_REVIEW_LATER.equals(stateId)) {
            return;
        }
        var facts = new LinkedHashMap<String, Object>();
        var declared = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (declared != null) {
            facts.putAll(declared);
        }
        synchronized (onboardingLock) {
            if (!machineDefaultsChosen) {
                return;
            }
            for (var key : List.of(KEY_LANDING, KEY_METHOD, KEY_ASKING)) {
                var value = machinePlanDefaults.get(key);
                if (value != null) {
                    facts.put(key, value);
                }
            }
            var posture = machinePlanDefaults.get(KEY_POSTURE);
            if (posture != null) {
                facts.put(KEY_POSTURE, posture);
            } else {
                facts.remove(KEY_POSTURE);
            }
        }
        representation.put(OperatorStateResource.FIELD_FACTS, facts);
    }

    /**
     * Copies the operator state's facts to the flat members the onboarding clients read.
     *
     * @param representation the operator state representation
     * @param body           the response body to complete
     */
    private static void copyOperatorFacts(Map<?, ?> representation, Map<String, Object> body) {
        var facts = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (facts == null) {
            return;
        }
        for (var entry : facts.entrySet()) {
            if (!FIXTURE_RUNTIME.equals(entry.getKey()) && !FIXTURE_SUMMARY.equals(entry.getKey())) {
                body.put(entry.getKey(), entry.getValue());
            }
        }
        var summary = JsonTree.string(facts, FIXTURE_SUMMARY);
        if (summary != null) {
            body.put(FIXTURE_SUMMARY, summary);
        }
    }

    /**
     * Copies the operator scope's kind to the flat {@code scope} member.
     *
     * @param representation the operator state representation
     * @param body           the response body to complete
     */
    private static void copyOperatorScope(Map<?, ?> representation, Map<String, Object> body) {
        var scope = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_SCOPE));
        if (scope == null) {
            return;
        }
        var kind = JsonTree.string(scope, FIELD_SCOPE_KIND);
        if (kind != null) {
            body.put(OperatorStateResource.FIELD_SCOPE, kind);
        }
    }

    /**
     * @param state the state definition, may be {@code null}
     * @return the state's scenario links keyed by operator link id, in order
     */
    private static Map<String, Object> onboardingLinkMap(@Nullable StateDefinition state) {
        var links = new LinkedHashMap<String, Object>();
        if (state == null) {
            return links;
        }
        for (var entry : state.links().entrySet()) {
            var link = entry.getValue();
            var target = new LinkedHashMap<String, Object>();
            target.put(KEY_HREF, Objects.requireNonNullElse(link.href(), "/api/v1/onboarding/step"));
            target.put(KEY_METHOD, link.method());
            target.put("next", servedStateId(link.next()));
            links.put(entry.getKey(), target);
        }
        return links;
    }

    /**
     * The summary the runtime reports for each done step: the recorded value of an aspect the
     * onboarding has already passed, keyed by the step number (1 to 8; step 2, the
     * ecosystems, has no summary: no state of it is served here).
     *
     * @param stateId the current state
     * @return the summaries of the done steps
     */
    private Map<String, String> stepSummariesFor(@Nullable String stateId) {
        var summaries = new LinkedHashMap<String, String>();
        if (stateId == null) {
            return summaries;
        }
        var upTo = completedStepsFor(stateId);
        for (var aspect : OnboardingAspect.values()) {
            if (aspect.step() <= upTo) {
                summaries.put(String.valueOf(aspect.step()), recordedSummaryOf(aspect));
            }
        }
        return summaries;
    }

    /**
     * @param aspect an aspect of the setup
     * @return what the mock says is recorded for it
     */
    private String recordedSummaryOf(OnboardingAspect aspect) {
        return switch (aspect) {
            case LANGUAGE -> languageSummary();
            case HARNESSES -> "Claude Code 2.4.1 (default), OpenCode 1.9.0";
            case MODELS -> modelsSummary();
            case ROLES -> "31 roles assigned";
            case CREDENTIALS -> STORE_NAME_KEYCHAIN;
            case PROVIDERS -> "GitHub (gh)";
            case PLANS -> "Pull Request \u00b7 Test first \u00b7 key points";
        };
    }

    /**
     * @param stateId the current state, may be {@code null}
     * @return the number of the last step that is done there. A change opened from the automatic
     *         run's result counts as its aspect's step of the first run, as the status says it: the
     *         setup is not over before {@code done} accepted the result
     */
    private int completedStepsFor(@Nullable String stateId) {
        if (stateId == null) {
            return 0;
        }
        if (STATE_ONBOARD_COMPLETED.equals(stateId) || STATE_ONBOARD_SUMMARY.equals(stateId)
                || stateId.startsWith(STATE_SETTINGS_PREFIX) || isLaterRunOfTheSettings(stateId)) {
            return ONBOARDING_STEPS;
        }
        var aspect = MachineOnboardingState.aspectOf(servedStateId(stateId));
        return aspect != null ? aspect.stepBefore() : 0;
    }

    /**
     * Refuses a step whose state was left since it was read. The caller holds the engine's monitor.
     *
     * @param stateId  the state the step was read against
     * @param response the response a refusal is written to
     * @return whether the step was refused
     * @throws IOException on write failure
     */
    private boolean refusedAsLeft(@Nullable String stateId, MockHttpResponse response) throws IOException {
        var current = currentStateId.get();
        if (Objects.equals(current, stateId)) {
            return false;
        }
        var stale = new LinkedHashMap<String, Object>();
        stale.put(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire());
        stale.put(KEY_MESSAGE, "The state '" + (stateId == null ? null : servedStateId(stateId))
                + "' was left meanwhile");
        stale.put(KEY_STATE, current == null ? null : servedStateId(current));
        response.json(409, stale);
        return true;
    }

    /**
     * Refuses a step that names a link its state does not have: an answer is never replaced by another
     * one, also not the answer to a state that was left meanwhile, by an automatic move or by another
     * client. Only a step without a link takes the state's first.
     *
     * @param stateId  the state the step was read against
     * @param state    its definition
     * @param linkName the link the step names, or {@code null}
     * @param response the response a refusal is written to
     * @return whether the step was refused
     * @throws IOException on write failure
     */
    private static boolean refusedAsUnknown(String stateId, StateDefinition state, @Nullable String linkName,
            MockHttpResponse response) throws IOException {
        if (linkName == null || state.links().containsKey(linkName)) {
            return false;
        }
        response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(), KEY_MESSAGE,
                "The state offers no link of this name", KEY_STATE, servedStateId(stateId)));
        return true;
    }

    /**
     * Refuses a {@code step_out} whose reason is not the text its link declares
     * ({@code text[1..2000]}), whichever address the step came to.
     *
     * @param stateId  the state the step leaves
     * @param linkName the link taken
     * @param body     the step's body
     * @param response the response a refusal is written to
     * @return whether the step was refused
     * @throws IOException on write failure
     */
    private static boolean refusedReason(@Nullable String stateId, @Nullable String linkName,
            Map<String, Object> body, MockHttpResponse response) throws IOException {
        if (!LINK_STEP_OUT.equals(linkName)) {
            return false;
        }
        if (body.get(KEY_REASON) instanceof String reason && !reason.isEmpty()
                && reason.codePointCount(0, reason.length()) <= STEP_OUT_REASON_LENGTH) {
            return false;
        }
        response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                KEY_MESSAGE, "step_out needs its reason, a text of 1 to " + STEP_OUT_REASON_LENGTH + " characters",
                KEY_STATE, stateId == null ? "" : servedStateId(stateId)));
        return true;
    }

    /**
     * Lets the speech role take a step of the onboarding, whichever address the step came to: the
     * step route or the link's own.
     *
     * @param stateId      the state the step leaves
     * @param linkName     the link taken
     * @param body         the step's body
     * @param scenarioNext the state the scenario's link names
     * @param isWeb        whether the step came through the web listener
     * @param response     the response a refusal is written to
     * @return the state to enter, or {@code null} after the role refused the step on the response
     * @throws IOException on write failure
     */
    private @Nullable String speechTarget(@Nullable String stateId, @Nullable String linkName,
            Map<String, Object> body, String scenarioNext, boolean isWeb, MockHttpResponse response)
            throws IOException {
        var left = stateId != null ? stateId : "";
        var step = speechRegistry.step(left, linkName, body, scenarioNext, consentChannel(isWeb));
        var refusal = step.refusal();
        if (refusal != null) {
            var detail = step.detail();
            response.json(refusal.status(), Map.of(KEY_ERROR, refusal.wire(), KEY_MESSAGE,
                    detail != null ? detail : "", KEY_STATE, servedStateId(left)));
            return null;
        }
        var next = step.next();
        return next != null ? next : scenarioNext;
    }

    /** Refuses an impossible decision about a role, whichever address the step came to: it records nothing. */
    private boolean refusedRoleAnswer(String stateId, String linkName, Map<String, Object> body,
            MockHttpResponse response) throws IOException {
        var refusal = RoleAnswers.records(stateId, linkName) ? RoleAnswers.refusal(stateFacts(stateId), body) : null;
        if (refusal == null) {
            return false;
        }
        response.json(ApiErrorCode.INVALID_ARGUMENTS.status(), Map.of(KEY_ERROR,
                ApiErrorCode.INVALID_ARGUMENTS.wire(), KEY_MESSAGE, refusal));
        return true;
    }

    private void handleOnboardingStep(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var body = readBodyMap(request);
        var linkName = JsonTree.string(body, "link");
        StateDefinition state;
        String previousState;
        synchronized (this) {
            previousState = currentStateId.get();
            state = currentScenario.get().state(previousState);
        }
        if (state == null || state.links().isEmpty()) {
            response.json(409, Map.of(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(), KEY_STATE,
                    previousState != null ? previousState : ""));
            return;
        }
        if (refusedAsUnknown(previousState, state, linkName, response)) {
            return;
        }
        var chosen = chooseLink(state, linkName);
        if (refusedRoleAnswer(previousState, chosen.getKey(), body, response)) {
            return;
        }
        var link = chosen.getValue();
        if (link.status() >= 400) {
            response.json(link.status(), Map.of(KEY_ERROR,
                    Objects.requireNonNullElse(link.error(), "rejected"), KEY_STATE, servedStateId(previousState)));
            return;
        }
        String newState;
        Map<String, Object> served;
        synchronized (this) {
            // The check, what the step records and the transition are one step: a step another client
            // overtook is refused and changes nothing. Its answer belongs to it too: a state left by an
            // automatic move takes its facts along.
            if (refusedAsLeft(previousState, response)
                    || refusedReason(previousState, chosen.getKey(), body, response)) {
                return;
            }
            var scenarioNext = speechTarget(previousState, chosen.getKey(), body, link.next(), isWeb, response);
            if (scenarioNext == null) {
                return;
            }
            if (previousState.startsWith("language.")) {
                recordInterfaceLanguage(body, previousState, linkName);
            }
            recordStepAnswer(previousState, linkName, body, channelOf(isWeb));
            transitionTo(onboardingTarget(previousState, linkName,
                    storeMoveTarget(previousState, linkName,
                            pastTokenState(previousState, linkName, body, scenarioNext)),
                    Boolean.parseBoolean(JsonTree.string(body, KEY_VERIFY))));
            newState = currentStateId.get();
            served = mergeRepresentation(currentScenario.get().state(newState), newState);
        }
        announceFinishedAspect(previousState, newState);
        response.json(link.status(), served);
    }

    /** Says how far the setup has come when a step left the aspect it stood in. */
    private void announceFinishedAspect(String previousState, @Nullable String newState) {
        var previousAspect = MachineOnboardingState.aspectOf(previousState);
        var newAspect = MachineOnboardingState.aspectOf(newState);
        if (previousAspect != null && newAspect != previousAspect) {
            var eventState = newState != null && !newState.isBlank() ? newState : STATE_ONBOARD_COMPLETED;
            broadcastEvent(EventName.PROGRESS_CHANGED.wire(), Map.of(
                    "done", completedStepsFor(eventState), "of", ONBOARDING_STEPS,
                    EventEnvelope.FIELD_SCOPE, MACHINE_SCOPE));
        }
    }

    /**
     * The state a step leads to.
     *
     * A later run opened from the automatic run's result returns to that result once its aspect is
     * done, as the catalogue's {@code onboard.next} routes it: a {@code change} on {@code auto.result}
     * calls the aspect as a later run and its return leads back to the result (State Catalogue
     * § {@code auto.result} and § {@code onboard.next}). A run opened from the settings keeps the
     * settings return the scenario names, and a step out ({@code step_out}) goes there as the
     * catalogue says.
     *
     * @param previousState the state the step left, may be {@code null}
     * @param linkName      the link the step took, may be {@code null}
     * @param scenarioNext  the state the scenario's link names
     * @param verifyAsked   whether the step asked for a check of the providers
     * @return the state to enter
     */
    private String onboardingTarget(@Nullable String previousState, @Nullable String linkName,
            String scenarioNext, boolean verifyAsked) {
        if ("auto.result".equals(previousState) && linkName != null && linkName.startsWith("change:")) {
            onboardingChangeFromResult = true;
            return scenarioNext;
        }
        if (STATE_PROVIDERS_LATER.equals(previousState) && LINK_SET.equals(linkName) && verifyAsked
                && !onboardingChangeFromResult) {
            // The check a later run asked for ends in its result, as the check of one credential does.
            return STATE_PROVIDERS_VERIFIED;
        }
        if (!isLaterRunSubmit(previousState)
                || SpeechRegistry.LINK_SPEECH.equals(linkName)) {
            // The speech role's walk leaves the roles run and returns to it: the run is not over.
            if (STATE_SETTINGS_CHOOSE.equals(scenarioNext)) {
                // A state before the run's own, as its consent, was left for the settings: the run from
                // the result is over, and the next one opened there is the settings' own.
                onboardingChangeFromResult = false;
            }
            return scenarioNext;
        }
        if (previousState.equals(scenarioNext)) {
            // A step that stays in the later run's own state, as Look again does, ends nothing.
            return scenarioNext;
        }
        var fromResult = onboardingChangeFromResult;
        onboardingChangeFromResult = false;
        // `step_out` is the later run's way out: the catalogue sends it to the settings.
        return fromResult && !LINK_STEP_OUT.equals(linkName) ? "auto.result" : scenarioNext;
    }

    /**
     * The state the choice of the providers leads to. The scenario sends {@code providers.select} to
     * the state that asks for a missing token. A step that names its providers and chose none whose
     * token is missing has nothing to ask for: it takes that state's own exit. A step without the
     * list keeps the scenario's way.
     *
     * @param previousState the state the step left, may be {@code null}
     * @param linkName      the link the step took, may be {@code null}
     * @param body          the step's request body
     * @param scenarioNext  the state the scenario's link names
     * @return the state to enter
     */
    private String pastTokenState(@Nullable String previousState, @Nullable String linkName,
            Map<String, Object> body, String scenarioNext) {
        if (!STATE_PROVIDERS_SELECT.equals(previousState) || !LINK_SET.equals(linkName)
                || !STATE_PROVIDERS_CREDENTIALS.equals(scenarioNext)
                || !(body.get(KEY_PROVIDERS) instanceof List<?> chosen)) {
            return scenarioNext;
        }
        var facts = stateFacts(previousState);
        if (facts == null || !(facts.get(KEY_PROVIDERS) instanceof List<?> offered)) {
            return scenarioNext;
        }
        var chosenIds = new HashSet<String>();
        for (var entry : chosen) {
            var id = entry instanceof Map<?, ?> row ? row.get(KEY_PROVIDER) : entry;
            if (id instanceof String text) {
                chosenIds.add(text);
            }
        }
        for (var entry : offered) {
            if (entry instanceof Map<?, ?> row && Boolean.FALSE.equals(row.get(KEY_TOKEN_STORED))
                    && chosenIds.contains(String.valueOf(row.get(KEY_PROVIDER)))) {
                return scenarioNext;
            }
        }
        var exit = tokenStateExit(scenarioNext);
        return exit != null ? exit : scenarioNext;
    }

    /**
     * @param tokenState a state that asks for a provider's token
     * @return the state its storing link leads to, or {@code null} when it has none
     */
    private @Nullable String tokenStateExit(String tokenState) {
        var state = currentScenario.get().state(tokenState);
        if (state == null) {
            return null;
        }
        for (var link : state.links().entrySet()) {
            if (link.getKey().startsWith(LINK_SET)) {
                return link.getValue().next();
            }
        }
        return null;
    }

    /**
     * A token stored through the credential route ends the state that asks for it: the state leaves
     * by its storing link, so a client that reads the state again finds the next one. The terminal's
     * {@code credentials set} is the way a browser of the network gets a token to the machine.
     *
     * @param key the key the credential was stored under
     */
    private void leaveTokenStateFor(String key) {
        synchronized (this) {
            var stateId = currentStateId.get();
            if (!STATE_PROVIDERS_CREDENTIALS.equals(stateId)) {
                return;
            }
            var facts = stateFacts(stateId);
            if (facts == null || !key.equals(facts.get(KEY_PROVIDER_ID))) {
                return;
            }
            var exit = tokenStateExit(stateId);
            if (exit != null) {
                transitionTo(exit);
            }
        }
    }

    /**
     * Records the interface and model language the operator chose at the language step (UC-ONB-3).
     * The first run names the fields {@code language_interface}/{@code language_model}. A later run
     * records only through {@code set}, under the names its link declares and its state serves the
     * recorded languages by, {@code interface}/{@code model}: both clients send those, and a body in
     * the first run's spelling records nothing there.
     *
     * @param body          the step's request body
     * @param previousState the state the step left
     * @param linkName      the link the step took
     */
    private void recordInterfaceLanguage(Map<String, Object> body, String previousState,
            @Nullable String linkName) {
        var reconfigure = STATE_LANGUAGE_LATER.equals(previousState);
        if (reconfigure && !LINK_SET.equals(linkName)) {
            return;
        }
        var chosenInterface = JsonTree.string(body, reconfigure ? KEY_INTERFACE : KEY_LANGUAGE_INTERFACE);
        var chosenModel = JsonTree.string(body, reconfigure ? KEY_MODEL : KEY_LANGUAGE_MODEL);
        // The language values are part of the settings snapshot: a change moves its revision, so a
        // stale settings write is refused with 409 as any other stale write.
        synchronized (onboardingLock) {
            var applied = false;
            if (isSupportedLanguage(chosenInterface)
                    && !Objects.requireNonNull(chosenInterface).equals(machineLanguageInterface)) {
                machineLanguageInterface = Objects.requireNonNull(chosenInterface);
                applied = true;
            }
            String nextModel;
            if (choiceSame(chosenModel)) {
                // `same` is recorded as chosen, so the model language follows a later change of the
                // interface language.
                nextModel = LANGUAGE_CODE_SAME;
            } else {
                nextModel = isLanguageTag(chosenModel) ? chosenModel : null;
            }
            if (nextModel != null && !nextModel.equals(machineLanguageModel)) {
                machineLanguageModel = nextModel;
                applied = true;
            }
            if (applied) {
                machineSettingsRevision++;
            }
        }
    }

    /**
     * @param code a model-language choice
     * @return {@code true} for the choice that follows the interface language
     */
    private static boolean choiceSame(@Nullable String code) {
        return LANGUAGE_CODE_SAME.equals(code);
    }

    /**
     * Records the harnesses a harness step chose and the default among them, so a Change is written
     * rather than answered with a state transition alone, and the config read serves it back.
     *
     * @param body the step's request body: {@code harnesses} and the {@code default} among them
     */
    private void recordHarnessChoice(Map<String, Object> body) {
        var chosen = new LinkedHashSet<String>();
        if (body.get(KEY_CHOSEN_HARNESSES) instanceof List<?> ids) {
            for (var id : ids) {
                if (id instanceof String text && !text.isBlank()) {
                    chosen.add(text);
                }
            }
        }
        var selected = JsonTree.string(body, KEY_DEFAULT_HARNESS);
        synchronized (onboardingLock) {
            if (!chosen.isEmpty()) {
                machineHarnesses.clear();
                machineHarnesses.addAll(chosen);
            }
            if (selected != null && !selected.isBlank()) {
                machineHarnessDefault = selected;
            }
        }
    }

    /**
     * Records what the step's state keeps through the client's step route: an aspect's own answer, or
     * the harness choice, which the web client posts here rather than at the link's own href. A step
     * that changes nothing records nothing.
     *
     * @param state    the state the step leaves, or {@code null} when it names none
     * @param linkName the link the step took
     * @param body     the step's request body
     */
    private void recordStepAnswer(@Nullable String state, @Nullable String linkName,
            Map<String, Object> body, String channel) {
        if (state == null) {
            return;
        }
        recordStepEffects(state, linkName, body, channel);
        if (isLaterRunSubmit(state) || state.startsWith(STATE_VERIFY_PROVIDERS)) {
            recordAspectAnswer(state, linkName, body, channel);
        }
        if (state.startsWith("harness.") && ("choose".equals(linkName) || LINK_SET.equals(linkName))) {
            recordHarnessChoice(body);
        }
    }

    /**
     * Records what a step leaves behind, whichever address the client took its link at: the roles, the
     * consents to remember, the credential a check is asked for, and the store a confirmed move goes to.
     *
     * @param state    the state the step leaves
     * @param linkName the link the step took
     * @param body     the step's request body
     * @param channel  the channel of the client that took the step
     */
    private void recordStepEffects(String state, @Nullable String linkName, Map<String, Object> body,
            String channel) {
        if (RoleAnswers.records(state, linkName)) {
            roleAnswers.keep(stateFacts(state), body);
        }
        // A state that asks several consents names the ones to remember by their kind.
        if (body.get(KEY_REMEMBER) instanceof List<?> kinds && !LINK_STEP_OUT.equals(linkName)
                && !"no".equals(linkName)) {
            Arrays.stream(ConsentKind.values()).filter(kind -> kinds.contains(kind.wireValue()))
                    .forEach(kind -> rememberConsent(kind, null, channel));
        }
        if (STATE_SETTINGS_CHOOSE.equals(state) && LINK_VERIFY_PROVIDERS.equals(linkName)) {
            verifiedCredential = JsonTree.string(body, "key");
        }
        if (STATE_STORE_CONFIRM_MOVE.equals(state) && "move".equals(linkName)) {
            machineCredentialStore = storeMoveTo;
        }
    }

    /**
     * Records what a later run submitted at its own state: a plan default, the credential store, the
     * providers and their check, or the models. A run that leaves through {@code step_out}
     * recorded nothing, so it changes nothing.
     *
     * @param state    the reconfigure state the step left
     * @param linkName the link the step took
     * @param body     the step's request body
     * @param channel  the channel of the client that took the step
     */
    private void recordAspectAnswer(String state, @Nullable String linkName, Map<String, Object> body,
            String channel) {
        if (state.startsWith(STATE_VERIFY_PROVIDERS)) {
            if ("yes".equals(linkName) || LINK_SET.equals(linkName) || linkName == null) {
                recordProviderCheck(verifiedCredential);
            }
            return;
        }
        if (!LINK_SET.equals(linkName)) {
            return;
        }
        if (STATE_DEFAULTS_REVIEW_LATER.equals(state)) {
            recordPlanDefaults(body);
            return;
        }
        if (STATE_STORE_CHOOSE_LATER.equals(state)) {
            recordStoreChoice(body);
            return;
        }
        if (STATE_PROVIDERS_LATER.equals(state)) {
            recordProviders(body, state, channel);
            if (Boolean.parseBoolean(JsonTree.string(body, KEY_VERIFY))) {
                recordProviderCheck(null);
            }
            verifiedCredential = null;
            return;
        }
        if (STATE_MODELS_LATER.equals(state)) {
            var declared = stateFacts(state);
            recordedChoices.recordModels(body, declared == null ? Map.of() : declared);
        }
    }

    /**
     * Notes the store a later run chose, which is recorded once the move of the tokens is confirmed.
     *
     * @param body the step's request body
     */
    private void recordStoreChoice(Map<String, Object> body) {
        var store = JsonTree.string(body, KEY_CURRENT);
        storeMoveFrom = machineCredentialStore;
        storeMoveTo = store != null && !store.isBlank() ? store : machineCredentialStore;
        if (onboardingChangeFromResult) {
            // Before the setup is accepted no token lies anywhere: the choice alone is recorded.
            machineCredentialStore = storeMoveTo;
        }
    }

    /**
     * Records the providers a later run chose: the list both clients send ({@code providers}), whose
     * entries are ids or rows that name one ({@code provider}) with its variant. A body without the
     * list keeps what is recorded. The providers are an aspect of the settings snapshot: a list
     * that differs from the recorded one moves its revision, as a recorded language does, so a
     * stale settings write is refused with 409, and is announced as a changed setting of the machine,
     * so a settings view open in another client reads the aspect again.
     *
     * @param body    the step's request body
     * @param state   the reconfigure state the step left
     * @param channel the channel of the client that took the step
     */
    private void recordProviders(Map<String, Object> body, String state, String channel) {
        if (!(body.get(KEY_PROVIDERS) instanceof List<?> chosen)) {
            return;
        }
        var facts = stateFacts(state);
        var rows = facts == null ? null : facts.get(KEY_PROVIDERS);
        var recorded = new ArrayList<ProviderChoice>();
        for (var entry : chosen) {
            // An entry is the provider's id, or its row with the variant chosen for it, as in the first run.
            var named = entry instanceof Map<?, ?> row ? row.get(KEY_PROVIDER) : entry;
            var declared = entry instanceof Map<?, ?> row && row.get(KEY_VARIANT) instanceof String variant
                    ? variant : null;
            if (named instanceof String id && !id.isBlank()
                    && recorded.stream().noneMatch(choice -> choice.provider().equals(id))) {
                recorded.add(new ProviderChoice(id,
                        resolvedProviderVariant(rows, id, declared)));
            }
        }
        var snapshot = List.copyOf(recorded);
        synchronized (onboardingLock) {
            var changed = !snapshot.equals(machineProviders);
            // The first list a later run records replaces the scenario's picture, also where it names
            // the providers that picture draws as used: the aspect reads otherwise from then on.
            if (changed || !machineProvidersChosen) {
                machineProviders = snapshot;
                machineProvidersChosen = true;
                machineSettingsRevision++;
                broadcastMachineSetting(KEY_PROVIDERS, channel);
            }
            // A provider keeps its verification while it is used in the variant that was checked.
            machineVerifiedProviders.retainAll(snapshot);
        }
    }

    /**
     * @param rows     the provider rows of the state, or {@code null}
     * @param id       the provider's id
     * @param declared the variant the client named, or {@code null}
     * @return the variant to record: the declared one, else the row's proposed or only one
     */
    private static @Nullable String resolvedProviderVariant(@Nullable Object rows, String id,
            @Nullable String declared) {
        if (declared != null && !declared.isBlank()) {
            return declared.strip();
        }
        if (!(rows instanceof List<?> list)) {
            return null;
        }
        for (var entry : list) {
            if (entry instanceof Map<?, ?> row && id.equals(row.get(KEY_PROVIDER))) {
                return offeredProviderVariant(row);
            }
        }
        return null;
    }

    /**
     * @param row a provider row of the state
     * @return the row's proposed variant or its only one, or {@code null} where it names none
     */
    private static @Nullable String offeredProviderVariant(Map<?, ?> row) {
        if (row.get(KEY_VARIANT) instanceof String proposed && !proposed.isBlank()) {
            return proposed.strip();
        }
        if (row.get("variants") instanceof List<?> variants && variants.size() == 1
                && variants.getFirst() instanceof String only && !only.isBlank()) {
            return only.strip();
        }
        return null;
    }

    /**
     * @param providers the recorded providers
     * @return their ids, in their order
     */
    private static List<String> providerIdsOf(List<ProviderChoice> providers) {
        return providers.stream().map(ProviderChoice::provider).toList();
    }

    /**
     * A later run of the providers proposes the providers and variants the machine uses.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    private void proposeRecordedProviders(@Nullable String stateId, Map<Object, Object> representation) {
        if (!STATE_PROVIDERS_LATER.equals(stateId)) {
            return;
        }
        var facts = new LinkedHashMap<String, Object>();
        var declared = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (declared != null) {
            facts.putAll(declared);
        }
        synchronized (onboardingLock) {
            facts.put("use", String.join(",", providerIdsOf(machineProviders)));
            if (facts.get(KEY_PROVIDERS) instanceof List<?> rows) {
                var updated = new ArrayList<Map<String, Object>>();
                for (var entry : rows) {
                    if (!(entry instanceof Map<?, ?> row)) {
                        continue;
                    }
                    var copy = new LinkedHashMap<String, Object>();
                    row.forEach((key, value) -> copy.put(String.valueOf(key), value));
                    var id = JsonTree.string(copy, KEY_PROVIDER);
                    var recorded = machineProviders.stream()
                            .filter(choice -> choice.provider().equals(id))
                            .findFirst();
                    if (recorded.isPresent() && recorded.get().variant() != null) {
                        copy.put(KEY_VARIANT, recorded.get().variant());
                    }
                    updated.add(copy);
                }
                facts.put(KEY_PROVIDERS, updated);
            }
        }
        representation.put(OperatorStateResource.FIELD_FACTS, facts);
    }

    /**
     * A later run of the store proposes the recorded store, and its move names the store the tokens
     * leave, the one they go to, and how many there are.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    private void completeStoreFacts(@Nullable String stateId, Map<Object, Object> representation) {
        if (STATE_STORE_CONFIRM_MOVE.equals(stateId)) {
            completeFacts(representation, Map.of("from", storeMoveFrom, "to", storeMoveTo,
                    KEY_COUNT, machineCredentials.size()));
        } else if (STATE_STORE_MOVE.equals(stateId)) {
            completeFacts(representation, Map.of("from", storeMoveFrom, "to", storeMoveTo));
        } else if (STATE_STORE_RECORD.equals(stateId)) {
            completeFacts(representation, Map.of("recorded", Map.of("store",
                    STORE_OS.equals(machineCredentialStore) ? STORE_NAME_KEYCHAIN : STORE_NAME_FILES)));
        }
    }

    /**
     * A check answers with a row for each provider it asked, with when it ran and how long the token holds.
     * One asked for one credential names that credential and its provider, instead of the one the scenario
     * declares.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    private void completeProviderCheck(@Nullable String stateId, Map<Object, Object> representation) {
        if (!(STATE_VERIFY_PROVIDERS.equals(stateId) || STATE_PROVIDERS_VERIFIED.equals(stateId))) {
            return;
        }
        var key = verifiedCredential;
        var chosen = chosenProviderVariants();
        var added = new LinkedHashMap<String, Object>();
        if (key != null) {
            added.put("key", key);
        }
        var rows = ProviderCheckAnswers.providers(
                JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS)), key, machineCredentials, chosen);
        if (!rows.isEmpty() || key == null && chosen != null) {
            added.put(KEY_PROVIDERS, rows);
        } else if (key != null) {
            added.put(KEY_PROVIDERS, List.of(Map.of(KEY_PROVIDER, key, KEY_READY, true)));
        }
        if (key != null && !CONST_GITHUB.equals(key)) {
            // The plan that waits in the scenario waits for the token of github.
            added.put(KEY_PLANS, "");
        }
        completeFacts(representation, added);
    }

    /** The providers a later run recorded, each with its variant; {@code null} before one recorded them. */
    private @Nullable Map<String, String> chosenProviderVariants() {
        synchronized (onboardingLock) {
            if (!machineProvidersChosen) {
                return null;
            }
            var chosen = new LinkedHashMap<String, String>();
            machineProviders.forEach(choice -> chosen.put(choice.provider(), Objects.requireNonNullElse(choice.variant(), "")));
            return chosen;
        }
    }

    /**
     * The one place that puts what the machine recorded into a state, so that the step route, the state
     * route and a link's own address serve the same.
     *
     * @param stateId  the state that is served
     * @param declared the representation the scenario declares for it
     * @return the representation to serve
     */
    private Map<Object, Object> representedNow(@Nullable String stateId, Map<?, ?> declared) {
        var representation = speechRegistry.represent(stateId, declared);
        proposeRecordedLanguage(stateId, representation);
        proposeRecordedHarnesses(stateId, representation);
        proposeRecordedProviders(stateId, representation);
        proposeRecordedDefaults(stateId, representation);
        proposeRecordedChoices(stateId, representation);
        roleAnswers.represent(stateId, representation);
        proposeRecordedStore(stateId, representation);
        completeStoreFacts(stateId, representation);
        completeProviderCheck(stateId, representation);
        return representation;
    }

    private static void completeFacts(Map<Object, Object> representation, Map<String, Object> added) {
        var facts = new LinkedHashMap<String, Object>();
        var declared = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (declared != null) {
            facts.putAll(declared);
        }
        facts.putAll(added);
        representation.put(OperatorStateResource.FIELD_FACTS, facts);
    }

    /**
     * The state a later run of the store leads to: another store is recorded only after its move was
     * confirmed and made, and the store the machine keeps already is recorded again and moves nothing
     * (State Catalogue, {@code store.check}).
     *
     * @param previousState the state the step left, may be {@code null}
     * @param linkName      the link the step took, may be {@code null}
     * @param scenarioNext  the state the scenario's link names
     * @return the state to enter
     */
    private String storeMoveTarget(@Nullable String previousState, @Nullable String linkName,
            String scenarioNext) {
        if (!STATE_STORE_CHOOSE_LATER.equals(previousState) || !LINK_SET.equals(linkName)
                || !storeMoveTo.equals(machineCredentialStore)) {
            return scenarioNext;
        }
        return onboardingChangeFromResult ? STATE_SETTINGS_CHOOSE : STATE_STORE_RECORD;
    }

    /**
     * Records the plan defaults a later run submitted.
     *
     * The three required lines keep what is stored when the body omits them. The posture is the
     * later run's own line: an absent key keeps what is stored, and a null clears it, which is what
     * *Not set* sends.
     *
     * @param body the step's request body
     */
    private void recordPlanDefaults(Map<String, Object> body) {
        machineDefaultsChosen = true;
        for (var key : List.of(KEY_LANDING, KEY_METHOD, KEY_ASKING)) {
            var chosen = JsonTree.string(body, key);
            if (chosen != null && !chosen.isBlank()) {
                machinePlanDefaults.put(key, chosen);
            }
        }
        if (!body.containsKey(KEY_POSTURE)) {
            return;
        }
        var posture = JsonTree.string(body, KEY_POSTURE);
        if (posture == null || posture.isBlank()) {
            machinePlanDefaults.remove(KEY_POSTURE);
        } else {
            machinePlanDefaults.put(KEY_POSTURE, posture);
        }
    }

    /**
     * Records the outcome of a check for each provider it covers: what the result it ends in
     * ({@code providers.verified}) shows, so that the record never contradicts the answer.
     *
     * @param credential the credential the check was asked for, or {@code null} for every provider
     */
    private void recordProviderCheck(@Nullable String credential) {
        synchronized (onboardingLock) {
            // Where the scenario has no row for a provider, the result shows it as ready in the check of one
            // credential other than GitHub's and in that of the recorded choice (completeProviderCheck); a
            // declared row says itself how the check ended.
            var readyWithoutRow = credential == null ? machineProvidersChosen : !CONST_GITHUB.equals(credential);
            for (var choice : machineProviders) {
                if (credential != null && !credential.equals(choice.provider())) {
                    continue;
                }
                if (readyWithoutRow && !declaresProvider(choice.provider())
                        || providerCheckSucceeds(choice.provider())) {
                    machineVerifiedProviders.add(choice);
                } else {
                    machineVerifiedProviders.remove(choice);
                }
            }
        }
    }

    /**
     * @param provider the provider that was checked
     * @return whether the scenario declares the provider ready, so a verify that found it not ready
     *         records the failure instead of trusting the request's flag
     */
    private boolean providerCheckSucceeds(String provider) {
        var facts = stateFacts(STATE_PROVIDERS_VERIFIED);
        if (facts != null) {
            var providers = facts.get(KEY_PROVIDERS);
            if (providers instanceof List<?> list) {
                // An explicit list is the scenario's whole answer, an empty one included.
                return isListedReady(list, provider);
            }
            if (facts.containsKey(KEY_READY)) {
                return isReady(facts.get(KEY_READY));
            }
        }
        return isStatusProviderReady();
    }

    private boolean declaresProvider(String provider) {
        var facts = stateFacts(STATE_PROVIDERS_VERIFIED);
        return facts != null && facts.get(KEY_PROVIDERS) instanceof List<?> list && list.stream()
                .anyMatch(item -> item instanceof Map<?, ?> row && provider.equals(row.get(KEY_PROVIDER)));
    }

    private static boolean isListedReady(List<?> list, String provider) {
        for (var item : list) {
            if (item instanceof Map<?, ?> m && provider.equals(m.get(KEY_PROVIDER)) && isReady(m.get(KEY_READY))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isReady(@Nullable Object r) {
        return Boolean.TRUE.equals(r) || "true".equalsIgnoreCase(String.valueOf(r));
    }

    private boolean isStatusProviderReady() {
        var route = currentScenario.get().route("GET", PATH_STATUS);
        if (route == null || !(route.representation() instanceof Map<?, ?> map)) {
            return false;
        }
        return isReady(map.get("providers_ready"));
    }

    /**
     * @param code a language code
     * @return {@code true} for a code the machine can record
     */
    /** Models write in any language, as {@code es-419}; only the interface has the languages of the catalogue. */
    private static boolean isLanguageTag(@Nullable String code) {
        return code != null && LANGUAGE_TAG.matcher(code).matches();
    }

    private static boolean isSupportedLanguage(@Nullable String code) {
        return LANGUAGE_CODE_GERMAN.equals(code) || LANGUAGE_CODE_ENGLISH.equals(code);
    }

    private static Map.Entry<String, LinkDefinition> chooseLink(StateDefinition state, @Nullable String linkName) {
        if (linkName != null) {
            for (var entry : state.links().entrySet()) {
                if (entry.getKey().equals(linkName)) {
                    return entry;
                }
            }
        }
        return state.links().entrySet().iterator().next();
    }

    private void handleOnboardingAuto(MockHttpResponse response) throws IOException {
        onboardingAuto = true;
        synchronized (this) {
            if (currentScenario.get().states().containsKey("auto.consent")) {
                transitionTo("auto.consent");
            }
        }
        handleOnboardingState(response);
    }

    private boolean handleConfigRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        return configRoutes.handle(request, response, machineConfigValues(), planProjects(),
                change -> broadcastEvent(SETTINGS_CHANGED, Map.of(
                        KEY_LEVEL, change.level().wire(),
                        "keys", List.of(change.key()),
                        KEY_REVISION, change.revision(),
                        KEY_CHANNEL, channelOf(isWeb))));
    }

    private boolean handleConfigCheckRoute(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!"POST".equals(request.method()) || !MockConfigRoutes.CHECK_PATH.equals(request.path())) {
            return false;
        }
        var route = activeRoute("POST", request.path());
        if (route == null) {
            return false;
        }
        if (!MockConfigRoutes.validateCheck(request, response)) {
            return true;
        }
        handleRouteWithDynamicStatus(route, request.path(), response);
        return true;
    }

    /**
     * @return the project each plan of the scenario belongs to, by plan id, so a plan-only
     *         configuration read inherits that project's values
     */
    private Map<String, String> planProjects() {
        var projects = new LinkedHashMap<String, String>();
        var route = currentScenario.get().route("GET", PATH_PLANS);
        if (route == null || !(route.representation() instanceof Map<?, ?> map)
                || !(map.get(KEY_PLANS) instanceof List<?> plans)) {
            return projects;
        }
        for (var item : plans) {
            var plan = JsonTree.asObject(item);
            if (plan == null) {
                continue;
            }
            var id = JsonTree.string(plan, "id");
            var project = JsonTree.string(plan, KEY_PROJECT);
            if (id != null && project != null) {
                projects.put(id, project);
            }
        }
        return projects;
    }

    /**
     * @return the machine's own configuration values, by effective key ({@code GET /api/v1/config})
     */
    private Map<String, Object> machineConfigValues() {
        var values = new LinkedHashMap<String, Object>();
        values.put("web.lan_port", lanListenerPort);
        values.put(SpeechRole.CONFIG_KEY_METHODS,
                speechRegistry.role().allowed().stream().map(SpeechMethod::wireValue).toList());
        synchronized (onboardingLock) {
            values.put("language.interface", machineLanguageInterface);
            values.put("language.model", machineLanguageModel);
            values.put("sources.documents_mode", machineDocumentsMode);
            machinePlanDefaults.forEach((key, value) -> values.put("plan_defaults." + key, value));
            cleanupDurations.get().toMap().forEach((key, value) -> values.put("cleanup." + key, value));
            values.put("harness.default", machineHarnessDefault != null ? machineHarnessDefault : CONST_CLAUDE);
            if (!machineHarnesses.isEmpty()) {
                values.put("harness.enrolled", String.join(", ", machineHarnesses));
            }
            values.put("models.allowed", String.valueOf(recordedChoices.countModels(4)));
            values.put("roles.assigned", "31");
            values.put("credentials.store", machineCredentialStore);
            values.put("providers.enabled", machineProviders.stream()
                    .map(choice -> machineVerifiedProviders.contains(choice)
                            ? choice.provider() + " (verified)" : choice.provider())
                    .collect(Collectors.joining(", ")));
        }
        return values;
    }

    private boolean handleMachineSettingsRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        if (METHOD_DELETE.equals(request.method()) && request.path().startsWith(PATH_CONSENTS_SLASH)) {
            handleWithdrawConsent(request, response, isWeb);
            return true;
        }
        if (!"/api/v1/machine/settings".equals(request.path())) {
            return false;
        }
        if ("GET".equals(request.method())) {
            response.json(200, buildMachineSettings());
            return true;
        }
        if ("PUT".equals(request.method()) || METHOD_POST.equals(request.method())) {
            handleUpdateMachineSettings(request, response, isWeb);
            return true;
        }
        return false;
    }

    /**
     * Withdraws one remembered consent ({@code DELETE /api/v1/machine/consents/{consent_id}}): the
     * record of that id and no other of its kind, so the same kind remembered for another project
     * stays. The withdrawal moves the settings' revision and is announced as a changed setting of the
     * machine; an id no record carries is refused with {@code target_not_found}, and so is an address
     * that is no valid encoding of an id.
     *
     * @param request  the request
     * @param response the response
     * @param isWeb    whether the request came over the web listener
     * @throws IOException on I/O error
     */
    private void handleWithdrawConsent(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var consentId = decodedSegment(request.path().substring(PATH_CONSENTS_SLASH.length()));
        if (consentId == null) {
            response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND,
                    KEY_MESSAGE, "Consent not found: the address is no valid encoding of an id"));
            return;
        }
        synchronized (onboardingLock) {
            var withdrawn = machineRememberedConsents.stream()
                    .filter(consent -> consentId.equals(consent.get(KEY_CONSENT_ID)))
                    .findFirst();
            if (withdrawn.isEmpty()) {
                response.json(404, Map.of(KEY_ERROR, ERR_TARGET_NOT_FOUND,
                        KEY_MESSAGE, "Consent not found: " + consentId));
                return;
            }
            machineRememberedConsents.remove(withdrawn.get());
            machineSettingsRevision++;
            broadcastMachineSetting(CONSENT_PREFIX + withdrawn.get().get(KEY_KIND), channelOf(isWeb));
            response.json(200, Map.of(KEY_STATUS, OUTCOME_WITHDRAWN, KEY_CONSENT_ID, consentId));
        }
    }

    private Map<String, Object> buildMachineSettings() {
        synchronized (onboardingLock) {
            var body = new LinkedHashMap<String, Object>();
            body.put(KEY_REVISION, machineSettingsRevision);
            body.put(KEY_ASPECTS, resolveAspects());
            body.put(KEY_LANGUAGE_INTERFACE, machineLanguageInterface);
            body.put(KEY_LANGUAGE_MODEL, machineLanguageModel);
            body.put(KEY_DOCUMENTS_MODE, machineDocumentsMode);
            body.put(KEY_CLEANUP_DURATIONS, cleanupDurations.get().toMap());
            body.put(KEY_PLAN_DEFAULTS, machinePlanDefaults);
            body.put(FIXTURE_CONSENTS, machineRememberedConsents);
            body.put("credentials", machineCredentials);
            return body;
        }
    }

    private List<?> resolveAspects() {
        var runtime = stateRuntimeFixture(fixtureStateId.get());
        if (runtime != null && runtime.get(KEY_ASPECTS) instanceof List<?> list) {
            var customAspects = new ArrayList<Map<String, Object>>();
            for (var item : list) {
                if (item instanceof Map<?, ?> map) {
                    var m = new LinkedHashMap<String, Object>();
                    map.forEach((k, v) -> m.put(String.valueOf(k), v));
                    customAspects.add(m);
                }
            }
            return customAspects;
        }
        return List.of(
                aspectSummary(OnboardingAspect.LANGUAGE, languageSummary(), machineLanguageInterface),
                withValues(aspectSummary(OnboardingAspect.HARNESSES,
                        "Claude Code 2.4.1 (default), OpenCode 1.9.0", CONST_CLAUDE),
                        Map.of(KEY_CHOSEN_HARNESSES, List.of(harnessValue("Claude Code", "2.4.1", true),
                                harnessValue("OpenCode", "1.9.0", false)))),
                modelsAspect(),
                withActs(withValues(aspectSummary(OnboardingAspect.ROLES, "31 roles", "31"),
                        Map.of("role_count", 31)), rolesActs()),
                withValues(aspectSummary(OnboardingAspect.CREDENTIALS, STORE_NAME_KEYCHAIN, machineCredentialStore),
                        Map.of("store_name", STORE_NAME_KEYCHAIN)),
                providersAspect(),
                aspectSummary(OnboardingAspect.PLANS, "Pull Request \u00b7 Test first \u00b7 key points",
                        String.valueOf(machinePlanDefaults.get(KEY_LANDING))));
    }

    private Map<String, Object> modelsAspect() {
        var models = recordedChoices.countModels(4);
        return withValues(aspectSummary(OnboardingAspect.MODELS, modelsSummary(), String.valueOf(models)),
                Map.of("model_count", models, "harness_count", recordedChoices.countHarnesses(2)));
    }

    private String modelsSummary() {
        var models = recordedChoices.countModels(4);
        var harnesses = recordedChoices.countHarnesses(2);
        return models + (models == 1 ? " model on " : " models on ")
                + harnesses + (harnesses == 1 ? " harness" : " harnesses");
    }

    /**
     * @return the providers aspect of the settings: the scenario's picture until a later run chose the
     *         providers, then the ones it recorded
     */
    private Map<String, Object> providersAspect() {
        List<ProviderChoice> recorded;
        boolean chosen;
        synchronized (onboardingLock) {
            recorded = machineProviders;
            chosen = machineProvidersChosen;
        }
        if (!chosen) {
            return withValues(aspectSummary(OnboardingAspect.PROVIDERS, "GitHub (gh); SonarCloud not available",
                    CONST_GITHUB),
                    Map.of(KEY_PROVIDERS, List.of(providerValue(CONST_GITHUB, PROVIDER_NAME_GITHUB, "gh", true),
                            providerValue(CONST_SONAR, PROVIDER_NAME_SONAR, null, false))));
        }
        var rows = new ArrayList<Map<String, Object>>();
        var names = new ArrayList<String>();
        for (var choice : recorded) {
            var id = choice.provider();
            var name = providerName(id);
            names.add(name);
            rows.add(providerValue(id, name, choice.variant(), true));
        }
        return withValues(aspectSummary(OnboardingAspect.PROVIDERS, String.join("; ", names),
                String.join(",", providerIdsOf(recorded))), Map.of(KEY_PROVIDERS, rows));
    }

    /**
     * @param id a provider's id
     * @return the name the settings show for it, the id itself for one the mock does not know
     */
    private static String providerName(String id) {
        return switch (id) {
            case CONST_GITHUB -> PROVIDER_NAME_GITHUB;
            case CONST_SONAR -> PROVIDER_NAME_SONAR;
            case "gitlab" -> "GitLab";
            default -> id;
        };
    }

    /** @return the language aspect's summary, as the recorded choice reads */
    private String languageSummary() {
        var model = choiceSame(machineLanguageModel) ? machineLanguageInterface : machineLanguageModel;
        return languageName(machineLanguageInterface) + ", models " + languageName(model);
    }

    /**
     * @param code an interface language code
     * @return the language's own name
     */
    private static String languageName(String code) {
        return switch (code) {
            case LANGUAGE_CODE_GERMAN -> "Deutsch";
            case LANGUAGE_CODE_ENGLISH -> "English";
            default -> code;
        };
    }

    /**
     * @param aspect an aspect's summary
     * @param values the figures and names the summary's sentence was made of
     * @return the summary with its values, from which a client writes the sentence in its own language
     */
    private static Map<String, Object> withValues(Map<String, Object> aspect, Map<String, Object> values) {
        aspect.put(KEY_ASPECT_VALUES, values);
        return aspect;
    }

    /**
     * @param aspect an aspect's summary
     * @param acts   the acts beyond the aspect's later run the runtime offers on it, by the name of
     *               their link ({@code reconfigure:<act>})
     * @return the summary with its acts, or as it is where there are none
     */
    private static Map<String, Object> withActs(Map<String, Object> aspect, List<String> acts) {
        if (!acts.isEmpty()) {
            aspect.put(KEY_ASPECT_ACTS, acts);
        }
        return aspect;
    }

    /**
     * The record says what the settings' own state offers, so a client that rests in another state
     * knows the act without stepping the runtime.
     *
     * @return {@code steward} where the settings' own state offers the steward's link, else nothing
     */
    private List<String> rolesActs() {
        var scenario = currentScenario.get();
        var settings = scenario == null ? null : scenario.state(STATE_SETTINGS_CHOOSE);
        return settings != null && settings.links().containsKey(LINK_RECONFIGURE_STEWARD)
                ? List.of(ACT_STEWARD)
                : List.of();
    }

    private static Map<String, Object> harnessValue(String name, String version, boolean isDefault) {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_VALUE_NAME, name);
        map.put(FIELD_VERSION, version);
        map.put(KEY_DEFAULT_HARNESS, isDefault);
        return map;
    }

    private static Map<String, Object> providerValue(String provider, String name, @Nullable String variant,
            boolean available) {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_PROVIDER, provider);
        map.put(KEY_VALUE_NAME, name);
        if (variant != null) {
            map.put(KEY_VARIANT, variant);
        }
        map.put("available", available);
        return map;
    }

    private static Map<String, Object> aspectSummary(OnboardingAspect aspect, String summary, String current) {
        var map = new LinkedHashMap<String, Object>();
        map.put("aspect", aspect.wireValue());
        map.put("step", aspect.step());
        map.put(FIXTURE_SUMMARY, summary);
        map.put(KEY_CURRENT, current);
        return map;
    }

    private void handleUpdateMachineSettings(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var update = MachineSettingsUpdateRequest.fromMap(readBodyMap(request));
        // Read before the lock of the settings: the label of the paired device has a lock of its own.
        var grantedBy = consentChannel(isWeb);
        synchronized (onboardingLock) {
            if (update.revision() != machineSettingsRevision) {
                response.json(409, MachineSettingsUpdateResult.conflict(
                        machineSettingsRevision, currentMachineValue(update.key())).toMap());
                return;
            }
            if (!applyMachineSetting(update.key(), update.value(), grantedBy)) {
                // A value the setting cannot read is refused, so a caller never sees "saved" for a
                // record none of whose figures took effect.
                response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                        KEY_MESSAGE, "The value is not readable for " + update.key()));
                return;
            }
            machineSettingsRevision++;
            broadcastMachineSetting(update.key(), channelOf(isWeb));
            response.json(200, MachineSettingsUpdateResult.applied(machineSettingsRevision).toMap());
        }
    }

    /**
     * @param key the setting key
     * @param value its new value, or {@code null} where the change carries none
     * @param channel the channel a consent the change grants is recorded with: the terminal, or the
     *                label of the paired device
     * @return whether the setting could read the value; a cleanup record that cannot be read is
     *     reported so the caller is not told it was saved
     */
    private boolean applyMachineSetting(String key, @Nullable String value, String channel) {
        if (KEY_DOCUMENTS_MODE.equals(key) && value != null) {
            applyDocumentsMode(value);
        } else if (KEY_LANGUAGE_INTERFACE.equals(key) && isSupportedLanguage(value)) {
            machineLanguageInterface = Objects.requireNonNull(value);
        } else if (KEY_LANGUAGE_MODEL.equals(key) && (isLanguageTag(value) || choiceSame(value))) {
            machineLanguageModel = Objects.requireNonNull(value);
        } else if (KEY_CLEANUP_DURATIONS.equals(key) && value != null) {
            return applyCleanupDurations(value);
        } else if (KEY_PLAN_DEFAULTS.equals(key) && value != null) {
            applyPlanDefaults(value);
        } else if (key.startsWith(CREDENTIAL_PREFIX)) {
            applyCredentialRotation(key, value);
        } else if (key.startsWith(CONSENT_PREFIX)) {
            applyConsentGrant(key, value, channel);
        }
        return true;
    }

    /**
     * Remembers the one consent a client grants as a setting: {@code consent:check_updates} with the
     * value {@code true}, as the terminal sends it after its own question. Every other kind is given
     * at the state that asks for it, so its key changes nothing here, and neither does another value:
     * a consent is withdrawn by its id only, never by this route.
     *
     * @param key     the setting key
     * @param value   the value sent with it
     * @param channel the channel the consent is recorded with, as every remembered consent names it:
     *                the terminal, or the label of the paired device
     */
    private void applyConsentGrant(String key, @Nullable String value, String channel) {
        var granted = ConsentKind.CHECK_UPDATES.wireValue();
        if (!granted.equals(key.substring(CONSENT_PREFIX.length())) || !Boolean.TRUE.toString().equals(value)) {
            return;
        }
        machineRememberedConsents.removeIf(consent -> granted.equals(consent.get(KEY_KIND)));
        machineRememberedConsents.add(rememberedConsent(granted, channel, Instant.now().toString()));
    }

    private void applyCredentialRotation(String key, @Nullable String value) {
        var credentialKey = key.substring(CREDENTIAL_PREFIX.length());
        for (var credential : machineCredentials) {
            if (credentialKey.equals(credential.get("key"))) {
                if (value != null && !value.isBlank()) {
                    credential.put("kind", value);
                }
                credential.remove(KEY_EXPIRES_IN_DAYS);
                credential.put(KEY_EXPIRED, false);
                credential.put("rotated", true);
                return;
            }
        }
    }

    private void applyDocumentsMode(String value) {
        if (DocumentsMode.COPY.wireValue().equals(value) || DocumentsMode.MOVE.wireValue().equals(value)
                || DocumentsMode.ASK.wireValue().equals(value)) {
            machineDocumentsMode = value;
        }
    }

    /**
     * @param value the cleanup durations a client sent, as a record or a bare number of days
     * @return whether the value could be read and applied; a value that cannot keeps the current
     *     durations and is reported back
     */
    private boolean applyCleanupDurations(String value) {
        var trimmed = value.trim();
        if (trimmed.startsWith("{")) {
            // The clients send the whole record, so the reminder interval travels with the days.
            try {
                var durations = CleanupDurations.fromJson(trimmed);
                if (!hasContractDurations(durations)) {
                    return false;
                }
                cleanupDurations.set(durations);
                return true;
            } catch (IOException _) {
                return false;
            }
        }
        try {
            int days = Integer.parseInt(trimmed);
            if (!hasContractDays(days)) {
                return false;
            }
            cleanupDurations.updateAndGet(
                    current -> new CleanupDurations(days, days, days, days, days, current.remindAfterDays()));
            return true;
        } catch (NumberFormatException _) {
            return false;
        }
    }

    /** The value a retention duration carries when nothing is ever removed. */
    private static final int NEVER = -1;

    /**
     * @param durations the record a client sent
     * @return whether every duration is one the contract allows, so a value below the minimum is
     *     refused instead of stored
     */
    private static boolean hasContractDurations(CleanupDurations durations) {
        return IntStream.of(durations.plansAfterDays(), durations.epicsAfterDays(), durations.logsAfterDays(),
                durations.reportsAfterDays(), durations.unenrolledAfterDays())
                .allMatch(MockRuntimeEngine::hasContractDays)
                && durations.remindAfterDays() >= CleanupDurations.MINIMUM_REMIND_DAYS;
    }

    /**
     * @param days a retention duration
     * @return whether it is the never marker or at least the minimum the design names
     */
    private static boolean hasContractDays(int days) {
        return days == NEVER || days >= CleanupDurations.MINIMUM_RETENTION_DAYS;
    }

    private void applyPlanDefaults(String value) {
        if (value.startsWith("landing.")) {
            machinePlanDefaults.put(KEY_LANDING, value);
        } else if (value.startsWith("method.")) {
            machinePlanDefaults.put(KEY_METHOD, value);
        } else if (value.startsWith("ask.")) {
            machinePlanDefaults.put(KEY_ASKING, value);
        } else if (value.startsWith("posture.")) {
            machinePlanDefaults.put(KEY_POSTURE, value.substring("posture.".length()));
        }
    }

    private String currentMachineValue(String key) {
        if (KEY_DOCUMENTS_MODE.equals(key)) {
            return machineDocumentsMode;
        }
        if (KEY_PLAN_DEFAULTS.equals(key)) {
            return String.valueOf(machinePlanDefaults.get(KEY_LANDING));
        }
        if (KEY_CLEANUP_DURATIONS.equals(key)) {
            // The record the clients send back, so a conflict names a value they can compare.
            return cleanupDurations.get().toJson();
        }
        if (key.startsWith(CREDENTIAL_PREFIX)) {
            return currentCredentialKind(key.substring(CREDENTIAL_PREFIX.length()));
        }
        return "";
    }

    private String currentCredentialKind(String credentialKey) {
        for (var credential : machineCredentials) {
            if (credentialKey.equals(credential.get("key"))) {
                return String.valueOf(credential.get("kind"));
            }
        }
        return "";
    }

    /** @return the current scenario */
    public Scenario currentScenario() {
        return currentScenario.get();
    }

    /** @return the current state id */
    public String currentStateId() {
        return currentStateId.get();
    }

    /**
     * @return the pairing code the web listener accepts right now, or {@code null} after it was
     *         consumed and until a fresh one is issued
     */
    public @Nullable String pairingCode() {
        return currentPairingCode;
    }

    /**
     * Sets the live loopback web TCP port bound by the server.
     *
     * @param webPort the bound port
     */
    public void setWebPort(int webPort) {
        this.webPort = webPort;
    }

    /** @return the accepted runtime token */
    public String runtimeToken() {
        return runtimeToken;
    }

    /** @return the accepted device secret */
    public String deviceSecret() {
        return deviceSecret;
    }

    /** @return active paired devices */
    public List<PairedDevice> pairedDevices() {
        synchronized (devicesLock) {
            return List.copyOf(pairedDevices);
        }
    }

    /** @return whether LAN listener is active */
    public boolean lanListenerOn() {
        return lanListenerOn;
    }

    private void initDefaultSystem() {
        synchronized (systemLock) {
            // A re-seed ends any drain of the state left: its steps are cancelled and its generation
            // moved on, so neither a step nor a buffered event of it reaches the new state.
            cancelDrainTasks();
            drainGeneration.incrementAndGet();
            lifecycleState = RuntimeLifecycleState.RUNNING;
            // The step of an upgrade belongs to the state left: the new state names its own or none.
            upgradeStep = null;
            drainingBy = null;
            canWithdrawStop = false;
            drainThen = THEN_EXIT;
            drainRemainingItems.set(List.of());
            dropBufferedDrainFrames();

            cleanupDecision = null;
            cleanupDecisionWho = null;
            keptItems.clear();
            keptProjects.clear();
            keptProjects.put(ITEM_TOKEN_USAGE, CONST_PM_MCP_CORE);
            keptProjects.put(ITEM_RELAY_AUTH, CONST_PM_MCP_CLIENTS);
            keptProjects.put("reports-pm-mcp-clients", CONST_PM_MCP_CLIENTS);
            // how is the wire value the catalogue selects on: ignore or exclude
            keptItems.add(new CleanupKeptItem(ITEM_TOKEN_USAGE, "plan", ITEM_TOKEN_USAGE, KEPT_EXCLUDE, "13 Oct", ACTOR_CONSOLE));
            keptItems.add(new CleanupKeptItem(ITEM_RELAY_AUTH, "epic", ITEM_RELAY_AUTH, KEPT_IGNORE, KEPT_AT_2_OCT, ACTOR_IPAD_WEB_APP));
            keptItems.add(new CleanupKeptItem("reports-pm-mcp-clients", KIND_READ_REPORTS, "3 read reports", KEPT_IGNORE, KEPT_AT_2_OCT, ACTOR_IPAD_WEB_APP));
            keptItems.add(new CleanupKeptItem("old-sandbox", "unenrolled_project", "old-sandbox", KEPT_IGNORE, KEPT_AT_2_OCT, ACTOR_IPAD_WEB_APP));

            cleanupDurations.set(CleanupDurations.defaults());
            cleanupResidues.clear();
            cleanupResidues.add(new CleanupResidue("temp", 214, 356515840L, SWEEP_TODAY));
            cleanupResidues.add(new CleanupResidue("workers", 18, 1288490188L, SWEEP_TODAY));
            cleanupResidues.add(new CleanupResidue("locks", 3, 0L, SWEEP_TODAY));
            cleanupResidues.add(new CleanupResidue("rows", 612, 0L, SWEEP_TODAY));
            cleanupResidues.add(new CleanupResidue(KEY_LESSONS, 4, 0L, SWEEP_TODAY));

            var clientsEntries = List.of(
                    new CleanupItemEntry(CONST_FIX_RELAY, CLEANUP_KIND_PLAN, CONST_FIX_RELAY, "merged (#214)", "12 Sep", 88080384L, 6, 0, null),
                    new CleanupItemEntry(CONST_DOCS_TYPO, CLEANUP_KIND_PLAN, CONST_DOCS_TYPO, OUTCOME_NO_CHANGE, "11 Sep", 2097152L, 1, 0, null),
                    new CleanupItemEntry(CONST_RELAY_HARDENING, CLEANUP_KIND_EPIC, CONST_RELAY_HARDENING, FIELD_COMPLETED, "10 Sep", 12582912L, 0, 0, null),
                    new CleanupItemEntry("logs-relay-docs", "logs", "logs of relay-docs", null, null, 32505856L, 14, 0, "plan kept until 24 Oct"),
                    new CleanupItemEntry("reports-clients", KIND_READ_REPORTS, "3 read reports", null, null, 0L, 0, 3, "read before 13 Sep")
            );
            var coreEntries = List.of(
                    new CleanupItemEntry(ITEM_TOKEN_USAGE, "plan", ITEM_TOKEN_USAGE, "merged (#88)", "9 Sep", 125829120L, 11, 0, null),
                    new CleanupItemEntry("reports-core", KIND_READ_REPORTS, "2 read reports", null, null, 0L, 0, 2, "read before 10 Sep")
            );
            var unenrolledEntries = List.of(
                    new CleanupItemEntry(CONST_LEGACY_PORTAL, "unenrolled_project", CONST_LEGACY_PORTAL, "unenrolled 2 Sep · 7 plans, 1 epic", null, 1181116000L, 0, 0, null)
            );

            var projectItems = List.of(
                    new CleanupProjectItem(CONST_PM_MCP_CLIENTS, 2, 1, 21, 3, 135266304L, clientsEntries, null),
                    new CleanupProjectItem(CONST_PM_MCP_CORE, 10, 1, 19, 2, 681574400L, coreEntries, null),
                    new CleanupProjectItem(CONST_UNENROLLED, 0, 0, 0, 0, 1181116000L, unenrolledEntries, null)
            );

            var summary = new CleanupSummary(
                    12, 2, 40, 5, 1, 1997956704L, 4, SWEEP_TODAY, SWEEP_TOMORROW
            );

            var links = Map.of(
                    LINK_DELETE, "/api/v1/system/cleanup/cln-0012/delete",
                    LINK_REMIND, "/api/v1/system/cleanup/cln-0012/remind",
                    LINK_IGNORE, "/api/v1/system/cleanup/cln-0012/ignore"
            );

            activeCleanupJob = new CleanupJob(
                    "cln-0012",
                    CleanupJobState.OPEN,
                    SWEEP_TODAY,
                    summary,
                    projectItems,
                    links
            );

            applySystemStateFacts();
        }
    }

    /**
     * Removes the buffered {@code runtime.draining} frames of the state left from every ring buffer,
     * so a client that reconnects after a jump is not replayed a drain the runtime no longer runs;
     * every other buffered event stays replayable. Called under {@link #systemLock}, which the drain
     * events are delivered under as well.
     */
    private void dropBufferedDrainFrames() {
        synchronized (eventLock) {
            for (var buffer : eventBuffers.values()) {
                buffer.removeIf(buffered -> EVENT_RUNTIME_DRAINING.equals(buffered.event()));
            }
        }
    }

    /**
     * Applies the seeding state's system facts: the lifecycle the state stands for, the runtime
     * snapshot it shows, and the cleanup job and sweep state it describes (UC-S-01). A state that
     * declares none of them keeps the engine's default world.
     */
    private void applySystemStateFacts() {
        systemSnapshotFixture = null;
        systemDisks = List.of();
        var facts = stateFacts(fixtureStateId.get());
        if (facts == null) {
            return;
        }
        var declaredLifecycle = JsonTree.string(facts, KEY_LIFECYCLE_STATE);
        lifecycleState = declaredLifecycle != null
                ? RuntimeLifecycleState.fromValue(declaredLifecycle)
                : RuntimeLifecycleState.RUNNING;
        upgradeStep = JsonTree.string(facts, KEY_STEP);
        canWithdrawStop = Boolean.TRUE.equals(JsonTree.bool(facts, "can_withdraw_stop"));
        drainingBy = JsonTree.string(facts, KEY_DRAINING_BY);
        drainThen = THEN_RESTART.equalsIgnoreCase(JsonTree.string(facts, KEY_THEN)) ? THEN_RESTART : THEN_EXIT;
        drainRemainingItems.set(drainItemNames(facts));
        var runtime = JsonTree.object(facts, FIXTURE_RUNTIME);
        systemSnapshotFixture = runtime != null ? JsonTree.asObject(runtime.get(FIXTURE_SNAPSHOT)) : null;
        systemDisks = runtime != null ? declaredDisks(runtime) : List.of();
        applyCleanupFacts(facts);
    }

    /**
     * Keeps the status list and the live drain event of the running drain in step: an event that
     * names what a scenario still runs becomes the list the status serves, so a reload sees the same
     * drain. An event that leaves no item ends the drain as the last shrink step does
     * ({@link #endDrain()}), and is not delivered itself, since the drain it reports is over. Called
     * under {@link #systemLock}, for an event {@link #isStaleDrainEvent} let through.
     *
     * @param data the payload of a {@code runtime.draining} event
     * @return {@code true} when the event is to be delivered, {@code false} when it ended the drain
     */
    private boolean syncDrainItems(Object data) {
        var items = JsonTree.asArray(CatalogueEvents.viewOf(payloadOf(data)).get(KEY_REMAINING_ITEMS));
        if (items == null) {
            return true;
        }
        var names = new ArrayList<String>();
        for (var item : items) {
            if (item != null) {
                names.add(String.valueOf(item));
            }
        }
        drainRemainingItems.set(List.copyOf(names));
        if (names.isEmpty()) {
            endDrain();
            return false;
        }
        return true;
    }

    /**
     * A {@code runtime.draining} event is stale when nothing drains, or when it names a drain other
     * than the running one by its {@code drain_generation}. An event that names no generation belongs
     * to the running drain here; a state's own scheduled event of that kind is held to the drain it
     * was scheduled for before it gets this far ({@link #broadcastScheduledEvent}).
     *
     * @param event the event name
     * @param data  the event payload
     * @return {@code true} when the event is a drain event that must be neither buffered nor sent
     */
    private boolean isStaleDrainEvent(String event, Object data) {
        if (!EVENT_RUNTIME_DRAINING.equals(event)) {
            return false;
        }
        if (lifecycleState != RuntimeLifecycleState.DRAINING) {
            return true;
        }
        var generation = JsonTree.number(CatalogueEvents.viewOf(payloadOf(data)), KEY_DRAIN_GENERATION);
        return generation != null && generation.longValue() != drainGeneration.get();
    }

    /**
     * @param facts the state's operator facts
     * @return the names of the blockers a draining state still runs, in the order it declares them
     */
    private static List<String> drainItemNames(Map<String, Object> facts) {
        var blockers = JsonTree.asArray(facts.get("blockers"));
        if (blockers == null) {
            return List.of();
        }
        var names = new ArrayList<String>();
        for (var blocker : blockers) {
            var entry = JsonTree.asObject(blocker);
            if (entry == null) {
                continue;
            }
            var name = JsonTree.string(entry, "name");
            if (name == null || name.isBlank()) {
                name = JsonTree.string(entry, "id");
            }
            if (name != null && !name.isBlank()) {
                names.add(name);
            }
        }
        return List.copyOf(names);
    }

    /**
     * Applies the cleanup facts a state declares: whether a job is open, the job itself, the sweep
     * durations, the kept items, and the residues. A fact the state does not declare keeps the
     * engine's default.
     * <p>
     * Every fact is read before any store changes, so a malformed {@code facts.kept} or
     * {@code facts.residue} leaves the cleanup stores as they were; {@link #validateStateFacts} reads
     * the same facts before a switch or a jump changes the scenario at all.
     *
     * @param facts the seeding state's operator facts
     */
    private void applyCleanupFacts(@Nullable Map<String, Object> facts) {
        if (facts == null) {
            return;
        }
        var job = JsonTree.object(facts, FIXTURE_JOB);
        var parsedJob = job != null ? readFixture(() -> CleanupJob.fromMap(job), PATH_FACTS + FIXTURE_JOB) : null;
        var durations = JsonTree.object(facts, FIXTURE_DURATIONS);
        var parsedDurations = durations != null
                ? readFixture(() -> CleanupDurations.fromMap(durations), PATH_FACTS + FIXTURE_DURATIONS)
                : null;
        var kept = facts.containsKey(FIXTURE_KEPT)
                ? CleanupFixtures.keptItems(fixtureObjects(facts, FIXTURE_KEPT, PATH_FACTS + FIXTURE_KEPT))
                : null;
        var residues = facts.containsKey(FIXTURE_RESIDUE)
                ? CleanupFixtures.residues(fixtureObjects(facts, FIXTURE_RESIDUE, PATH_FACTS + FIXTURE_RESIDUE))
                : null;

        if (Boolean.FALSE.equals(JsonTree.bool(facts, "open"))) {
            activeCleanupJob = null;
        }
        if (parsedJob != null) {
            activeCleanupJob = parsedJob;
        }
        if (JsonTree.object(facts, "progress") != null && activeCleanupJob != null) {
            var running = activeCleanupJob;
            activeCleanupJob = new CleanupJob(running.jobId(), CleanupJobState.DELETING, running.dueSince(),
                    running.summary(), running.projectItems(), running.links());
        }
        if (parsedDurations != null) {
            cleanupDurations.set(parsedDurations);
        }
        if (kept != null) {
            seedKeptItems(kept, fixtureObjects(facts, FIXTURE_KEPT, PATH_FACTS + FIXTURE_KEPT));
        }
        if (residues != null) {
            cleanupResidues.clear();
            cleanupResidues.addAll(residues);
        }
    }

    /** The disks a state declares below {@code facts.runtime}. */
    private static List<DiskState> declaredDisks(Map<String, Object> runtime) {
        return readFixture(() -> DiskState.listOf(fixtureObjects(runtime, FIXTURE_DISKS)),
                PATH_FACTS + FIXTURE_RUNTIME + "." + FIXTURE_DISKS);
    }

    /**
     * Replaces the kept items with those a state declares, and the project of each that names one.
     *
     * @param kept the kept items the state declares
     * @param entries the same items as the fixture writes them, which also name the project
     */
    private void seedKeptItems(List<CleanupKeptItem> kept, List<Map<String, Object>> entries) {
        keptItems.clear();
        keptProjects.clear();
        keptItems.addAll(kept);
        for (var entry : entries) {
            var keptId = JsonTree.string(entry, "item_id");
            var project = JsonTree.string(entry, KEY_PROJECT_ID);
            if (keptId != null && project != null) {
                keptProjects.put(keptId, project);
            }
        }
    }

    /**
     * @param stateId a state of the active scenario, may be {@code null}
     * @return that state's operator facts, or {@code null} when the state or its facts are absent
     */
    private @Nullable Map<String, Object> stateFacts(@Nullable String stateId) {
        if (stateId == null) {
            return null;
        }
        var scenario = currentScenario.get();
        if (scenario == null) {
            return null;
        }
        var state = scenario.state(stateId);
        var representation = state != null ? JsonTree.asObject(state.representation()) : null;
        return representation != null
                ? JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS))
                : null;
    }

    /**
     * Reads the running work a fixture project lists beside its counts: its {@code plans} and its
     * {@code epics}, each row as the project's resource serves it.
     *
     * @param project the project as the fixture declares it
     * @return its rows, empty where it lists none
     * @throws IllegalStateException when a listed row is not one the contract reads
     */
    private static ProjectWork readProjectWork(Map<String, Object> project) {
        var plans = fixtureObjects(project, KEY_PLANS, PATH_PROJECT_PLANS);
        var epics = fixtureObjects(project, KEY_EPICS, PATH_PROJECT_EPICS);
        for (var plan : plans) {
            readFixture(() -> ActivePlanSummary.fromMap(plan), PATH_PROJECT_PLANS);
        }
        for (var epic : epics) {
            readFixture(() -> ActiveEpicSummary.fromMap(epic), PATH_PROJECT_EPICS);
        }
        return new ProjectWork(List.copyOf(plans), List.copyOf(epics));
    }

    private void initDefaultProjects() {
        synchronized (projectsLock) {
            enrolledProjects.clear();
            projectWork.clear();
            favouriteProjectIds.clear();
            beingAddedProjects.clear();
            projectSetupStates.clear();
            projectNames.clear();
            // A reseed is a new machine: a capture of a previous run is not this run's.
            entryBuildEnvironments.clear();

            var fixture = startRuntimeFixture();
            var fixtureProjects = fixtureObjects(fixture, FIXTURE_PROJECTS);
            if (fixture != null && fixture.containsKey(FIXTURE_PROJECTS)) {
                for (var project : fixtureProjects) {
                    var enrolled = readFixture(() -> EnrolledProject.fromMap(project), "facts.runtime.projects");
                    enrolledProjects.add(enrolled);
                    projectWork.put(enrolled.projectId(), readProjectWork(project));
                    if (enrolled.isFavourite()) {
                        favouriteProjectIds.add(enrolled.projectId());
                    }
                }
                for (var beingAdded : fixtureObjects(fixture, FIXTURE_BEING_ADDED)) {
                    beingAddedProjects.add(readFixture(() -> BeingAddedProject.fromMap(beingAdded),
                            "facts.runtime.being_added"));
                }
                return;
            }

            favouriteProjectIds.add(CONST_PM_MCP_CLIENTS);
            favouriteProjectIds.add(CONST_PM_MCP_CORE);

            enrolledProjects.add(new EnrolledProject(
                    CONST_PM_MCP_CLIENTS,
                    "plan-marshall/" + CONST_PM_MCP_CLIENTS,
                    CONST_GITHUB_PM_PREFIX + CONST_PM_MCP_CLIENTS,
                    ProjectReadiness.READY,
                    CONST_DECISION,
                    2,
                    3,
                    1,
                    Instant.parse("2026-10-17T10:04:00Z"),
                    true,
                    false,
                    null
            ));
            enrolledProjects.add(new EnrolledProject(
                    CONST_PM_MCP_CORE,
                    "plan-marshall/" + CONST_PM_MCP_CORE,
                    CONST_GITHUB_PM_PREFIX + CONST_PM_MCP_CORE,
                    ProjectReadiness.READY,
                    null,
                    0,
                    2,
                    0,
                    Instant.parse("2026-10-17T09:57:00Z"),
                    true,
                    false,
                    null
            ));
            enrolledProjects.add(new EnrolledProject(
                    CONST_PLAN_MARSHALL,
                    CONST_PLAN_MARSHALL,
                    CONST_GITHUB_PM_PREFIX + CONST_PLAN_MARSHALL,
                    ProjectReadiness.SETUP_NEEDS,
                    "credential sonar",
                    1,
                    0,
                    0,
                    Instant.parse("2026-10-16T10:00:00Z"),
                    false,
                    false,
                    null
            ));
            enrolledProjects.add(new EnrolledProject(
                    "cui-http",
                    "de.cuioss:cui-http",
                    "https://github.com/cuioss/cui-http",
                    ProjectReadiness.READY,
                    null,
                    0,
                    0,
                    0,
                    Instant.parse(CONST_TIME_10_14),
                    false,
                    false,
                    null
            ));
            enrolledProjects.add(new EnrolledProject(
                    "API-Sheriff",
                    "API-Sheriff",
                    CONST_GITHUB_PM_PREFIX + "api-sheriff",
                    ProjectReadiness.READY,
                    null,
                    0,
                    0,
                    0,
                    Instant.parse("2026-09-12T10:00:00Z"),
                    false,
                    false,
                    null
            ));
            enrolledProjects.add(new EnrolledProject(
                    CONST_LEGACY_PORTAL,
                    CONST_LEGACY_PORTAL,
                    CONST_GITHUB_PM_PREFIX + CONST_LEGACY_PORTAL,
                    ProjectReadiness.RELEASED,
                    null,
                    0,
                    0,
                    0,
                    Instant.parse("2026-08-17T10:00:00Z"),
                    false,
                    true,
                    null
            ));

            beingAddedProjects.add(new BeingAddedProject(
                    "~/git/cui-parent",
                    STEP_IDENTITY,
                    2,
                    10,
                    "/api/v1/entries/ent-cui/continue",
                    "/api/v1/entries/ent-cui" + SUFFIX_ABANDON,
                    null
            ));
        }
    }

    private void initDefaultEnrolment() {
        synchronized (storeLock) {
            mockStores.clear();
            mockStores.put(CONST_PM_MCP_CLIENTS, new MockStore(CONST_PM_MCP_CLIENTS, ENROL_STORE_PATH,
                    1248L, ENROL_RECORDED_SHA256, 1512L, ENROL_CURRENT_SHA256));
            mockStores.put(CONST_PLAN_MARSHALL, new MockStore(CONST_PLAN_MARSHALL, ENROL_STORE_PATH,
                    2048L, ENROL_RECORDED_SHA256, 2048L, ENROL_RECORDED_SHA256));
            tamperedEnrolments.clear();
            acceptedEnrolments.clear();
            for (var id : tamperedEnrolmentIds(stateFacts(fixtureStateId.get()))) {
                tamperedEnrolments.put(id, new MockStore(id, enrolmentFile(id), ENROLMENT_RECORDED_SIZE,
                        ENROL_RECORDED_SHA256, ENROLMENT_CURRENT_SIZE, ENROL_CURRENT_SHA256));
            }
        }
    }

    /**
     * Reads the projects whose enrolment file a state declares tampered ({@code facts.enrolment_tampered}).
     * {@link #validateStateFacts} reads the fact the same way before a switch or a jump changes anything,
     * so a malformed fact refuses the move instead of serving or fabricating a project.
     *
     * @param facts the state's operator facts, may be {@code null}
     * @return the project ids, empty when the fact is absent
     * @throws IllegalStateException when the fact is present but is not an array of non-blank strings
     */
    private static List<String> tamperedEnrolmentIds(@Nullable Map<String, Object> facts) {
        if (facts == null || !facts.containsKey(FACT_ENROLMENT_TAMPERED)) {
            return List.of();
        }
        var path = PATH_FACTS + FACT_ENROLMENT_TAMPERED;
        if (!(facts.get(FACT_ENROLMENT_TAMPERED) instanceof List<?> list)) {
            throw new IllegalStateException(path + " must be an array");
        }
        var ids = new ArrayList<String>(list.size());
        for (var element : list) {
            if (!(element instanceof String id) || id.isBlank()) {
                throw new IllegalStateException(path + " must be an array of non-blank strings");
            }
            ids.add(id);
        }
        return List.copyOf(ids);
    }

    /**
     * @param projectId the project
     * @return the project's enrolment file, relative to {@code <PM_MCP_BASE>}
     */
    private static String enrolmentFile(String projectId) {
        return "enrolments/" + projectId + ".json";
    }

    /**
     * A store the mock runtime keeps for enrolment integrity: the size and SHA-256 its digest sidecar
     * records and the size and SHA-256 the file currently has.
     */
    private record MockStore(String projectId, String storePath, long recordedSize, String recordedSha256,
    long currentSize, String currentSha256) {

        /** @return the store re-baselined to its current file. */
        MockStore rebased() {
            return new MockStore(projectId, storePath, currentSize, currentSha256, currentSize, currentSha256);
        }
    }

    private boolean handleEnrolmentRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        var method = request.method();

        if (METHOD_POST.equals(method) && PATH_ENROL.equals(path)) {
            handleEnrol(request, response, null);
            return true;
        }
        if (METHOD_POST.equals(method) && path.startsWith(PREFIX_PROJECTS) && path.endsWith(SEGMENT_ENROL)) {
            var prjId = path.substring(PREFIX_PROJECTS.length(), path.length() - SEGMENT_ENROL.length());
            handleEnrol(request, response, prjId);
            return true;
        }
        if ("GET".equals(method) && path.startsWith(PREFIX_PROJECTS) && path.endsWith(SEGMENT_STORES_DIGEST)) {
            var prjId = path.substring(PREFIX_PROJECTS.length(), path.length() - SEGMENT_STORES_DIGEST.length());
            handleStoreDigest(request, response, prjId);
            return true;
        }
        if (METHOD_POST.equals(method) && path.startsWith(PREFIX_PROJECTS) && path.endsWith(SEGMENT_STORES_ACCEPT_EDIT)) {
            var prjId = path.substring(PREFIX_PROJECTS.length(),
                    path.length() - SEGMENT_STORES_ACCEPT_EDIT.length());
            handleAcceptEdit(request, response, prjId);
            return true;
        }
        if ("GET".equals(method) && path.startsWith(PREFIX_PROJECTS) && path.endsWith(SEGMENT_ENROLMENT_DIGEST)) {
            var prjId = path.substring(PREFIX_PROJECTS.length(), path.length() - SEGMENT_ENROLMENT_DIGEST.length());
            handleEnrolmentDigest(response, prjId);
            return true;
        }
        if (METHOD_POST.equals(method) && path.startsWith(PREFIX_PROJECTS)
                && path.endsWith(SEGMENT_ENROLMENT_ACCEPT_EDIT)) {
            var prjId = path.substring(PREFIX_PROJECTS.length(),
                    path.length() - SEGMENT_ENROLMENT_ACCEPT_EDIT.length());
            handleEnrolmentAcceptEdit(request, response, prjId);
            return true;
        }
        return false;
    }

    /**
     * Serves the recorded and current size and SHA-256 of a project's enrolment file: a tampered
     * file differs from its HMAC sidecar, an accepted file matches its re-baselined sidecar, and every
     * other enrolled project's file matches it.
     */
    private void handleEnrolmentDigest(MockHttpResponse response, String projectId) throws IOException {
        synchronized (storeLock) {
            var tampered = tamperedEnrolments.get(projectId);
            if (tampered != null) {
                response.json(200, new StoreDigestComparison(tampered.storePath(), tampered.recordedSize(),
                        tampered.recordedSha256(), tampered.currentSize(), tampered.currentSha256(),
                        "the enrolment file differs from its HMAC sidecar").toMap());
                return;
            }
            var accepted = acceptedEnrolments.get(projectId);
            if (accepted != null) {
                response.json(200, new StoreDigestComparison(accepted.storePath(), accepted.recordedSize(),
                        accepted.recordedSha256(), accepted.currentSize(), accepted.currentSha256(), null).toMap());
                return;
            }
        }
        if (!isEnrolled(projectId)) {
            sendStoreMissing(response, projectId, false);
            return;
        }
        response.json(200, new StoreDigestComparison(enrolmentFile(projectId), ENROLMENT_RECORDED_SIZE,
                ENROL_RECORDED_SHA256, ENROLMENT_RECORDED_SIZE, ENROL_RECORDED_SHA256, null).toMap());
    }

    /**
     * Accepts the edit of a tampered enrolment file for the confirmed current SHA-256 only: the
     * sidecar is re-baselined and the project is served again.
     */
    private void handleEnrolmentAcceptEdit(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        var accept = parseAcceptEdit(request.body());
        synchronized (storeLock) {
            var tampered = tamperedEnrolments.get(projectId);
            if (tampered == null) {
                response.json(409, Map.of(
                        KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                        KEY_MESSAGE, "The enrolment file of " + projectId + " matches its sidecar"));
                return;
            }
            if (accept == null || !tampered.currentSha256().equals(accept.confirmedSha256())) {
                response.json(409, Map.of(
                        KEY_ERROR, ERR_CONFLICT,
                        KEY_MESSAGE, "The confirmed SHA-256 does not match the current enrolment file",
                        KEY_CURRENT_SHA256, tampered.currentSha256()));
                return;
            }
            tamperedEnrolments.remove(projectId);
            acceptedEnrolments.put(projectId, tampered.rebased());
            broadcastProjectChanged(projectId);
            response.json(200, new AcceptEditResult(AcceptEditResult.STATUS_ACCEPTED, tampered.currentSha256()).toMap());
        }
    }

    /**
     * Refuses a request of a project whose enrolment file fails its integrity check with
     * {@code enrolment_tampered}, naming the act that resolves it; the enrolment routes and the store
     * routes stay open so the operator can review and accept the file.
     *
     * @return {@code true} if the request was refused
     */
    private boolean refuseTamperedEnrolment(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        if (!path.startsWith(PREFIX_PROJECTS)) {
            return false;
        }
        var rest = path.substring(PREFIX_PROJECTS.length());
        var slash = rest.indexOf('/');
        var projectId = slash < 0 ? rest : rest.substring(0, slash);
        synchronized (storeLock) {
            if (!tamperedEnrolments.containsKey(projectId)) {
                return false;
            }
        }
        var command = "pm-operator accept-edit enrolment " + projectId;
        response.json(409, Map.of(
                KEY_ERROR, ApiErrorCode.ENROLMENT_TAMPERED.wire(),
                KEY_MESSAGE, "The enrolment file of " + projectId + " fails its integrity check; review and accept it: "
                + command,
                KEY_PROJECT_ID, projectId,
                "command", command));
        return true;
    }

    private boolean isEnrolled(String projectId) {
        synchronized (projectsLock) {
            return enrolledProjects.stream().anyMatch(project -> project.projectId().equals(projectId));
        }
    }

    private void handleEnrol(MockHttpRequest request, MockHttpResponse response, @Nullable String pathProjectId)
            throws IOException {
        String projectPath = null;
        boolean pilot = false;
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                if (parsed != null) {
                    projectPath = JsonTree.string(parsed, EnrolRequest.FIELD_PATH);
                    if (projectPath == null) {
                        projectPath = JsonTree.string(parsed, "project_path");
                    }
                    pilot = Boolean.TRUE.equals(JsonTree.bool(parsed, EnrolRequest.FIELD_PILOT));
                }
            } catch (IOException _) {
                // ignore a malformed payload and report the missing path below
            }
        }

        boolean hasId = pathProjectId != null && !pathProjectId.isBlank();
        if (!hasId && (projectPath == null || projectPath.isBlank())) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE, "A checkout path is required"));
            return;
        }
        var projectId = hasId ? pathProjectId : projectIdFromPath(projectPath);

        synchronized (projectsLock) {
            boolean known = enrolledProjects.stream().anyMatch(p -> p.projectId().equals(projectId));
            if (!known) {
                enrolledProjects.add(new EnrolledProject(projectId, projectId, null, ProjectReadiness.READY,
                        null, 0, 0, 0, Instant.now(), false, false, null));
            }
        }
        synchronized (storeLock) {
            mockStores.computeIfAbsent(projectId, id -> new MockStore(id, ENROL_STORE_PATH,
                    2048L, ENROL_RECORDED_SHA256, 2048L, ENROL_RECORDED_SHA256));
        }

        broadcastEvent(ProjectChangedEvent.EVENT_NAME,
                new ProjectChangedEvent(projectId, projectId, null, null).toMap());
        response.json(200, new EnrolResult(EnrolResult.STATUS_ENROLLED, projectId, pilot).toMap());
    }

    private static String projectIdFromPath(@Nullable String path) {
        if (path == null || path.isBlank()) {
            return "";
        }
        var trimmed = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
        var slash = trimmed.lastIndexOf('/');
        return slash >= 0 ? trimmed.substring(slash + 1) : trimmed;
    }

    private void handleStoreDigest(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        var requestedPath = readQueryParam(request.query(), KEY_STORE_PATH_QUERY);
        // The enrolment question is asked before the store lock, whose holder may also want the
        // projects lock; the two are never nested.
        var enrolled = isEnrolled(projectId);
        synchronized (storeLock) {
            var store = mockStores.get(projectId);
            if (store == null) {
                sendStoreMissing(response, projectId, enrolled);
                return;
            }
            var storePath = requestedPath != null && !requestedPath.isBlank() ? requestedPath : store.storePath();
            var mismatch = store.recordedSize() != store.currentSize()
                    || !store.recordedSha256().equals(store.currentSha256());
            var details = mismatch ? "the current file differs from the recorded sidecar" : null;
            response.json(200, new StoreDigestComparison(storePath, store.recordedSize(), store.recordedSha256(),
                    store.currentSize(), store.currentSha256(), details).toMap());
        }
    }

    private void handleAcceptEdit(MockHttpRequest request, MockHttpResponse response, String projectId)
            throws IOException {
        var accept = parseAcceptEdit(request.body());
        var enrolled = isEnrolled(projectId);
        synchronized (storeLock) {
            var store = mockStores.get(projectId);
            if (store == null) {
                sendStoreMissing(response, projectId, enrolled);
                return;
            }
            if (accept == null || !store.currentSha256().equals(accept.confirmedSha256())) {
                response.json(409, Map.of(
                        KEY_ERROR, ERR_CONFLICT,
                        KEY_MESSAGE, "The confirmed SHA-256 does not match the current file",
                        KEY_CURRENT_SHA256, store.currentSha256()));
                return;
            }
            var rebased = store.rebased();
            mockStores.put(projectId, rebased);
            broadcastProjectChanged(projectId);
            response.json(200, new AcceptEditResult(AcceptEditResult.STATUS_ACCEPTED, rebased.currentSha256()).toMap());
        }
    }

    private static @Nullable AcceptEditRequest parseAcceptEdit(byte[] body) {
        if (body.length == 0) {
            return null;
        }
        try {
            return AcceptEditRequest.fromJson(new String(body, StandardCharsets.UTF_8));
        } catch (IOException _) {
            return null;
        }
    }

    private static @Nullable String readQueryParam(@Nullable String query, String name) {
        if (query == null || query.isBlank()) {
            return null;
        }
        for (var part : query.split("&")) {
            if (part.startsWith(name + "=")) {
                return URLDecoder.decode(part.substring(name.length() + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private static void sendStoreMissing(MockHttpResponse response, String projectId, boolean enrolled)
            throws IOException {
        // An enrolled project the scenario records no store for is missing its store; only a project
        // the machine does not know at all is missing its enrolment.
        response.json(404, Map.of(KEY_ERROR, enrolled ? ERR_TARGET_NOT_FOUND : ERR_PROJECT_NOT_ENROLLED,
                KEY_MESSAGE, "No store recorded for project " + projectId));
    }

    private boolean handleProjectExplorerRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var path = request.path();
        var method = request.method();

        return switch (method) {
            case "GET" -> handleProjectExplorerGet(request, response, path);
            case "PUT" -> handleProjectExplorerPut(request, response, path, isWeb);
            case METHOD_POST -> handleProjectExplorerPost(request, response, path);
            case METHOD_DELETE -> handleProjectExplorerDelete(response, path);
            default -> false;
        };
    }

    /**
     * @return {@code true} when the active scenario declares the project explorer domain, so its
     *         stateful handler serves the live explorer and the single project
     */
    private boolean declaresProjects() {
        var name = currentScenario.get().name();
        return StandardScenarios.PROJECTS.equals(name) || StandardScenarios.PROJECTS_AND_START.equals(name);
    }

    private boolean handleProjectExplorerGet(MockHttpRequest request, MockHttpResponse response, String path) throws IOException {
        if ("/api/v1/explorer".equals(path)
                || (PATH_PROJECTS.equals(path)
                && (Objects.requireNonNullElse(request.query(), "").contains("all")
                || declaresProjects()))) {
            handleGetProjectsExplorer(response);
            return true;
        }
        if (path.startsWith(PREFIX_PROJECTS) && path.endsWith(SEGMENT_SETUP)) {
            var prjId = URLDecoder.decode(path.substring(PREFIX_PROJECTS.length(),
                    path.length() - SEGMENT_SETUP.length()), StandardCharsets.UTF_8);
            response.json(200, projectSetupState(prjId,
                    currentProjectSetup(prjId)));
            projectSetupStates.computeIfPresent(prjId, (_, state) -> ProjectSetupStates.afterRead(state));
            return true;
        }
        if (declaresProjects()
                && path.startsWith(PREFIX_PROJECTS)
                && !path.endsWith(SEGMENT_ENDED)
                && !path.endsWith(SEGMENT_EVENTS)
                && !path.endsWith(SEGMENT_PROJECT_FILES)
                && !path.endsWith(SEGMENT_PROJECT_ENTRIES)) {
            var prjId = path.substring(PREFIX_PROJECTS.length());
            if (!prjId.contains("/")) {
                handleGetSingleProject(response, prjId);
                return true;
            }
        }
        if (PATH_PROJECT_ONBOARDINGS.equals(path)) {
            handleListProjectOnboardings(response);
            return true;
        }
        return false;
    }

    private boolean handleProjectExplorerPut(MockHttpRequest request, MockHttpResponse response, String path,
            boolean isWeb) throws IOException {
        if ("/api/v1/explorer/favourites".equals(path)) {
            handleUpdateFavourites(request, response, isWeb);
            return true;
        }
        if (path.startsWith(PREFIX_PROJECTS) && path.endsWith("/favourite")) {
            var prjId = path.substring(PREFIX_PROJECTS.length(), path.length() - "/favourite".length());
            handleToggleProjectFavourite(request, response, prjId, isWeb);
            return true;
        }
        return false;
    }

    private boolean handleProjectExplorerPost(MockHttpRequest request, MockHttpResponse response, String path) throws IOException {
        if (PATH_PROJECT_ONBOARDINGS.equals(path) || PATH_PROJECTS.equals(path)) {
            handleStartProjectOnboarding(request, response);
            return true;
        }
        if (path.startsWith(PREFIX_PROJECTS) && path.endsWith(PATH_RELEASE)
                && path.indexOf('/', PREFIX_PROJECTS.length()) == path.length() - PATH_RELEASE.length()) {
            var prjId = path.substring(PREFIX_PROJECTS.length(), path.length() - PATH_RELEASE.length());
            handleReleaseProject(request, response, prjId);
            return true;
        }
        if (path.startsWith(PREFIX_PROJECTS) && path.endsWith("/unenrol")) {
            var prjId = path.substring(PREFIX_PROJECTS.length(), path.length() - "/unenrol".length());
            handleUnenrolProject(response, prjId);
            return true;
        }
        if (path.startsWith(PREFIX_PROJECTS) && path.endsWith(SEGMENT_SETUP)) {
            var prjId = URLDecoder.decode(path.substring(PREFIX_PROJECTS.length(),
                    path.length() - SEGMENT_SETUP.length()), StandardCharsets.UTF_8);
            handleSetupProject(request, response, prjId);
            return true;
        }
        return false;
    }

    private boolean handleProjectExplorerDelete(MockHttpResponse response, String path) throws IOException {
        if (path.startsWith("/api/v1/project-onboardings/")) {
            var onbId = path.substring("/api/v1/project-onboardings/".length());
            handleAbandonProjectOnboarding(response, onbId);
            return true;
        }
        if (path.startsWith(PATH_ENTRIES_PREFIX) && path.endsWith(SUFFIX_ABANDON)) {
            var entId = path.substring(PATH_ENTRIES_PREFIX.length(), path.length() - SUFFIX_ABANDON.length());
            handleAbandonProjectOnboarding(response, entId);
            return true;
        }
        return false;
    }

    private void handleGetProjectsExplorer(MockHttpResponse response) throws IOException {
        // Read before the projects lock is taken: the started epics are guarded by the control lock.
        var started = startedEpicCounts();
        synchronized (projectsLock) {
            var favs = favouriteProjectIds.stream()
                    .flatMap(favId -> enrolledProjects.stream().filter(p -> p.projectId().equals(favId)))
                    .map(p -> withStartedEpicsCounted(p, started))
                    .toList();

            var cutoff = Instant.parse("2026-09-17T00:00:00Z");
            var recents = enrolledProjects.stream()
                    .filter(p -> !p.isFavourite() && !p.isReleased() && p.lastActive() != null && p.lastActive().isAfter(cutoff))
                    .sorted((a, b) -> b.lastActive().compareTo(a.lastActive()))
                    .limit(5)
                    .map(p -> withStartedEpicsCounted(p, started))
                    .toList();

            var all = enrolledProjects.stream()
                    .sorted((a, b) -> a.displayName().compareToIgnoreCase(b.displayName()))
                    .map(p -> withStartedEpicsCounted(p, started))
                    .toList();

            var being = new ArrayList<>(beingAddedProjects);

            var explorer = new ProjectExplorer(favs, recents, all, being);
            var map = new LinkedHashMap<String, Object>(explorer.toMap());
            var projectsList = all.stream().map(EnrolledProject::toMap).toList();
            map.put(CONST_PROJECTS, projectsList);

            response.json(200, map);
        }
    }

    private static void sendProjectNotFound(MockHttpResponse response, String projectId) throws IOException {
        response.json(404, Map.of(KEY_ERROR, ERR_PROJECT_NOT_ENROLLED, KEY_MESSAGE, "Project " + projectId + " not found"));
    }

    private void handleGetSingleProject(MockHttpResponse response, String projectId) throws IOException {
        // Read before the projects lock is taken: the started epics are guarded by the control lock.
        var startedRows = startedEpicRows(projectId, listedEpics(projectId));
        synchronized (projectsLock) {
            for (var p : enrolledProjects) {
                if (p.projectId().equals(projectId)) {
                    var map = new LinkedHashMap<String, Object>(p.toMap());
                    // A released project reports no active work, as its release said.
                    var listed = p.isReleased() ? ProjectWork.NONE
                            : projectWork.getOrDefault(projectId, ProjectWork.NONE);
                    var started = p.isReleased() ? List.<Map<String, Object>>of() : startedRows;
                    var epics = new ArrayList<>(listed.epics());
                    epics.addAll(started);
                    map.put(EnrolledProject.FIELD_ACTIVE_EPICS_COUNT, p.activeEpicsCount() + started.size());
                    map.put(KEY_PLANS, orderedActiveWork(listed.plans()));
                    map.put(KEY_EPICS, orderedEpicRows(epics));
                    map.put("alongside_landings", List.of());
                    response.json(200, map);
                    return;
                }
            }
            sendProjectNotFound(response, projectId);
        }
    }

    private void handleListProjectOnboardings(MockHttpResponse response) throws IOException {
        synchronized (projectsLock) {
            var list = beingAddedProjects.stream().map(BeingAddedProject::toMap).toList();
            response.json(200, Map.of("onboardings", list));
        }
    }

    /**
     * Announces a project whose record changed ({@code project.changed}); a client reads the project
     * and the explorer again for what changed.
     */
    private void broadcastProjectChanged(String projectId) {
        broadcastEvent(ProjectChangedEvent.EVENT_NAME, new ProjectChangedEvent(projectId, null, null, null).toMap());
    }

    /** Announces the favourite projects in their order ({@code favourites.changed}); call under the projects lock. */
    private void broadcastFavouritesChanged(boolean isWeb) {
        broadcastEvent(EventName.FAVOURITES_CHANGED.wire(), Map.of(
                KEY_PROJECT_IDS, List.copyOf(favouriteProjectIds), KEY_CHANNEL, channelOf(isWeb)));
    }

    private void handleUpdateFavourites(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var ids = parseFavouriteIds(request.body());
        synchronized (projectsLock) {
            favouriteProjectIds.clear();
            favouriteProjectIds.addAll(ids);

            var updatedList = enrolledProjects.stream()
                    .map(p -> new EnrolledProject(
                            p.projectId(), p.displayName(), p.remoteUrl(), p.readiness(),
                            p.setupNeedsSummary(), p.needsOperatorCount(), p.activePlansCount(),
                            p.activeEpicsCount(), p.lastActive(), favouriteProjectIds.contains(p.projectId()),
                            p.isReleased(), null
                    ))
                    .toList();
            enrolledProjects.clear();
            enrolledProjects.addAll(updatedList);

            broadcastFavouritesChanged(isWeb);
            response.json(200, Map.of(KEY_STATUS, "ok", KEY_PROJECT_IDS, favouriteProjectIds));
        }
    }

    private static List<String> parseFavouriteIds(byte[] body) {
        if (body.length == 0) {
            return List.of();
        }
        try {
            var req = FavouritesUpdateRequest.fromJson(new String(body, StandardCharsets.UTF_8));
            return req.projectIds();
        } catch (IOException _) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(body));
                if (parsed != null && parsed.get(KEY_PROJECT_IDS) instanceof List<?> list) {
                    return list.stream().filter(String.class::isInstance).map(String.class::cast).toList();
                }
            } catch (IOException _) {
                // ignore malformed payload
            }
        }
        return List.of();
    }

    private void handleToggleProjectFavourite(MockHttpRequest request, MockHttpResponse response, String projectId,
            boolean isWeb) throws IOException {
        boolean fav = true;
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                if (parsed != null && parsed.containsKey("favourite")) {
                    fav = Boolean.TRUE.equals(parsed.get("favourite"));
                }
            } catch (IOException _) {
                // ignore malformed payload
            }
        }
        synchronized (projectsLock) {
            if (fav && !favouriteProjectIds.contains(projectId)) {
                favouriteProjectIds.add(projectId);
            } else if (!fav) {
                favouriteProjectIds.remove(projectId);
            }
            var updatedList = new ArrayList<EnrolledProject>();
            boolean found = false;
            for (var p : enrolledProjects) {
                if (p.projectId().equals(projectId)) {
                    found = true;
                    updatedList.add(new EnrolledProject(
                            p.projectId(), p.displayName(), p.remoteUrl(), p.readiness(),
                            p.setupNeedsSummary(), p.needsOperatorCount(), p.activePlansCount(),
                            p.activeEpicsCount(), p.lastActive(), fav, p.isReleased(), null
                    ));
                } else {
                    updatedList.add(p);
                }
            }
            if (!found) {
                sendProjectNotFound(response, projectId);
                return;
            }
            enrolledProjects.clear();
            enrolledProjects.addAll(updatedList);

            broadcastFavouritesChanged(isWeb);
            response.json(200, Map.of(KEY_PROJECT_ID, projectId, "is_favourite", fav));
        }
    }

    /**
     * @param being a being-added run
     * @return the entry id its published continue link names, or its checkout-derived id
     */
    private static String entryIdOf(BeingAddedProject being) {
        var continueLink = being.continueLink();
        if (continueLink != null) {
            var matcher = ENTRY_ID_PATTERN.matcher(continueLink);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        var path = being.checkoutPath();
        var name = path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
        return encodedEntryId(name.isBlank() ? "new-project" : name);
    }

    private static final Pattern ENTRY_ID_PATTERN =
            Pattern.compile("/entries/([^/]+)/");

    /**
     * The identity an entry proposes for its run: the checkout's own name, as the design derives it
     * (`15-project-onboarding.adoc`: the id proposed from the remote's name).
     *
     * @param being the being-added run
     * @return the proposed id and name
     */
    private static String entryIdentity(BeingAddedProject being) {
        var path = being.checkoutPath();
        return path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
    }

    private void handleStartProjectOnboarding(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var onboarding = onboardingRequestOf(request.body());
        String path = onboarding.path();
        var buildEnvironment = onboarding.buildEnvironment();
        String id = path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
        if (id.isBlank()) id = "new-project";

        final var finalPath = path;
        synchronized (projectsLock) {
            var existing = beingAddedProjects.stream()
                    .filter(candidate -> normalized(candidate.checkoutPath()).equals(normalized(finalPath)))
                    .findFirst()
                    .orElse(null);
            var beingAdded = existing != null ? existing : new BeingAddedProject(
                    path,
                    STEP_IDENTITY,
                    2,
                    10,
                    PATH_ENTRIES_PREFIX + encodedEntryId(id) + "/continue",
                    PATH_ENTRIES_PREFIX + encodedEntryId(id) + SUFFIX_ABANDON,
                    null
            );
            if (existing == null) {
                beingAddedProjects.add(beingAdded);
            }
            lastBuildEnvironment = buildEnvironment;
            // The capture belongs to the run it was sent with: a reused row keeps the entry id its
            // own links publish, so the read of that entry finds the capture.
            if (!buildEnvironment.isEmpty()) {
                entryBuildEnvironments.put(entryIdOf(beingAdded), new LinkedHashMap<>(buildEnvironment));
            }
            broadcastProjectChanged(id);
            response.json(201, Map.of(
                    KEY_STATUS, "started",
                    "onboarding_id", "onb-" + id,
                    "checkout_path", path,
                    "continue_link", beingAdded.continueLink(),
                    "current_step", beingAdded.currentStep(),
                    "step_number", beingAdded.stepNumber(),
                    KEY_TOTAL_STEPS, beingAdded.totalSteps()
            ));
        }
    }

    /**
     * @param path a checkout path
     * @return the path without a trailing separator, so two spellings of one checkout match
     */
    private static String normalized(String path) {
        return path.length() > 1 && path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }

    /**
     * @param path             the checkout path the request named, or the default
     * @param buildEnvironment the build environment the request named, empty for none
     */
    private record OnboardingRequest(String path, Map<String, String> buildEnvironment) {
    }

    private static OnboardingRequest onboardingRequestOf(byte[] body) {
        var path = "~/git/new-project";
        Map<String, String> buildEnvironment = Map.of();
        if (body.length == 0) {
            return new OnboardingRequest(path, buildEnvironment);
        }
        try {
            var parsed = JsonTree.asObject(JsonTree.parse(body));
            if (parsed == null) {
                return new OnboardingRequest(path, buildEnvironment);
            }
            if (parsed.get("path") instanceof String p) {
                path = p;
            } else if (parsed.get("checkout_path") instanceof String cp) {
                path = cp;
            }
            if (parsed.get("build_environment") instanceof Map<?, ?> env) {
                var captured = new LinkedHashMap<String, String>();
                env.forEach((key, value) -> captured.put(String.valueOf(key), String.valueOf(value)));
                buildEnvironment = captured;
            }
            return new OnboardingRequest(path, buildEnvironment);
        } catch (IOException _) {
            // A malformed payload starts the default path, as before it was read at all.
            return new OnboardingRequest(path, buildEnvironment);
        }
    }

    /**
     * @return the build environment the terminal client sent with the last project onboarding
     */
    public Map<String, String> lastBuildEnvironment() {
        synchronized (projectsLock) {
            return Map.copyOf(lastBuildEnvironment);
        }
    }

    private void handleReleaseProject(MockHttpRequest request, MockHttpResponse response, String projectId) throws IOException {
        synchronized (projectsLock) {
            EnrolledProject target = null;
            for (var p : enrolledProjects) {
                if (p.projectId().equals(projectId)) {
                    target = p;
                    break;
                }
            }
            if (target == null) {
                sendProjectNotFound(response, projectId);
                return;
            }

            int plans = target.activePlansCount();
            int epics = target.activeEpicsCount();
            String reason = "Released by operator";
            if (request.body().length > 0) {
                try {
                    var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                    if (parsed != null && parsed.get(KEY_REASON) instanceof String r) {
                        reason = r;
                    }
                } catch (IOException _) {
                    // ignore malformed payload
                }
            }

            var releasedProj = new EnrolledProject(
                    target.projectId(),
                    target.displayName(),
                    target.remoteUrl(),
                    ProjectReadiness.RELEASED,
                    null,
                    0,
                    0,
                    0,
                    Instant.now(),
                    target.isFavourite(),
                    true,
                    null
            );

            var updatedList = new ArrayList<EnrolledProject>();
            for (var p : enrolledProjects) {
                if (p.projectId().equals(projectId)) {
                    updatedList.add(releasedProj);
                } else {
                    updatedList.add(p);
                }
            }
            enrolledProjects.clear();
            enrolledProjects.addAll(updatedList);
            // The release ended them: enrolled again, the project starts without running work.
            projectWork.remove(projectId);

            var result = new ProjectReleaseResult(projectId, plans, epics, 0, Instant.now(), reason, ReleaseWaitStatus.NONE);
            broadcastEvent(ProjectChangedEvent.EVENT_NAME,
                    new ProjectChangedEvent(projectId, null, null, Boolean.TRUE).toMap());
            response.json(200, result.toMap());
        }
    }

    private void handleUnenrolProject(MockHttpResponse response, String projectId) throws IOException {
        // Read before the projects lock is taken: the started epics are guarded by the control lock.
        int startedEpicCount = startedEpicCounts().getOrDefault(projectId, 0);
        synchronized (projectsLock) {
            EnrolledProject target = null;
            for (var p : enrolledProjects) {
                if (p.projectId().equals(projectId)) {
                    target = p;
                    break;
                }
            }
            if (target == null) {
                sendProjectNotFound(response, projectId);
                return;
            }
            int activeEpics = target.activeEpicsCount() + startedEpicCount;
            if (target.activePlansCount() > 0 || activeEpics > 0) {
                response.json(409, Map.of(
                        KEY_ERROR, "scope_active",
                        KEY_MESSAGE, projectId + " cannot be unenrolled while work runs",
                        "active_plans", target.activePlansCount(),
                        "active_epics", activeEpics
                ));
                return;
            }
            enrolledProjects.removeIf(p -> p.projectId().equals(projectId));
            projectWork.remove(projectId);
            favouriteProjectIds.remove(projectId);
            projectSetupStates.remove(projectId);
            projectNames.remove(projectId);
            identityMarks.forgetProject(projectId);
            synchronized (storeLock) {
                mockStores.remove(projectId);
            }
            broadcastProjectChanged(projectId);
            var body = new LinkedHashMap<String, Object>(
                    new UnenrolResult(UnenrolResult.STATUS_UNENROLLED).toMap());
            body.put(KEY_PROJECT_ID, projectId);
            response.json(200, body);
        }
    }

    private void handleAbandonProjectOnboarding(MockHttpResponse response, String id) throws IOException {
        synchronized (projectsLock) {
            beingAddedProjects.removeIf(b -> b.checkoutPath().contains(id) || (b.abandonLink() != null && b.abandonLink().contains(id)));
            broadcastProjectChanged(id);
            response.json(200, Map.of(KEY_STATUS, STATUS_ABANDONED, "id", id));
        }
    }

    /**
     * Serves a project's onboarding run as the state dialogue reads it ({@code CLI-UC-P-01}): the
     * first call reports the run's current state, a call that names a link advances it. A run of a
     * project that is only being added has no enrolment yet, so its id is the one the caller named.
     *
     * @param request   the setup call
     * @param response  the response to complete
     * @param projectId the project or checkout the run belongs to
     * @throws IOException if the body cannot be read
     */
    private void handleSetupProject(MockHttpRequest request, MockHttpResponse response,
            String projectId) throws IOException {
        var body = readBodyMap(request);
        var linkName = JsonTree.string(body, "link");
        var current = currentProjectSetup(projectId);
        if ("set".equals(linkName) && PROJECT_SETUP_IDENTITY.equals(current)) {
            if (!takeProjectMark(response, projectId, body.get(IdentityMark.MEMBER))) {
                return;
            }
            current = PROJECT_SETUP_COMPLETED;
            synchronized (projectsLock) {
                var updatedList = new ArrayList<EnrolledProject>();
                for (var p : enrolledProjects) {
                    if (p.projectId().equals(projectId)) {
                        updatedList.add(new EnrolledProject(
                                p.projectId(),
                                p.displayName(),
                                p.remoteUrl(),
                                ProjectReadiness.READY,
                                null,
                                Math.max(0, p.needsOperatorCount() - 1),
                                p.activePlansCount(),
                                p.activeEpicsCount(),
                                p.lastActive(),
                                p.isFavourite(),
                                p.isReleased(),
                                null
                        ));
                    } else {
                        updatedList.add(p);
                    }
                }
                enrolledProjects.clear();
                enrolledProjects.addAll(updatedList);
            }
            broadcastEvent(ProjectChangedEvent.EVENT_NAME, new ProjectChangedEvent(projectId, null,
                    ProjectReadiness.READY.value(), null).toMap());
        } else if (linkName != null) {
            if (PROJECT_SETUP_COMPLETED.equals(current) && "rename".equals(linkName)) {
                renameProject(projectId, JsonTree.string(body, KEY_VALUE_NAME));
            }
            current = ProjectSetupStates.after(current, linkName);
        }
        projectSetupStates.put(projectId, current);
        response.json(200, projectSetupState(projectId, current));
    }

    /** A project that is ready stands at its resting state, every other one at its identity. */
    private String currentProjectSetup(String projectId) {
        var recorded = projectSetupStates.get(projectId);
        if (recorded != null) {
            return recorded;
        }
        synchronized (projectsLock) {
            return enrolledProjects.stream().anyMatch(project -> project.projectId().equals(projectId)
                    && project.readiness() == ProjectReadiness.READY) ? PROJECT_SETUP_COMPLETED : PROJECT_SETUP_IDENTITY;
        }
    }

    private void renameProject(String projectId, @Nullable String name) {
        if (name == null || name.isBlank()) {
            return;
        }
        projectNames.put(projectId, name);
        synchronized (projectsLock) {
            enrolledProjects.replaceAll(p -> p.projectId().equals(projectId)
                    ? new EnrolledProject(p.projectId(), name, p.remoteUrl(), p.readiness(), p.setupNeedsSummary(),
                    p.needsOperatorCount(), p.activePlansCount(), p.activeEpicsCount(), p.lastActive(),
                    p.isFavourite(), p.isReleased(), p.mark())
                    : p);
        }
        broadcastProjectChanged(projectId);
    }

    private Map<String, Object> projectSetupState(String projectId, String stateId) {
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_PROJECT_ID, projectId);
        body.put(KEY_STATE, stateId);
        body.put(KEY_TOTAL_STEPS, 10);
        if (PROJECT_SETUP_COMPLETED.equals(stateId)) {
            body.put(KEY_STEP, 10);
            synchronized (projectsLock) {
                body.put(FIXTURE_SUMMARY, enrolledProjects.stream().filter(p -> p.projectId().equals(projectId))
                        .map(EnrolledProject::displayName).findFirst().orElse(projectId) + PROJECT_SETUP_READY_SUFFIX);
            }
            body.put(KEY_LINKS, ProjectSetupStates.links(stateId, PREFIX_PROJECTS + projectId + SEGMENT_SETUP));
            return body;
        }
        if (!PROJECT_SETUP_IDENTITY.equals(stateId)) {
            body.put(KEY_STEP, ProjectSetupStates.stepOf(stateId));
            body.putAll(ProjectSetupStates.facts(stateId));
            body.put(KEY_LINKS, ProjectSetupStates.links(stateId, PREFIX_PROJECTS + projectId + SEGMENT_SETUP));
            return body;
        }
        body.put(KEY_STEP, 2);
        body.put("id", projectId);
        body.put("name", displayNameOf(projectId));
        body.put(KEY_PILOT, false);
        body.put(KEY_LINKS, Map.of("set", Map.of(KEY_HREF,
                PREFIX_PROJECTS + projectId + SEGMENT_SETUP, KEY_METHOD, METHOD_POST,
                OperatorLink.FIELD_PRESELECTED, true)));
        return body;
    }

    private String displayNameOf(String projectId) {
        synchronized (projectsLock) {
            return enrolledProjects.stream()
                    .filter(project -> project.projectId().equals(projectId))
                    .map(EnrolledProject::displayName)
                    .findFirst()
                    .orElse(projectId);
        }
    }

    private boolean handleSystemRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var path = request.path();
        var method = request.method();

        if ("GET".equals(method) && PATH_SYSTEM.equals(path)) {
            handleGetSystem(request, response);
            return true;
        }
        if ("GET".equals(method) && "/api/v1/system/release-notes".equals(path)) {
            handleGetReleaseNotes(request, response);
            return true;
        }
        if (handleRuntimeLifecycleRoutes(request, response, isWeb)) {
            return true;
        }
        return handleCleanupRoutes(request, response, isWeb);
    }

    /** Answers the stop and upgrade acts of the runtime; false when the request is none of them. */
    private boolean handleRuntimeLifecycleRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var path = request.path();
        var method = request.method();
        var isStop = "/api/v1/operator/runtime/stop".equals(path);
        if (METHOD_POST.equals(method) && isStop) {
            handlePostStopRuntime(request, response, isWeb);
            return true;
        }
        if (METHOD_DELETE.equals(method) && isStop) {
            handleDeleteStopRuntime(response);
            return true;
        }
        if (METHOD_POST.equals(method) && "/api/v1/operator/runtime/upgrade".equals(path)) {
            handlePostUpgradeRuntime(request, response, isWeb);
            return true;
        }
        if (METHOD_DELETE.equals(method) && "/api/v1/operator/runtime/upgrade".equals(path)) {
            handleDeleteUpgradeRuntime(response);
            return true;
        }
        if (METHOD_POST.equals(method) && "/api/v1/operator/runtime/upgrade/check".equals(path)) {
            handleCheckUpgradeRuntime(response);
            return true;
        }
        return false;
    }

    /** Answers the cleanup reads and the decisions on a cleanup job; false when the request is none of them. */
    private boolean handleCleanupRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        var path = request.path();
        var method = request.method();
        if ("GET".equals(method) && "/api/v1/system/cleanup".equals(path)) {
            handleGetCleanup(response);
            return true;
        }
        if ("GET".equals(method) && "/api/v1/system/cleanup/kept".equals(path)) {
            handleGetKeptCleanup(request, response);
            return true;
        }
        if ("PUT".equals(method) && "/api/v1/system/cleanup/kept".equals(path)) {
            handlePutKeptCleanup(request, response);
            return true;
        }
        if (path.startsWith(PATH_SYSTEM_CLEANUP) && METHOD_POST.equals(method)) {
            var sub = path.substring(PATH_SYSTEM_CLEANUP.length());
            if (sub.endsWith(SEGMENT_DELETE)) {
                var jobId = sub.substring(0, sub.length() - SEGMENT_DELETE.length());
                handleDeleteCleanupJob(request, response, jobId, isWeb);
                return true;
            }
            if (sub.endsWith(SEGMENT_REMIND)) {
                var jobId = sub.substring(0, sub.length() - SEGMENT_REMIND.length());
                handleRemindCleanupJob(response, jobId, isWeb);
                return true;
            }
            if (sub.endsWith(SEGMENT_IGNORE)) {
                var jobId = sub.substring(0, sub.length() - SEGMENT_IGNORE.length());
                handleIgnoreCleanupJob(response, jobId, isWeb);
                return true;
            }
        }
        return false;
    }

    private void handleGetSystem(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var query = Objects.requireNonNullElse(request.query(), "");
        Map<String, Object> snapshotFixture;
        List<DiskState> disks;
        CleanupSummary cleanupSummary;
        synchronized (systemLock) {
            snapshotFixture = systemSnapshotFixture;
            disks = systemDisks;
            var hasOpenJob = activeCleanupJob != null && activeCleanupJob.isOpen();
            cleanupSummary = hasOpenJob
                    ? activeCleanupJob.summary()
                    : new CleanupSummary(0, 0, 0, 0, 0, 0L, keptItems.size(), SWEEP_TODAY, SWEEP_TOMORROW);
        }
        if (snapshotFixture != null && query.isBlank()) {
            var copy = new LinkedHashMap<>(snapshotFixture);
            copy.put("cleanup", cleanupSummary.toMap());
            response.json(200, copy);
            return;
        }
        SystemWindow window = SystemWindow.HOUR;
        String projectFilter = null;
        for (var part : query.split("&")) {
            if (part.startsWith("window=")) {
                window = SystemWindow.fromValue(part.substring("window=".length()));
            } else if (part.startsWith(QUERY_PROJECT_PREFIX)) {
                projectFilter = part.substring(QUERY_PROJECT_PREFIX.length());
            }
        }
        if (".".equals(projectFilter)) {
            projectFilter = CONST_PM_MCP_CLIENTS;
        }

        var runtimeMetrics = new RuntimeMetrics(
                "0.9.1",
                "2026-10-02 (a1b2c3d)",
                "today 08:14",
                22320L,
                432013312L,
                1073741824L,
                713031680L,
                4.0,
                2469606195L,
                40802189312L,
                "13:40",
                true,
                "127.0.0.1:" + effectiveWebPort(),
                lanListenerOn ? CONST_LAN_HOST + ":" + lanListenerPort : "off",
                2,
                0,
                null,
                RUNTIME_VERSION,
                "2026-10-16",
                "today 08:14",
                "/api/v1/system/release-notes?version=0.10.0",
                true,
                null,
                disks
        );

        Map<String, Integer> plansByState;
        Map<String, Integer> epicsByState;
        int tasksRunning;
        int tasksQueued;
        int activeProjects;
        if (projectFilter != null && !projectFilter.isBlank()) {
            plansByState = Map.of(ACTIVITY_RUNNING, 2, STATE_WAITING_FOR_YOU, 1);
            epicsByState = Map.of(ACTIVITY_RUNNING, 1);
            tasksRunning = 2;
            tasksQueued = 3;
            activeProjects = 1;
        } else {
            plansByState = Map.of(ACTIVITY_RUNNING, 3, STATE_WAITING_FOR_YOU, 1, STATUS_HELD, 1, ACTIVITY_PAUSED, 2);
            epicsByState = Map.of(ACTIVITY_RUNNING, 1, STATE_WAITING_FOR_YOU, 1);
            tasksRunning = 4;
            tasksQueued = 6;
            activeProjects = 3;
        }
        var workMetrics = new WorkMetrics(plansByState, epicsByState, tasksRunning, tasksQueued, activeProjects, List.of());

        var workers = List.of(
                new WorkerMetric(ROLE_PLANNER, CONST_CLAUDE, "opus-4.5", WorkerState.BUSY, CONST_FIX_RELAY),
                new WorkerMetric(ROLE_IMPLEMENTER, CONST_CLAUDE, CONST_SONNET, WorkerState.BUSY, CONST_RELAY_DOCS),
                new WorkerMetric(ROLE_IMPLEMENTER, "codex", "gpt-5", WorkerState.IDLE, null),
                new WorkerMetric(ROLE_IMPLEMENTER, CONST_CLAUDE, CONST_SONNET, WorkerState.BUSY, ITEM_TOKEN_USAGE),
                new WorkerMetric(ROLE_REVIEWER, CONST_CLAUDE, CONST_SONNET, WorkerState.IDLE, null)
        );

        var jobs = Map.<String, Object>of(
                "build", Map.of("slots_used", 1, "slots_total", 2, "queued", 1),
                "test", Map.of("slots_used", 0, "slots_total", 1, "queued", 0),
                "locks_held", 3,
                // Mock-only: the holders of the locks, which the specification of the runtime does not name yet.
                "locks", List.of(
                Map.of(KEY_KIND, CLEANUP_KIND_PLAN, KEY_TITLE, CONST_FIX_RELAY, KEY_PROJECT, CONST_PM_MCP_CLIENTS,
                        KEY_LOCK_SINCE, "today 13:58"),
                Map.of(KEY_KIND, CLEANUP_KIND_EPIC, KEY_TITLE, CONST_RELAY_HARDENING, KEY_PROJECT, CONST_PM_MCP_CLIENTS,
                        KEY_LOCK_SINCE, "today 12:10"),
                Map.of(KEY_KIND, "workspace", KEY_TITLE, CONST_PM_MCP_CORE, KEY_LOCK_SINCE, "today 13:40"))
        );

        List<ModelMetric> models;
        switch (window) {
            case TODAY -> models = List.of(
                    new ModelMetric(MODEL_CLAUDE_OPUS_45, ROLE_PLANNER, 164, 7890000L, 7420000L, 470000L, 1, 3, false, 0),
                    new ModelMetric(MODEL_CLAUDE_SONNET_45, ROLE_IMPLEMENTER, 430, 13150000L, 11650000L, 1500000L, 0, 2, false, 0),
                    new ModelMetric(MODEL_CODEX_GPT_5, ROLE_IMPLEMENTER, 48, 0L, 0L, 0L, 3, 0, true, 48)
            );
            case SEVEN_DAYS -> models = List.of(
                    new ModelMetric(MODEL_CLAUDE_OPUS_45, ROLE_PLANNER, 980, 48200000L, 45300000L, 2900000L, 4, 15, false, 0),
                    new ModelMetric(MODEL_CLAUDE_SONNET_45, ROLE_IMPLEMENTER, 2840, 86700000L, 76800000L, 9900000L, 2, 8, false, 0),
                    new ModelMetric(MODEL_CODEX_GPT_5, ROLE_IMPLEMENTER, 310, 0L, 0L, 0L, 12, 1, true, 310)
            );
            default -> models = List.of(
                    new ModelMetric(MODEL_CLAUDE_OPUS_45, ROLE_PLANNER, 42, 2020000L, 1900000L, 120000L, 0, 1, false, 0),
                    new ModelMetric(MODEL_CLAUDE_SONNET_45, ROLE_IMPLEMENTER, 118, 3610000L, 3200000L, 410000L, 0, 0, false, 0),
                    new ModelMetric(MODEL_CODEX_GPT_5, ROLE_IMPLEMENTER, 12, 0L, 0L, 0L, 1, 0, true, 12)
            );
        }

        var snapshot = new SystemSnapshot(runtimeMetrics, workMetrics, workers, jobs, models, cleanupSummary, window, projectFilter);
        response.json(200, snapshot.toMap());
    }

    private void handleGetReleaseNotes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        String version = RUNTIME_VERSION;
        var queryString = request.query();
        if (queryString != null) {
            for (var part : queryString.split("&")) {
                if (part.startsWith("version=")) {
                    version = part.substring("version=".length());
                }
            }
        }
        if (RUNTIME_VERSION.equals(version) || version.isBlank()) {
            String notes = """
                    pm-mcpd 0.10.0 Release Notes

                    Highlights:
                    - System overview and runtime lifecycle controls (stop, restart, drain, upgrade).
                    - Automated and interactive cleanup of ended work history.
                    - Granular token metrics per model and role.
                    - Improved network listener isolation and paired devices management.
                    """;
            response.send(200, "text/plain; charset=utf-8", notes);
        } else {
            // An unknown version is an unknown target of the catalogue.
            response.json(404, Map.of(KEY_ERROR, ApiErrorCode.TARGET_NOT_FOUND.wire(), KEY_MESSAGE, "No release notes available for version: " + version));
        }
    }

    /** The when and then of a stop request, each defaulted when the body leaves it out. */
    private record StopRequest(String when, String then) {
    }

    /** Reads a stop request's when and then; a missing, blank or refused member keeps drain and exit. */
    private static StopRequest readStopRequest(MockHttpRequest request) {
        String when = "drain";
        String thenVal = "exit";
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                if (parsed != null) {
                    when = nonBlankOr(JsonTree.string(parsed, "when"), when);
                    thenVal = nonBlankOr(JsonTree.string(parsed, "then"), thenVal);
                }
            }
            catch (IOException _) {
                // A body the parser refuses leaves the defaults in place.
            }
        }
        return new StopRequest(when, thenVal);
    }

    private static String nonBlankOr(@Nullable String value, String fallback) {
        return value != null && !value.isBlank() ? value : fallback;
    }

    private void handlePostStopRuntime(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var stopRequest = readStopRequest(request);
        var when = stopRequest.when();
        var thenVal = stopRequest.then();

        // Only systemLock is taken here: the drain's steps live in drainTasks, so the stop never
        // takes the engine monitor while it holds systemLock (see systemLock's lock order).
        var stopNow = "now".equalsIgnoreCase(when);
        Map<String, Object> stopNowBody = null;
        synchronized (systemLock) {
            if (stopNow) {
                stopNowBody = executeStopNow(thenVal);
            } else {
                executeDrain(response, isWeb, thenVal);
            }
        }
        if (stopNowBody != null) {
            // Outside systemLock: the scenario's move takes the engine monitor (see the lock order).
            // A restart runs again at once, so the state's stop_now link to a stopped state is not taken.
            if (!THEN_RESTART.equalsIgnoreCase(stopRequest.then())) {
                followStopNowLink(request);
            }
            response.json(200, stopNowBody);
        }
    }

    private Map<String, Object> executeStopNow(String thenVal) {
        var restart = THEN_RESTART.equalsIgnoreCase(thenVal);
        cancelDrainTasks();
        drainGeneration.incrementAndGet();
        drainingBy = null;
        canWithdrawStop = false;
        drainRemainingItems.set(List.of());
        lifecycleState = restart ? RuntimeLifecycleState.RUNNING : RuntimeLifecycleState.STOPPING;
        broadcastEvent(EVENT_RUNTIME_STOPPING, Map.of(KEY_THEN, thenVal));
        var state = restart ? ACTIVITY_RUNNING : LIFECYCLE_STOPPING;
        return Map.of(
                KEY_STATUS, state,
                KEY_STATE, state,
                KEY_LIFECYCLE_STATE, state,
                KEY_THEN, thenVal
        );
    }

    private void executeDrain(MockHttpResponse response, boolean isWeb, String thenVal) throws IOException {
        var repeated = lifecycleState == RuntimeLifecycleState.DRAINING;
        cancelDrainTasks();
        lifecycleState = RuntimeLifecycleState.DRAINING;
        if (!repeated) {
            canWithdrawStop = true;
        }
        if (!repeated || drainingBy == null) {
            drainingBy = isWeb ? ACTOR_WEB_APP : ACTOR_CONSOLE;
        }
        drainThen = THEN_RESTART.equalsIgnoreCase(thenVal) ? THEN_RESTART : THEN_EXIT;
        var generation = drainGeneration.incrementAndGet();
        var facts = stateFacts(currentStateId.get());
        var declared = facts != null ? drainItemNames(facts) : List.<String>of();
        var drainItems = declared.isEmpty()
                ? List.of(
                "execute task of fix-relay",
                "build of fix-relay",
                "task of relay-metrics",
                "plan relay-auth-v2"
        )
                : declared;
        drainRemainingItems.set(drainItems);
        var by = Objects.requireNonNull(drainingBy);
        var withdrawable = canWithdrawStop;
        broadcastEvent(EVENT_RUNTIME_DRAINING, drainingEvent(generation));
        response.json(200, Map.of(
                KEY_STATUS, LIFECYCLE_DRAINING,
                KEY_STATE, LIFECYCLE_DRAINING,
                KEY_DRAINING_BY, by,
                KEY_REMAINING_ITEMS, drainItems,
                KEY_REMAINING_WORK_COUNT, drainItems.size(),
                KEY_CAN_WITHDRAW, withdrawable
        ));
        scheduleDrainShrink(drainItems.size());
    }

    /**
     * Moves the scenario on as the stop-now act of the current state declares: a state that offers
     * a stop act whose parameters carry {@code when=now} names the state the stopped runtime is in
     * ({@code next} of its link), so the handler, the advertised act and the scenario agree. A state
     * that offers no such act stays where it is.
     *
     * <p>The scenario loader guarantees what this reads: the current state is always one the
     * scenario declares (every start, {@code next} and {@code goToState} target is checked), its
     * representation decodes as an operator state whose every advertised link is an object with an
     * id, a method and an href, and every advertised link has a scenario link of the same id.
     *
     * @param request the stop request
     */
    private void followStopNowLink(MockHttpRequest request) {
        synchronized (this) {
            var state = Objects.requireNonNull(currentScenario.get().state(currentStateId.get()));
            var representation = Objects.requireNonNull(JsonTree.asObject(state.representation()));
            var links = JsonTree.asArray(representation.get(KEY_LINKS));
            if (links == null) {
                return;
            }
            for (var element : links) {
                var link = Objects.requireNonNull(JsonTree.asObject(element));
                var params = JsonTree.object(link, KEY_PARAMS);
                if (request.path().equals(JsonTree.string(link, KEY_HREF))
                        && request.method().equalsIgnoreCase(JsonTree.string(link, KEY_METHOD))
                        && params != null && "now".equalsIgnoreCase(JsonTree.string(params, "when"))) {
                    var linkId = Objects.requireNonNull(JsonTree.string(link, "id"));
                    transitionTo(Objects.requireNonNull(state.links().get(linkId)).next());
                    return;
                }
            }
        }
    }

    /**
     * The drain as its event tells it: who asked, whether it can be withdrawn and what follows, the
     * catalogue's members. What the drain still waits for is no member of the event: a client reads
     * the status resource for it. The drain's generation and the items stay with the mock, which
     * drops an event of a drain that is over and keeps its status list in step. Call under the system lock.
     *
     * @param generation the drain the event belongs to
     * @return {@code runtime.draining} as it travels through the mock
     */
    private Map<String, Object> drainingEvent(long generation) {
        var signal = drainingBy != null && drainingBy.contains("signal");
        return CatalogueEvents.withOwn(
                new RuntimeDrainingEvent(signal ? "signal" : OPERATOR_FIELD, canWithdrawStop, drainThen, null).toMap(),
                Map.of(KEY_DRAIN_GENERATION, generation, KEY_REMAINING_ITEMS, drainRemainingItems.get()));
    }

    /**
     * Lets the work of a drain finish one item at a time: each step re-emits the shorter list, as
     * the runtime does when a running task or a job ends. The steps are the drain's own tasks, kept
     * apart from the state's, so a withdraw or a new drain cancels them and nothing else.
     *
     * @param items the number of items the drain runs
     */
    private void scheduleDrainShrink(int items) {
        synchronized (systemLock) {
            var generation = drainGeneration.get();
            for (var seconds = 1; seconds <= items; seconds++) {
                drainTasks.add(scheduler.schedule(() -> shrinkDrain(generation), seconds, TimeUnit.SECONDS));
            }
        }
    }

    /**
     * Removes the first item the drain still runs and reports the shorter list; the step that removes
     * the last item ends the drain instead (see {@link #endDrain()}).
     *
     * <p>Package-private so the mock's own tests can finish an item without waiting on the clock.
     */
    void shrinkDrain() {
        shrinkDrain(drainGeneration.get());
    }

    /**
     * @param generation the drain the callback was scheduled for; a withdrawn or replaced drain
     *                   moves the generation on, so its callbacks leave the new drain alone
     */
    private void shrinkDrain(long generation) {
        synchronized (systemLock) {
            if (generation != drainGeneration.get()
                    || lifecycleState != RuntimeLifecycleState.DRAINING
                    || drainRemainingItems.get().isEmpty()) {
                return;
            }
            var next = new ArrayList<>(drainRemainingItems.get());
            next.removeFirst();
            drainRemainingItems.set(List.copyOf(next));
            if (next.isEmpty()) {
                endDrain();
                return;
            }
            broadcastEvent(EVENT_RUNTIME_DRAINING, drainingEvent(generation));
        }
    }

    /**
     * Ends a drain whose last item ended: the runtime leaves {@code draining} for the state the stop
     * named, {@code stopped} for a drain that ends in an exit and {@code running} again for a restart,
     * whose successor runs on the same release (doc/design/shared/system.adoc#draining). The drain's
     * generation moves on, so a step or an event of it that is still on its way finds it gone.
     * Called under {@link #systemLock}.
     */
    private void endDrain() {
        var then = drainThen;
        lifecycleState = THEN_RESTART.equals(then) ? RuntimeLifecycleState.RUNNING : RuntimeLifecycleState.STOPPED;
        drainingBy = null;
        canWithdrawStop = false;
        drainRemainingItems.set(List.of());
        drainGeneration.incrementAndGet();
        cancelDrainTasks();
        broadcastEvent(EVENT_RUNTIME_STOPPING, Map.of(KEY_THEN, then));
    }

    /**
     * Withdraws a drain the operator asked (runtime-lifecycle/01-startup-recovery-drain.adoc#withdraw-drain).
     * A drain the state marks as not withdrawable, a drain of a signal, is refused {@code not_withdrawable}
     * with the line {@code operator.system.signal_drain}; a runtime that has begun to stop is refused
     * {@code not_withdrawable} with {@code system.stopping.too_late}; with nothing draining there is no act.
     * A withdraw ends the drain's own steps only; the state's events and its auto transition run on.
     */
    private void handleDeleteStopRuntime(MockHttpResponse response) throws IOException {
        // Only systemLock is taken here, as for the stop itself (see systemLock's lock order).
        synchronized (systemLock) {
            if (lifecycleState == RuntimeLifecycleState.DRAINING && !canWithdrawStop) {
                response.json(409, notWithdrawable("operator.system.signal_drain",
                        "The drain was started by a signal; it cannot be withdrawn"));
            } else if (lifecycleState == RuntimeLifecycleState.STOPPING) {
                response.json(409, notWithdrawable("system.stopping.too_late",
                        "The runtime has begun to stop; the drain can no longer be withdrawn"));
            } else if (lifecycleState == RuntimeLifecycleState.DRAINING) {
                lifecycleState = RuntimeLifecycleState.RUNNING;
                cancelDrainTasks();
                drainingBy = null;
                canWithdrawStop = false;
                drainThen = THEN_EXIT;
                drainGeneration.incrementAndGet();
                drainRemainingItems.set(List.of());
                broadcastEvent(EventName.RUNTIME_DRAIN_WITHDRAWN.wire(), Map.of());
                response.json(200, Map.of(
                        KEY_STATUS, OUTCOME_WITHDRAWN,
                        KEY_LIFECYCLE_STATE, ACTIVITY_RUNNING
                ));
            } else {
                response.json(409, Map.of(
                        KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                        KEY_MESSAGE, "Cannot withdraw stop: runtime is not draining"
                ));
            }
        }
    }

    /**
     * @param key     the message key of the line the client prints for the refusal
     * @param message the refusal for a log
     * @return the body of a {@code not_withdrawable} refusal, its detail a message key
     */
    private static Map<String, Object> notWithdrawable(String key, String message) {
        return Map.of(
                KEY_ERROR, ApiErrorCode.NOT_WITHDRAWABLE.wire(),
                KEY_MESSAGE, message,
                "detail", OperatorText.ofKey(key).toMap());
    }

    /**
     * Starts the operator's upgrade. A request that carries {@code remember: true} remembers the consent
     * {@code install_release} with the channel of the request
     * (runtime-lifecycle/01-startup-recovery-drain.adoc#unattended-upgrade); without it nothing is
     * remembered.
     */
    private void handlePostUpgradeRuntime(MockHttpRequest request, MockHttpResponse response, boolean isWeb)
            throws IOException {
        String targetVersion = RUNTIME_VERSION;
        var remember = false;
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                if (parsed != null) {
                    var v = JsonTree.string(parsed, FIELD_VERSION);
                    if (v != null && !v.isBlank()) {
                        targetVersion = v;
                    }
                    remember = Boolean.TRUE.equals(JsonTree.bool(parsed, KEY_REMEMBER));
                }
            }
            catch (IOException _) {
                // A body the parser refuses leaves the defaults in place.
            }
        }
        if (remember) {
            // Before the system lock and never under it: the consents are the onboarding lock's.
            rememberConsent(ConsentKind.INSTALL_RELEASE, null, consentChannel(isWeb));
        }
        synchronized (systemLock) {
            lifecycleState = RuntimeLifecycleState.UPGRADING;
            upgradeStep = "fetching";
            // The upgrade's first step of the catalogue; the act that withdraws it is offered while it runs.
            broadcastEvent(EventName.RUNTIME_UPGRADING.wire(), Map.of(
                    FIELD_VERSION, targetVersion,
                    "step", "fetching",
                    "withdrawable", true
            ));
            response.json(200, Map.of(
                    KEY_STATUS, LIFECYCLE_UPGRADING,
                    KEY_STATE, LIFECYCLE_UPGRADING,
                    FIELD_VERSION, targetVersion
            ));
        }
    }

    private void handleDeleteUpgradeRuntime(MockHttpResponse response) throws IOException {
        synchronized (systemLock) {
            if (lifecycleState == RuntimeLifecycleState.UPGRADING) {
                lifecycleState = RuntimeLifecycleState.RUNNING;
                upgradeStep = null;
                response.json(200, Map.of(
                        KEY_STATUS, OUTCOME_WITHDRAWN,
                        KEY_LIFECYCLE_STATE, ACTIVITY_RUNNING
                ));
            } else {
                response.json(409, Map.of(
                        KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                        KEY_MESSAGE, "Cannot withdraw upgrade: runtime is not upgrading"
                ));
            }
        }
    }

    private void handleCheckUpgradeRuntime(MockHttpResponse response) throws IOException {
        response.json(200, Map.of(
                FIELD_VERSION, RUNTIME_VERSION,
                "available", true,
                "release_date", "2026-10-16",
                "release_notes_url", "/api/v1/system/release-notes?version=0.10.0"
        ));
    }

    private void handleGetCleanup(MockHttpResponse response) throws IOException {
        synchronized (systemLock) {
            if (activeCleanupJob != null) {
                // The resource carries the job in each of its four states (its links only while it
                // is open), beside the durations in force, the kept count and the residue
                // (cleanup.adoc#requests).
                var resp = new LinkedHashMap<>(activeCleanupJob.toMap());
                if (activeCleanupJob.state() != CleanupJobState.OPEN) {
                    resp.put(KEY_LINKS, Map.of());
                    resp.put("next_check_at", SWEEP_TOMORROW);
                }
                resp.put(KEY_KEPT_COUNT, keptItems.size());
                resp.put(FIXTURE_DURATIONS, cleanupDurations.get().toMap());
                resp.put(FIXTURE_RESIDUE, cleanupResidues.stream().map(CleanupResidue::toMap).toList());
                response.json(200, resp);
            } else {
                var resp = new LinkedHashMap<String, Object>();
                resp.put("open", false);
                resp.put("next_check_at", SWEEP_TOMORROW);
                resp.put(KEY_KEPT_COUNT, keptItems.size());
                resp.put(FIXTURE_DURATIONS, cleanupDurations.get().toMap());
                resp.put(FIXTURE_RESIDUE, cleanupResidues.stream().map(CleanupResidue::toMap).toList());
                response.json(200, resp);
            }
        }
    }

    /**
     * @param job the job another request decided before the current one
     * @return the refusal of a decision on a job already decided, naming the decision and who took it
     */
    private Map<String, Object> alreadyDecidedCleanup(CleanupJob job) {
        var decision = alreadyDecidedLink(job);
        var who = cleanupDecisionWho != null ? cleanupDecisionWho : ACTOR_CONSOLE;
        var body = new LinkedHashMap<String, Object>();
        body.put(KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire());
        body.put(KEY_MESSAGE, "The cleanup job was already decided");
        body.put(CONST_DECISION, decision);
        body.put("who", who);
        body.put(KEY_JOB_ID, job.jobId());
        return body;
    }

    private String alreadyDecidedLink(CleanupJob job) {
        if (cleanupDecision != null) {
            return cleanupDecision;
        }
        if (job.state() == CleanupJobState.POSTPONED) {
            return LINK_REMIND;
        }
        if (job.state() == CleanupJobState.DONE) {
            return LINK_IGNORE;
        }
        return LINK_DELETE;
    }

    private void handleDeleteCleanupJob(MockHttpRequest request, MockHttpResponse response, String jobId, boolean isWeb) throws IOException {
        synchronized (systemLock) {
            // A runtime that drains, stops or has stopped (a drain that ended in an exit) starts
            // nothing new, a cleanup deletion included.
            if (lifecycleState == RuntimeLifecycleState.DRAINING || lifecycleState == RuntimeLifecycleState.STOPPING
                    || lifecycleState == RuntimeLifecycleState.STOPPED) {
                // A stopping runtime does not offer the act: the catalogue's act_not_available.
                response.json(409, Map.of(
                        KEY_ERROR, ApiErrorCode.ACT_NOT_AVAILABLE.wire(),
                        KEY_MESSAGE, "The runtime is stopping; nothing new starts."
                ));
                return;
            }
            if (activeCleanupJob == null || !activeCleanupJob.jobId().equals(jobId)) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, MESSAGE_CLEANUP_JOB_NOT_FOUND + jobId));
                return;
            }
            if (activeCleanupJob.state() != CleanupJobState.OPEN) {
                response.json(409, alreadyDecidedCleanup(activeCleanupJob));
                return;
            }

            var unchecked = uncheckedCleanupIds(request);
            keepUncheckedCleanupEntries(unchecked, isWeb);

            var adjustedSummary = summaryWithoutUnchecked(activeCleanupJob, unchecked);
            var freedBytes = adjustedSummary.freedBytes();
            var deletedPlans = adjustedSummary.plansCount();
            var deletedEpics = adjustedSummary.epicsCount();
            var deletedLogs = adjustedSummary.logsCount();

            cleanupDecision = LINK_DELETE;
            cleanupDecisionWho = isWeb ? ACTOR_WEB_APP : ACTOR_CONSOLE;
            activeCleanupJob = new CleanupJob(
                    activeCleanupJob.jobId(),
                    CleanupJobState.DONE,
                    activeCleanupJob.dueSince(),
                    adjustedSummary,
                    activeCleanupJob.projectItems(),
                    Map.of()
            );

            broadcastEvent(EVENT_CLEANUP_DECIDED, new CleanupDecidedEvent(jobId, LINK_DELETE, null).toMap());
            broadcastEvent(EventName.CLEANUP_DONE.wire(), Map.of(
                    KEY_JOB_ID, jobId,
                    KEY_DELETED, deletedPlans + deletedEpics + deletedLogs,
                    STATUS_FAILED, 0,
                    "kept", keptItems.size()
            ));

            response.json(200, Map.of(
                    KEY_STATUS, KEY_DELETED,
                    KEY_JOB_ID, jobId,
                    CONST_DECISION, LINK_DELETE,
                    "who", cleanupDecisionWho,
                    FIELD_FREED_BYTES, freedBytes,
                    KEY_KEPT_COUNT, keptItems.size()
            ));
        }
    }

    /** Reads the ids the operator unchecked from a deletion body; a missing or refused body unchecks nothing. */
    private static List<String> uncheckedCleanupIds(MockHttpRequest request) {
        List<String> unchecked = List.of();
        if (request.body().length > 0) {
            try {
                var parsed = JsonTree.asObject(JsonTree.parse(request.body()));
                if (parsed != null && parsed.get("unchecked_ids") instanceof List<?> list) {
                    unchecked = list.stream().map(String::valueOf).toList();
                }
            }
            catch (IOException _) {
                // A body the parser refuses leaves the defaults in place.
            }
        }
        return unchecked;
    }

    /** Keeps every unchecked entry the cleanup knows, recorded as excluded today by the asking client. */
    private void keepUncheckedCleanupEntries(List<String> unchecked, boolean isWeb) {
        for (var un : unchecked) {
            var entry = cleanupEntry(un);
            if (entry != null) {
                keptItems.add(new CleanupKeptItem(un, entry.kind(), entry.title(),
                        KEPT_EXCLUDE, "today", isWeb ? ACTOR_WEB_APP : ACTOR_CONSOLE));
                rememberKeptProject(un);
            }
        }
    }

    /** The job's summary less the size, logs, plans and epics of every unchecked entry. */
    private static CleanupSummary summaryWithoutUnchecked(CleanupJob job, List<String> unchecked) {
        var decided = job.summary();
        var freedBytes = decided.freedBytes();
        var deletedPlans = decided.plansCount();
        var deletedEpics = decided.epicsCount();
        var deletedLogs = decided.logsCount();
        for (var projectItem : job.projectItems()) {
            for (var entry : projectItem.items()) {
                if (!unchecked.contains(entry.id())) {
                    continue;
                }
                freedBytes -= entry.sizeBytes();
                deletedLogs -= entry.logsCount();
                if (CLEANUP_KIND_PLAN.equals(entry.kind())) {
                    deletedPlans--;
                } else if (CLEANUP_KIND_EPIC.equals(entry.kind())) {
                    deletedEpics--;
                }
            }
        }
        return new CleanupSummary(
                deletedPlans,
                deletedEpics,
                deletedLogs,
                decided.reportsCount(),
                decided.projectsCount(),
                freedBytes,
                decided.keptForGoodCount(),
                decided.lastSweepAt(),
                decided.nextCheckAt()
        );
    }

    private void handleRemindCleanupJob(MockHttpResponse response, String jobId, boolean isWeb) throws IOException {
        synchronized (systemLock) {
            if (activeCleanupJob == null || !activeCleanupJob.jobId().equals(jobId)) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, MESSAGE_CLEANUP_JOB_NOT_FOUND + jobId));
                return;
            }
            if (activeCleanupJob.state() != CleanupJobState.OPEN) {
                response.json(409, alreadyDecidedCleanup(activeCleanupJob));
                return;
            }

            cleanupDecision = LINK_REMIND;
            cleanupDecisionWho = isWeb ? ACTOR_WEB_APP : ACTOR_CONSOLE;
            activeCleanupJob = new CleanupJob(
                    activeCleanupJob.jobId(),
                    CleanupJobState.POSTPONED,
                    activeCleanupJob.dueSince(),
                    activeCleanupJob.summary(),
                    activeCleanupJob.projectItems(),
                    Map.of()
            );

            broadcastEvent(EVENT_CLEANUP_DECIDED,
                    new CleanupDecidedEvent(jobId, LINK_REMIND, Instant.parse(CLEANUP_REMIND_AT)).toMap());

            response.json(200, Map.of(
                    KEY_STATUS, "postponed",
                    KEY_JOB_ID, jobId,
                    CONST_DECISION, LINK_REMIND,
                    KEY_REMIND_AFTER_DAYS, cleanupDurations.get().remindAfterDays(),
                    "remind_at", CLEANUP_REMIND_AT
            ));
        }
    }

    private void handleIgnoreCleanupJob(MockHttpResponse response, String jobId, boolean isWeb) throws IOException {
        synchronized (systemLock) {
            if (activeCleanupJob == null || !activeCleanupJob.jobId().equals(jobId)) {
                response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, MESSAGE_CLEANUP_JOB_NOT_FOUND + jobId));
                return;
            }
            if (activeCleanupJob.state() != CleanupJobState.OPEN) {
                response.json(409, alreadyDecidedCleanup(activeCleanupJob));
                return;
            }

            for (var prj : activeCleanupJob.projectItems()) {
                for (var entry : prj.items()) {
                    keptItems.add(new CleanupKeptItem(entry.id(), entry.kind(), entry.title(), KEPT_IGNORE, "today", isWeb ? ACTOR_WEB_APP : ACTOR_CONSOLE));
                    rememberKeptProject(entry.id());
                }
            }

            cleanupDecision = LINK_IGNORE;
            cleanupDecisionWho = isWeb ? ACTOR_WEB_APP : ACTOR_CONSOLE;
            activeCleanupJob = new CleanupJob(
                    activeCleanupJob.jobId(),
                    CleanupJobState.DONE,
                    activeCleanupJob.dueSince(),
                    activeCleanupJob.summary(),
                    activeCleanupJob.projectItems(),
                    Map.of()
            );

            broadcastEvent(EVENT_CLEANUP_DECIDED, new CleanupDecidedEvent(jobId, LINK_IGNORE, null).toMap());

            response.json(200, Map.of(
                    KEY_STATUS, "done",
                    KEY_JOB_ID, jobId,
                    CONST_DECISION, LINK_IGNORE,
                    "who", cleanupDecisionWho,
                    KEY_KEPT_COUNT, keptItems.size()
            ));
        }
    }

    /**
     * @param id the id of an item the operator left out of a delete
     * @return the job's own item entry, or {@code null} when the job carries no such item
     */
    private @Nullable CleanupItemEntry cleanupEntry(String id) {
        if (activeCleanupJob != null) {
            for (var projectItem : activeCleanupJob.projectItems()) {
                for (var entry : projectItem.items()) {
                    if (entry.id().equals(id)) {
                        return entry;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Remembers the project a kept item of the open job belongs to; the group of the unenrolled
     * projects is no project.
     *
     * @param id the id of the item that is kept
     */
    private void rememberKeptProject(String id) {
        if (activeCleanupJob == null) {
            return;
        }
        for (var projectItem : activeCleanupJob.projectItems()) {
            if (CONST_UNENROLLED.equals(projectItem.projectId())) {
                continue;
            }
            for (var entry : projectItem.items()) {
                if (entry.id().equals(id)) {
                    keptProjects.put(id, projectItem.projectId());
                    return;
                }
            }
        }
    }

    /**
     * @param kept a kept item
     * @return the item as the mock serves it: the contract's members and, where the item belongs to
     *         a project, the mock's own {@code project_id}
     */
    private Map<String, Object> keptItemMap(CleanupKeptItem kept) {
        var map = new LinkedHashMap<>(kept.toMap());
        var project = keptProjects.get(kept.id());
        if (project != null) {
            map.put(KEY_PROJECT_ID, project);
        }
        return map;
    }

    private void handleGetKeptCleanup(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var query = Objects.requireNonNullElse(request.query(), "");
        var pageParam = queryParam(query, "page");
        var sizeParam = queryParam(query, "page_size");
        var list = new ArrayList<Map<String, Object>>();
        synchronized (systemLock) {
            for (var k : keptItems) {
                list.add(keptItemMap(k));
            }
        }
        // A page request carries the page object; a plain read keeps the bare list of the contract's
        // array (the terminal client reads the whole list).
        if (pageParam == null) {
            response.json(200, list);
            return;
        }
        var page = Math.max(1, parsePositive(pageParam, 1));
        var pageSize = Math.max(1, parsePositive(sizeParam, 2));
        var fromLong = (long) (page - 1) * pageSize;
        var from = (int) Math.min(list.size(), fromLong);
        var to = (int) Math.min(list.size(), fromLong + pageSize);
        var pageBody = new LinkedHashMap<String, Object>();
        pageBody.put(KEY_ITEMS, list.subList(from, to));
        pageBody.put("page", page);
        pageBody.put("page_size", pageSize);
        pageBody.put("has_more", to < list.size());
        pageBody.put("total", list.size());
        response.json(200, pageBody);
    }

    private static @Nullable String queryParam(@Nullable String query, String name) {
        if (query == null) {
            return null;
        }
        for (var part : query.split("&")) {
            if (part.startsWith(name + "=")) {
                return part.substring(name.length() + 1);
            }
        }
        return null;
    }

    private static int parsePositive(@Nullable String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            var parsed = Integer.parseInt(value);
            return parsed > 0 ? parsed : fallback;
        }
        catch (NumberFormatException _) {
            return fallback;
        }
    }

    private void handlePutKeptCleanup(MockHttpRequest request, MockHttpResponse response) throws IOException {
        List<String> retainedIds = new ArrayList<>();
        if (request.body().length == 0) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "the kept list is the list that stays; item_ids is required"));
            return;
        }
        Map<String, Object> parsed;
        try {
            parsed = JsonTree.asObject(JsonTree.parse(request.body()));
        }
        catch (IOException _) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "the kept list body is no JSON object"));
            return;
        }
        if (parsed == null || parsed.containsKey("all")) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "the kept list is the list that stays; there is no 'all' member"));
            return;
        }
        if (!(parsed.get("item_ids") instanceof List<?> list)) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS, KEY_MESSAGE,
                    "the kept list is the list that stays; item_ids is required"));
            return;
        }
        for (var obj : list) {
            retainedIds.add(String.valueOf(obj));
        }
        var released = 0;
        synchronized (systemLock) {
            var before = keptItems.size();
            keptItems.removeIf(item -> !retainedIds.contains(item.id()));
            keptProjects.keySet().removeIf(id -> !retainedIds.contains(id));
            released = before - keptItems.size();
        }
        var answer = new LinkedHashMap<String, Object>();
        answer.put("released_count", released);
        response.json(200, answer);
    }

    /** @return the current runtime lifecycle state */
    public RuntimeLifecycleState lifecycleState() {
        return lifecycleState;
    }

    /** @return active cleanup job or null */
    public @Nullable CleanupJob activeCleanupJob() {
        synchronized (systemLock) {
            return activeCleanupJob;
        }
    }

    /** @return list of items kept for good */
    public List<CleanupKeptItem> keptItems() {
        synchronized (systemLock) {
            return List.copyOf(keptItems);
        }
    }

    /** @return current cleanup durations */
    public CleanupDurations cleanupDurations() {
        return cleanupDurations.get();
    }

    /** @return current cleanup residue figures */
    public List<CleanupResidue> cleanupResidues() {
        synchronized (systemLock) {
            return List.copyOf(cleanupResidues);
        }
    }

    /**
     * Seeds the open decisions from the active scenario's runtime fixture
     * ({@code facts.runtime.decisions}), so a case state shows its own decisions, waivers, and
     * quorum votes instead of a Java literal.
     */
    private void initDefaultDecisions() {
        synchronized (decisionsLock) {
            openDecisions.clear();
            operatorCreatedDecisions.clear();
            openDecisions.putAll(readDecisionSeeds(startRuntimeFixture()));
        }
    }

    /**
     * Adds an open decision and broadcasts {@code decision.opened}. The decision counts as created by
     * an act, so a later jump that does not declare it closes it for the live clients.
     *
     * @param decision the decision envelope
     * @throws IllegalArgumentException if the decision does not say which scope asked it
     */
    public void addDecisionAndBroadcast(DecisionEnvelope decision) {
        var path = pathOf(decision);
        synchronized (decisionsLock) {
            openDecisions.put(path, decision);
            operatorCreatedDecisions.add(path);
        }
        var opened = new LinkedHashMap<String, Object>();
        var planId = extractPlan(decision);
        if (planId != null) {
            opened.put(KEY_PLAN_ID, planId);
        }
        opened.put(CONST_DECISION, served(decision));
        broadcastDecision(DECISION_OPENED, decision, opened);
    }

    /** Broadcasts an event of a decision with its id, its address and the scope that asked it. */
    private void broadcastDecision(String event, DecisionEnvelope decision, Map<String, Object> members) {
        var payload = namedIn(decision);
        payload.putAll(members);
        broadcastEvent(event, decisionEvent(event, payload));
    }

    /**
     * @param event the decision event's name
     * @param facts what the mock knows of it; its {@code outcome} is the {@code closure} of a close
     * @return the event as it travels through the mock: the address, the revision, the channel of an
     *         answer and the closure of a close as members, everything else as the mock's own
     */
    private static Map<String, Object> decisionEvent(String event, Map<String, Object> facts) {
        var known = new LinkedHashMap<>(facts);
        var outcome = JsonTree.string(known, CONST_OUTCOME);
        if (DECISION_CLOSED.equals(event) && outcome != null) {
            known.putIfAbsent("closure", outcome);
        }
        return CatalogueEvents.sorted(event, known);
    }

    /** What every event of a decision names it by. */
    private static Map<String, Object> namedIn(DecisionEnvelope decision) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put(KEY_ID, decision.id());
        payload.put(KEY_ADDRESS, addressOf(decision));
        payload.put(KEY_REVISION, decision.revision());
        payload.put(EventEnvelope.FIELD_SCOPE, eventScopeOf(decision, scopeIdOf(decision)).toMap());
        return payload;
    }

    private static EventScope eventScopeOf(DecisionEnvelope decision, String scopeId) {
        return switch (decision.scope()) {
            case PLAN -> new EventScope(EventScopeKind.PLAN, scopeId, decision.project());
            case EPIC -> new EventScope(EventScopeKind.EPIC, scopeId, decision.project());
            case ENTRY -> new EventScope(EventScopeKind.ENTRY, scopeId, decision.project());
            case PROJECT_SETUP -> new EventScope(EventScopeKind.WORKSPACE, null, scopeId);
            case MACHINE -> new EventScope(EventScopeKind.MACHINE, null, null);
        };
    }

    /** The decision as the list, its own read and {@code decision.opened} serve it. */
    private static Map<String, Object> served(DecisionEnvelope decision) {
        var map = new LinkedHashMap<String, Object>(decision.toMap());
        var plan = extractPlan(decision);
        if (plan != null) {
            map.put("plan", plan);
        }
        map.put(KEY_PROJECT, extractProject(decision));
        map.put(KEY_ADDRESS, addressOf(decision));
        return map;
    }

    /**
     * @param decision a decision
     * @return the id of the scope that asked it: the one its address names, else the one its fixture says in
     *         its plan, its project or its subject
     * @throws IllegalArgumentException where it says none: such a decision has no path to be read or answered at
     */
    private static String scopeIdOf(DecisionEnvelope decision) {
        var address = decision.address();
        if (address != null && !address.startsWith("/") && address.contains("/")) {
            return address.substring(0, address.lastIndexOf('/'));
        }
        var said = switch (decision.scope()) {
            case PLAN -> extractPlan(decision);
            case PROJECT_SETUP -> decision.project() != null ? decision.project()
                    : afterPrefix(decision.subject(), "setup of ");
            case EPIC -> afterPrefix(decision.subject(), "epic ");
            case ENTRY -> null;
            case MACHINE -> FIELD_MACHINE;
        };
        if (said == null) {
            throw new IllegalArgumentException(DECISION_NAMED + decision.id() + " does not say which "
                    + decision.scope().value() + " asked it");
        }
        return said;
    }

    private static String addressOf(DecisionEnvelope decision) {
        return scopeIdOf(decision) + "/" + decision.id();
    }

    private static String pathOf(DecisionEnvelope decision) {
        return DecisionRoutes.decision(decision.scope(), scopeIdOf(decision), decision.id());
    }

    private static @Nullable String afterPrefix(@Nullable String subject, String prefix) {
        return subject != null && subject.startsWith(prefix) && subject.length() > prefix.length()
                ? subject.substring(prefix.length()).strip()
                : null;
    }

    private static @Nullable String extractPlan(DecisionEnvelope entry) {
        var explicit = entry.plan();
        if (explicit != null && !explicit.isBlank()) {
            return explicit.strip();
        }
        var sub = entry.subject();
        if (sub.startsWith(SUBJECT_PLAN)) {
            return sub.substring(SUBJECT_PLAN.length()).trim();
        }
        return null;
    }

    private static String extractProject(DecisionEnvelope entry) {
        var explicit = entry.project();
        if (explicit != null && !explicit.isBlank()) {
            return explicit.strip();
        }
        var sub = entry.subject();
        if (sub.contains("session-log") || sub.contains(CONST_PM_MCP_CORE)) {
            return CONST_PM_MCP_CORE;
        }
        if (sub.contains(CONST_PLAN_MARSHALL)) {
            return CONST_PLAN_MARSHALL;
        }
        return CONST_PM_MCP_CLIENTS;
    }

    private static String epicNotFound(String epicId) {
        return "Epic not found: " + epicId;
    }

    private static String questionNotFound(String decisionId) {
        return "Question " + decisionId + " not found.";
    }

    private boolean handleDecisionRoutes(MockHttpRequest request, MockHttpResponse response, boolean isWeb) throws IOException {
        var path = request.path();
        var method = request.method();

        if ("GET".equals(method) && DecisionRoutes.LIST.equals(path)) {
            handleListDecisions(request, response, null);
            return true;
        }
        if ("GET".equals(method) && path.startsWith(PATH_PLANS_PREFIX) && path.endsWith(SEGMENT_DECISIONS_ROOT)) {
            var plan = path.substring(PATH_PLANS_PREFIX.length(), path.length() - SEGMENT_DECISIONS_ROOT.length());
            handleListDecisions(request, response, plan);
            return true;
        }
        if (DecisionRoutes.addressIn(path) != null) {
            return "GET".equals(method) && handleDecisionRoute(request, response, path, null, isWeb);
        }
        var slash = path.lastIndexOf('/');
        var act = path.substring(slash + 1);
        return METHOD_POST.equals(method) && DECISION_ACTS.contains(act)
                && DecisionRoutes.addressIn(path.substring(0, slash)) != null
                && handleDecisionRoute(request, response, path.substring(0, slash), act, isWeb);
    }

    /**
     * Reads one decision or acts on it. A decision stands below its own scope only: below another it is unknown.
     *
     * @param path the decision's path
     * @param act  the act on it, or {@code null} for the read
     */
    private boolean handleDecisionRoute(MockHttpRequest request, MockHttpResponse response, String path,
            @Nullable String act, boolean isWeb) throws IOException {
        DecisionEnvelope decision;
        synchronized (decisionsLock) {
            decision = openDecisions.get(path);
        }
        if (decision == null) {
            var asked = Objects.requireNonNull(DecisionRoutes.addressIn(path)).questionId();
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND, KEY_MESSAGE, questionNotFound(asked)));
            return true;
        }
        switch (act) {
            case null -> response.json(200, served(decision));
            case KEY_ANSWER -> handleAnswerDecision(request, response, decision, isWeb);
            case "interpret" -> handleInterpretDecision(request, response, decision.id());
            default -> handleWithdrawDecision(request, response, decision);
        }
        return true;
    }

    /**
     * Refuses an act on another revision than the current one, as the runtime does: the answer was made for a
     * question that no longer stands, so nothing is recorded and the refusal names the current revision.
     *
     * @return whether the act was refused
     */
    private static boolean refusesOlderRevision(MockHttpResponse response, DecisionEnvelope decision, int answered)
            throws IOException {
        if (answered == decision.revision()) {
            return false;
        }
        response.json(ApiErrorCode.CONFLICT.status(), Map.of(KEY_ERROR, ERR_CONFLICT, KEY_REVISION, decision.revision(),
                KEY_MESSAGE, DECISION_NAMED + decision.id() + " has revision " + decision.revision() + " by now."));
        return true;
    }

    /**
     * Closes the decision an act answers or withdraws. Its revision is compared where it is closed: one published
     * since the act was read stays open, and the act is refused as made for the older one.
     *
     * @param shown    the decision as it stood when the act was read
     * @param revision the revision the act names
     * @return the decision closed, or {@code null} when the act was refused
     */
    private @Nullable DecisionEnvelope close(MockHttpResponse response, DecisionEnvelope shown, int revision)
            throws IOException {
        DecisionEnvelope current;
        synchronized (decisionsLock) {
            current = openDecisions.get(pathOf(shown));
            if (current != null && current.revision() == revision) {
                return openDecisions.remove(pathOf(shown));
            }
        }
        if (current == null) {
            response.json(409, Map.of(KEY_ERROR, "already_answered", KEY_MESSAGE,
                    DECISION_NAMED + shown.id() + " is no longer open"));
        } else {
            refusesOlderRevision(response, current, revision);
        }
        return null;
    }

    private void handleListDecisions(MockHttpRequest request, MockHttpResponse response, @Nullable String planFromPath) throws IOException {
        var query = Objects.requireNonNullElse(request.query(), "");
        String planFilter = planFromPath;
        String projectFilter = null;
        for (var part : query.split("&")) {
            if (part.startsWith("plan=")) {
                planFilter = part.substring("plan=".length());
            } else if (part.startsWith(QUERY_PROJECT_PREFIX)) {
                projectFilter = part.substring(QUERY_PROJECT_PREFIX.length());
            }
        }
        if (".".equals(projectFilter)) {
            projectFilter = CONST_PM_MCP_CLIENTS;
        }

        var list = new ArrayList<Map<String, Object>>();
        synchronized (decisionsLock) {
            for (var entry : openDecisions.values()) {
                var itemPlan = extractPlan(entry);
                if (passesDecisionFilters(entry, itemPlan, planFilter, projectFilter)) {
                    list.add(served(entry));
                }
            }
        }
        response.json(200, list);
    }

    /**
     * @return whether an open decision passes the plan and project filters of a list request; a
     *         blank or absent filter passes every decision
     */
    private boolean passesDecisionFilters(DecisionEnvelope entry, @Nullable String itemPlan,
            @Nullable String planFilter, @Nullable String projectFilter) {
        if (planFilter != null && !planFilter.isBlank() && !planFilter.equals(itemPlan)) {
            return false;
        }
        return projectFilter == null || projectFilter.isBlank() || projectFilter.equals(extractProject(entry));
    }

    private void handleAnswerDecision(MockHttpRequest request, MockHttpResponse response, DecisionEnvelope envelope,
            boolean isWeb) throws IOException {
        var decisionId = envelope.id();
        // A body that is no answer object is refused like the runtime does: it never answers the
        // decision with a choice the operator did not make.
        DecisionAnswerRequest answerReq;
        try {
            answerReq = DecisionAnswerRequest.fromJson(request.bodyText());
        } catch (IOException | IllegalArgumentException | IllegalStateException _) {
            response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(),
                    KEY_MESSAGE, "The answer to " + decisionId + " is no answer object."));
            return;
        }
        if (refusesOlderRevision(response, envelope, answerReq.revision())) {
            return;
        }
        // The channel is the listener's, never a request's own default (PLAN-132 D5), and so is the
        // device an answer on the web listener came from.
        answerReq = new DecisionAnswerRequest(answerReq.revision(), answerReq.partAnswers(), answerReq.option(), answerReq.ownWords(),
                answerReq.note(), answerReq.action(), answerReq.reason(), isWeb ? CHANNEL_WEB : CHANNEL_CLI,
                isWeb ? webListenerDevice() : null, answerReq.requestId());

        if (envelope.isWaiver()) {
            handleWaiverAnswer(response, envelope, answerReq);
        } else {
            handleRegularDecisionAnswer(response, envelope, answerReq);
        }
    }

    private void handleWaiverAnswer(MockHttpResponse response, DecisionEnvelope envelope,
            DecisionAnswerRequest answerReq) throws IOException {
        var decisionId = envelope.id();
        var action = answerReq.action() != null ? answerReq.action() : answerReq.option();
        if (ACTION_LATER.equalsIgnoreCase(action) || ACTION_LATER.equalsIgnoreCase(answerReq.option())) {
            response.json(200, Map.of(KEY_STATUS, "open", "id", decisionId));
            return;
        }
        // an action that is not one of the acts, an absent one included, is refused: a waiver is never
        // granted by default
        var normalized = action == null ? "" : action.toLowerCase(Locale.ROOT);
        if (!WAIVER_ACTIONS.contains(normalized)) {
            response.json(400, Map.of(KEY_ERROR, ERR_INVALID_ARGUMENTS,
                    KEY_MESSAGE, "A waiver request is answered by waive, decline or later."));
            return;
        }
        var reason = answerReq.reason();
        if (reason == null || reason.isBlank()) {
            response.json(400, Map.of(KEY_ERROR, "invalid_answer", KEY_MESSAGE, "A reason is required."));
            return;
        }
        var outcome = ACTION_WAIVE.equals(normalized) ? "waived" : "declined";
        var answered = close(response, envelope, answerReq.revision());
        if (answered == null) {
            return;
        }
        broadcastDecision(DECISION_ANSWERED, answered, answeredPayload(outcome + " (" + reason + ")",
                answerReq.channel(), answerReq.device(), extractPlan(answered), answerReq.requestId()));
        broadcastDecision(DECISION_CLOSED, answered, Map.of(
                CONST_OUTCOME, outcome,
                KEY_REASON, reason
        ));
        response.json(200, Map.of(KEY_STATUS, outcome, "id", decisionId, KEY_REASON, reason));
    }

    private void handleRegularDecisionAnswer(MockHttpResponse response, DecisionEnvelope envelope,
            DecisionAnswerRequest answerReq) throws IOException {
        var decisionId = envelope.id();
        var chosen = answerReq.option();
        if (chosen == null && answerReq.ownWords() != null) {
            chosen = answerReq.ownWords();
        }
        if (chosen == null && !answerReq.partAnswers().isEmpty()) {
            chosen = answerReq.partAnswers().values().iterator().next().toString();
        }
        if (ACTION_LATER.equalsIgnoreCase(answerReq.action()) || ACTION_LATER.equalsIgnoreCase(chosen)) {
            response.json(200, Map.of(KEY_STATUS, "open", "id", decisionId));
            return;
        }
        if (chosen == null) {
            // An answer that names no option, no own words, and no part answer chooses nothing: it is
            // refused and the decision stays open, never answered with a made-up first option.
            response.json(ApiErrorCode.INVALID_ARGUMENTS.status(), Map.of(KEY_ERROR,
                    ApiErrorCode.INVALID_ARGUMENTS.wire(), KEY_MESSAGE, "The answer names no option, no own words, and no part answer."));
            return;
        }

        var answered = close(response, envelope, answerReq.revision());
        if (answered == null) {
            return;
        }

        broadcastDecision(DECISION_ANSWERED, answered, answeredPayload(chosen, answerReq.channel(),
                answerReq.device(), extractPlan(answered), answerReq.requestId()));
        broadcastDecision(DECISION_CLOSED, answered, Map.of(
                CONST_OUTCOME, "answered",
                KEY_ANSWER, chosen
        ));
        response.json(200, Map.of(KEY_STATUS, "answered", "id", decisionId, KEY_ANSWER, chosen));
    }

    /**
     * The payload of {@code decision.answered}: the channel is the one the answer carried, and an absent
     * channel stays absent, never read as {@code cli}; the device likewise is written only when the
     * answer carried one, so a client renders an answer without a device through the variant without one.
     * The client's own {@code request_id} is echoed when it sent one, so the answering client attributes
     * the event to its request and every other client reads the answer as one from another channel.
     */
    private static Map<String, Object> answeredPayload(String answer, @Nullable String channel,
            @Nullable String device, @Nullable String planId, @Nullable String requestId) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put(KEY_ANSWER, answer);
        if (planId != null) {
            payload.put(KEY_PLAN_ID, planId);
        }
        if (channel != null) {
            payload.put(KEY_CHANNEL, channel);
        }
        if (device != null) {
            payload.put(KEY_DEVICE, device);
        }
        if (requestId != null) {
            payload.put("request_id", requestId);
        }
        return payload;
    }

    private void handleInterpretDecision(MockHttpRequest request, MockHttpResponse response, String decisionId) throws IOException {
        // A body that is no object is refused like the runtime does, never read as words that pick option 2.
        var map = parseBody(request.body());
        if (map == null) {
            response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(),
                    KEY_MESSAGE, "The words to read for " + decisionId + " are no object."));
            return;
        }
        var words = JsonTree.string(map, "words");
        if (words == null) {
            words = Objects.requireNonNullElse(JsonTree.string(map, "own_words"), "");
        }
        var lower = words.toLowerCase();

        DecisionInterpretation interp;
        if (lower.contains("release/0.9") || lower.contains("provided") || lower.contains("frozen") || lower.contains("untouched")) {
            interp = new DecisionInterpretation(
                    InterpretationType.OPTION_WITH_CONDITION, "2", "release/0.9 stays as it is",
                    "Rebase onto main, provided release/0.9 stays as it is.", null,
                    List.of(DECISION_REBASE, "release/0.9")
            );
        } else if (lower.contains("whatever") || lower.contains(ROLE_REVIEWER) || lower.contains("unclear")) {
            interp = new DecisionInterpretation(
                    InterpretationType.UNCLEAR, null, null, null,
                    "Which reviewer do you mean, and what would they do here: merge main into the branch, or something else?",
                    List.of()
            );
        } else if (lower.contains("neither") || lower.contains("squash")) {
            interp = new DecisionInterpretation(
                    InterpretationType.OWN_OPTION, null, null,
                    "your own answer: squash the branch into one commit on main.", null,
                    List.of("squash the branch into one commit on main")
            );
        } else if (lower.contains("leave") || lower.contains("delegate")) {
            interp = new DecisionInterpretation(
                    InterpretationType.DELEGATION, "2", null,
                    "you leave it to the plan", null,
                    List.of("leave it to the plan")
            );
        } else {
            interp = new DecisionInterpretation(
                    InterpretationType.OPTION, "2", null,
                    REBASE_ONTO_MAIN, null,
                    List.of(words)
            );
        }

        response.json(200, interp.toMap());
    }

    private void handleWithdrawDecision(MockHttpRequest request, MockHttpResponse response, DecisionEnvelope decision)
            throws IOException {
        var decisionId = decision.id();
        var body = parseBody(request.body());
        var revision = body == null ? null : JsonTree.positiveInteger(body, KEY_REVISION);
        if (revision == null) {
            response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(),
                    KEY_MESSAGE, "The withdrawal of " + decisionId + " names no whole revision."));
            return;
        }
        if (refusesOlderRevision(response, decision, revision)) {
            return;
        }
        var removed = close(response, decision, revision);
        if (removed == null) {
            return;
        }

        broadcastDecision(DECISION_CLOSED, removed, Map.of(
                CONST_OUTCOME, OUTCOME_WITHDRAWN,
                KEY_REASON, "none_fits"
        ));

        // When Q-007 is withdrawn, ask anew as Q-009 or replacement
        var replacement = new DecisionEnvelope(
                DECISION_ASKED_ANEW, 1, "Resolve rebase conflict (asked anew)", null, removed.subject(),
                removed.scope(), removed.askingPhase(), removed.askingRole(), removed.blocks(),
                removed.reversibility(), "The role implement asked anew after " + decisionId,
                removed.evidence(), removed.parts(), Instant.now(), false, null, null, null,
                removed.project(), removed.plan(), null,
                scopeIdOf(removed) + "/" + DECISION_ASKED_ANEW
        );
        addDecisionAndBroadcast(replacement);

        response.json(200, Map.of(KEY_STATUS, OUTCOME_WITHDRAWN, "id", decisionId));
    }

    private boolean handleProcessRoutes(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var path = request.path();
        if (!"GET".equals(request.method())) {
            return false;
        }

        var isPlanActivity = path.startsWith(PATH_PLANS_PREFIX) && path.contains(SEGMENT_TASKS) && path.endsWith(SUFFIX_ACTIVITY);
        var isPlanProcess = path.startsWith(PATH_PLANS_PREFIX) && path.endsWith(SUFFIX_PROCESS);
        var isEpicProcess = path.startsWith(PATH_EPICS_PREFIX) && path.endsWith(SUFFIX_PROCESS);

        if (!isPlanActivity && !isPlanProcess && !isEpicProcess) {
            return false;
        }

        // 1. If static route is defined for this exact process path, return it directly
        if (answerStaticProcessRoute(request, response, isPlanProcess, isPlanActivity)) {
            return true;
        }

        if (isPlanActivity && answerPlanActivity(request, response)) {
            return true;
        }
        if (isPlanProcess && answerPlanProcess(path, response)) {
            return true;
        }
        return isEpicProcess && answerEpicProcess(path, response);
    }

    /**
     * Answers a process path a scenario serves by its own route, overlaying a plan's summary entry
     * when the route is the plan's template.
     *
     * @return {@code true} when a response was written
     */
    private boolean answerStaticProcessRoute(MockHttpRequest request, MockHttpResponse response,
            boolean isPlanProcess, boolean isPlanActivity) throws IOException {
        var path = request.path();
        var route = activeRoute("GET", path);
        if (route == null) {
            return false;
        }
        if (isPlanActivity && route.status() >= 200 && route.status() < 300
                && route.representation() instanceof Map<?, ?> activity) {
            answerActivityPage(request, response, activity, null);
            return true;
        }
        if (isPlanProcess && route.representation() instanceof Map<?, ?> planRep) {
            var sub = path.substring(PATH_PLANS_PREFIX.length());
            var planId = sub.substring(0, sub.length() - SUFFIX_PROCESS.length());
            if (!planId.contains("/")) {
                response.json(route.status(), withPlanOverlay(planId, planRep));
                return true;
            }
        }
        response.json(route.status(), route.representation());
        return true;
    }

    /**
     * Answers the dynamic plan task activity: /api/v1/plans/{planId}/tasks/{taskId}/activity. A plan the
     * scenario serves either by its own route or by its plan-list entry exists; any other id is
     * scope_not_found here too.
     *
     * @return {@code true} when a response was written
     */
    private boolean answerPlanActivity(MockHttpRequest request, MockHttpResponse response) throws IOException {
        var parts = request.path().split("/");
        if (parts.length < 7 || !"tasks".equals(parts[5])) {
            return false;
        }
        var planId = parts[4];
        if (!knowsPlan(planId)) {
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND,
                    KEY_MESSAGE, MESSAGE_PLAN_NOT_FOUND + planId));
            return true;
        }
        var taskId = parts[6];
        var defaultRoute = activeRoute("GET", TEMPLATE_ACTIVITY_PATH);
        if (defaultRoute != null && defaultRoute.representation() instanceof Map<?, ?> repMap) {
            answerActivityPage(request, response, repMap, taskId);
            return true;
        }
        return false;
    }

    /**
     * Answers one page of a task's activity journal: the entries after the {@code cursor} the request
     * names, at most {@code limit} of them, with the position of the last one as {@code next_cursor}
     * and whether entries follow it as {@code has_more}. Without a cursor the page begins with the
     * first entry. A cursor that is no position and a limit outside 1 to 200 are refused, never
     * clamped: a client that asks for more than the contract serves has a fault to see.
     *
     * @param request  the request
     * @param response the response
     * @param activity the task's activity as the scenario declares it, whole
     * @param taskId   the task the answer names, or {@code null} to keep the one the scenario names
     * @throws IOException on I/O error
     */
    private static void answerActivityPage(MockHttpRequest request, MockHttpResponse response,
            Map<?, ?> activity, @Nullable String taskId) throws IOException {
        final @Nullable Long cursor;
        final int limit;
        try {
            cursor = activityCursorOf(request);
            limit = activityLimitOf(request);
        } catch (IllegalArgumentException refused) {
            response.json(400, Map.of(KEY_ERROR, ApiErrorCode.INVALID_ARGUMENTS.wire(),
                    KEY_MESSAGE, String.valueOf(refused.getMessage())));
            return;
        }
        var answer = new LinkedHashMap<String, Object>();
        activity.forEach((key, value) -> answer.put(String.valueOf(key), value));
        if (taskId != null) {
            answer.put(KEY_TASK_ID, taskId);
        }
        var after = activityEntriesAfter(activity, cursor);
        var page = after.size() > limit ? after.subList(0, limit) : after;
        answer.put(KEY_ENTRIES, new ArrayList<>(page));
        if (!page.isEmpty()) {
            answer.put(KEY_NEXT_CURSOR, lastActivityPosition(Map.of(KEY_ENTRIES, page)));
        } else if (cursor != null) {
            answer.put(KEY_NEXT_CURSOR, cursor);
        }
        answer.put("has_more", after.size() > page.size());
        response.json(200, answer);
    }

    /**
     * @param activity a task's activity as a scenario declares it
     * @param cursor   the last position the client holds, or {@code null} for none
     * @return the entries after that position, in the journal's order; every entry without a cursor
     */
    static List<Map<String, Object>> activityEntriesAfter(Map<?, ?> activity, @Nullable Long cursor) {
        var after = new ArrayList<Map<String, Object>>();
        if (activity.get(KEY_ENTRIES) instanceof List<?> entries) {
            for (var each : entries) {
                var entry = JsonTree.asObject(each);
                var seq = JsonTree.number(entry, "seq");
                if (entry != null && (cursor == null || seq != null && seq.longValue() > cursor)) {
                    after.add(entry);
                }
            }
        }
        return after;
    }

    /**
     * @param request a request for a task's activity or for its stream
     * @return the last position the client holds, or {@code null} where the request names none
     * @throws IllegalArgumentException if the cursor is no position
     */
    private static @Nullable Long activityCursorOf(MockHttpRequest request) {
        var named = queryValue(request, QUERY_CURSOR);
        if (named == null) {
            return null;
        }
        try {
            var cursor = Long.parseLong(named.trim());
            if (cursor >= 0) {
                return cursor;
            }
        } catch (NumberFormatException _) {
            // Refused below, with the value the request named.
        }
        throw new IllegalArgumentException("cursor is the last seq the client has, not " + named);
    }

    /**
     * @param request a request for a task's activity
     * @return the most entries the page holds: what the request names, or the contract's 200
     * @throws IllegalArgumentException if the limit is no number from 1 to 200
     */
    private static int activityLimitOf(MockHttpRequest request) {
        var named = queryValue(request, "limit");
        if (named == null) {
            return ACTIVITY_PAGE_LIMIT;
        }
        try {
            var limit = Integer.parseInt(named.trim());
            if (limit >= 1 && limit <= ACTIVITY_PAGE_LIMIT) {
                return limit;
            }
        } catch (NumberFormatException _) {
            // Refused below, with the value the request named.
        }
        throw new IllegalArgumentException("limit is 1 to " + ACTIVITY_PAGE_LIMIT + ", not " + named);
    }

    /**
     * Answers the dynamic plan process route: /api/v1/plans/{planId}/process. A plan the scenario
     * serves by its own route is answered before; a listed plan is answered from its summary entry
     * when the template route is active; any other id is scope_not_found.
     *
     * @return {@code true} when a response was written
     */
    private boolean answerPlanProcess(String path, MockHttpResponse response) throws IOException {
        var sub = path.substring(PATH_PLANS_PREFIX.length());
        var planId = sub.substring(0, sub.length() - SUFFIX_PROCESS.length());
        if (planId.contains("/")) {
            return false;
        }
        var summary = planSummary(planId);
        if (summary == null) {
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND,
                    KEY_MESSAGE, MESSAGE_PLAN_NOT_FOUND + planId));
            return true;
        }
        var defaultRoute = activeRoute("GET", "/api/v1/plans/fix-relay/process");
        var template = defaultRoute != null && defaultRoute.representation() instanceof Map<?, ?> rep
                ? rep
                : null;
        response.json(200, withPlanOverlay(planId, synthesizedPlan(template, planId, summary)));
        return true;
    }

    /**
     * Answers the dynamic epic process route: /api/v1/epics/{epicId}/process. An epic the scenario
     * serves by its own process route is answered before; an epic the scenario knows is answered from
     * the template route; any other id is scope_not_found, as the ApiErrorCode catalogue names it.
     *
     * @return {@code true} when a response was written
     */
    private boolean answerEpicProcess(String path, MockHttpResponse response) throws IOException {
        var sub = path.substring(PATH_EPICS_PREFIX.length());
        var epicId = sub.substring(0, sub.length() - SUFFIX_PROCESS.length());
        if (epicId.contains("/")) {
            return false;
        }
        var known = knowsEpic(epicId);
        var defaultRoute = activeRoute("GET", "/api/v1/epics/relay-hardening/process");
        if (known && defaultRoute != null && defaultRoute.representation() instanceof Map<?, ?> repMap) {
            var copy = new LinkedHashMap<String, Object>();
            repMap.forEach((k, v) -> copy.put(String.valueOf(k), v));
            copy.put(KEY_EPIC_ID, epicId);
            copy.put(KEY_TITLE, epicId);
            response.json(200, copy);
            return true;
        }
        // An epic a project's row lists is a link the client draws: it opens from that row.
        if (answerListedEpicProcess(epicId, response)) {
            return true;
        }
        if (!known) {
            response.json(404, Map.of(KEY_ERROR, ERR_SCOPE_NOT_FOUND,
                    KEY_MESSAGE, epicNotFound(epicId)));
            return true;
        }
        return false;
    }

    /**
     * @param epicId the requested epic id
     * @return {@code true} when the scenario serves the epic by a non-error detail route or holds it
     *         among the epics of its control fixture
     */
    private boolean knowsEpic(String epicId) {
        var detailRoute = activeRoute("GET", PATH_EPICS_PREFIX + epicId);
        if (detailRoute != null && detailRoute.status() < 400) {
            return true;
        }
        // an epic a start flow created has no detail route and no control entry, but it exists
        if (startedEpics.containsKey(epicId)) {
            return true;
        }
        // so does an epic the scenario's collection lists without a detail route of its own
        for (var row : rowsOfRoute("GET", PATH_EPICS, KEY_EPICS)) {
            if (epicId.equals(JsonTree.string(row, KEY_ID))) {
                return true;
            }
        }
        synchronized (controlLock) {
            return controlEpics.containsKey(epicId);
        }
    }

    /**
     * @param planId the requested plan id
     * @return {@code true} when the scenario serves the plan by a non-error route or by its summary
     */
    private boolean knowsPlan(String planId) {
        var processRoute = activeRoute("GET", PATH_PLANS_PREFIX + planId + SUFFIX_PROCESS);
        return (processRoute != null && processRoute.status() < 400) || planSummary(planId) != null;
    }

    /**
     * Looks a plan id up in the plan list the active scenario (or its state) serves, among the
     * plans a start flow created in this run, or among the members an epic lists.
     *
     * @param planId the requested plan id
     * @return the plan's summary entry, or {@code null} when the scenario does not serve the id
     */
    private @Nullable Map<String, Object> planSummary(String planId) {
        var started = startedPlans.get(planId);
        if (started != null) {
            var summary = new LinkedHashMap<String, Object>();
            summary.put("id", planId);
            summary.put(KEY_TITLE, started.title());
            summary.put(KEY_PROJECT, started.projectId());
            summary.put(KEY_PHASE, PHASE_EXECUTE);
            summary.put(KEY_STATE, ACTIVITY_RUNNING);
            return summary;
        }
        var listRoute = activeRoute("GET", PATH_PLANS);
        if (listRoute != null && listRoute.representation() instanceof Map<?, ?> list
                && list.get(KEY_PLANS) instanceof List<?> plans) {
            for (var element : plans) {
                var plan = JsonTree.asObject(element);
                if (plan != null && planId.equals(JsonTree.string(plan, "id"))) {
                    return plan;
                }
            }
        }
        var listed = planListedByAProject(planId);
        return listed != null ? listed : planListedByAnEpic(planId);
    }

    /**
     * Looks a plan id up among the rows the fixture's projects list, below their epics too: a row a
     * project lists is a link the client draws, so the plan it names is one the scenario serves.
     *
     * @param planId the requested plan id
     * @return the summary built from the project's row, or {@code null} when no project lists the id
     */
    private @Nullable Map<String, Object> planListedByAProject(String planId) {
        for (var work : projectWork.entrySet()) {
            var summary = planInProject(work.getKey(), work.getValue(), planId);
            if (summary != null) {
                return summary;
            }
        }
        for (var detail : routeProjectDetails()) {
            var summary = planInProject(detail.projectId(), detail.work(), planId);
            if (summary != null) {
                return summary;
            }
        }
        return null;
    }

    private static @Nullable Map<String, Object> planInProject(String projectId, ProjectWork work, String planId) {
        for (var element : work.plans()) {
            var summary = matchingPlanSummary(projectId, element, planId, null, null);
            if (summary != null) {
                return summary;
            }
        }
        for (var epic : work.epics()) {
            var epicId = JsonTree.string(epic, KEY_EPIC_ID);
            var epicTitle = JsonTree.string(epic, KEY_TITLE);
            for (var element : rowsOf(epic, KEY_PLANS)) {
                var summary = matchingPlanSummary(projectId, element, planId, epicId, epicTitle);
                if (summary != null) {
                    return summary;
                }
            }
        }
        return null;
    }

    private static @Nullable Map<String, Object> matchingPlanSummary(String projectId, Object element, String planId,
            @Nullable String enclosingEpicId, @Nullable String enclosingEpicTitle) {
        var row = JsonTree.asObject(element);
        if (row == null || !planId.equals(JsonTree.string(row, KEY_PLAN_ID))) {
            return null;
        }
        return projectRowSummary(projectId, row, planId, enclosingEpicId, enclosingEpicTitle);
    }

    /**
     * @param projectId          the project that lists the plan
     * @param row                the project's row for the plan
     * @param planId             the plan id
     * @param enclosingEpicId    the epic that holds the row, or {@code null} when it lists it itself
     * @param enclosingEpicTitle the holding epic's title, or {@code null}
     * @return the summary the process synthesis reads, in the phase and the state the row names
     */
    private static Map<String, Object> projectRowSummary(String projectId, Map<String, Object> row, String planId,
            @Nullable String enclosingEpicId, @Nullable String enclosingEpicTitle) {
        var summary = new LinkedHashMap<String, Object>();
        summary.put(KEY_ID, planId);
        summary.put(KEY_TITLE, summaryText(row, KEY_TITLE, planId));
        summary.put(KEY_PROJECT, projectId);
        var epicId = JsonTree.string(row, KEY_EPIC_ID);
        if (epicId == null) {
            epicId = enclosingEpicId;
        }
        var epicTitle = JsonTree.string(row, KEY_EPIC_TITLE);
        if (epicTitle == null) {
            epicTitle = enclosingEpicTitle;
        }
        if (epicId != null) {
            var epic = new LinkedHashMap<String, Object>();
            epic.put(KEY_EPIC_ID, epicId);
            if (epicTitle != null) {
                epic.put(KEY_TITLE, epicTitle);
            }
            summary.put("epic", epic);
        }
        var pullRequest = JsonTree.integer(row, KEY_PULL_REQUEST);
        if (pullRequest != null) {
            summary.put(KEY_PULL_REQUEST, pullRequest);
        }
        summary.put(KEY_PHASE, summaryText(row, KEY_CURRENT_PHASE, PHASE_EXECUTE));
        summary.put(KEY_STATE, summaryText(row, KEY_PHASE_STATE, ACTIVITY_RUNNING));
        return summary;
    }

    /**
     * One epic a fixture's project lists.
     *
     * @param projectId the project that lists it
     * @param row       the project's row for the epic
     * @param plans     the rows of the plans that belong to it, below the epic or beside it
     */
    private record ListedEpic(String projectId, Map<String, Object> row, List<Map<String, Object>> plans) {
    }

    /**
     * @param epicId the requested epic id
     * @return the epic as a fixture's project lists it, or {@code null} when none lists the id
     */
    private @Nullable ListedEpic listedEpic(String epicId) {
        for (var work : projectWork.entrySet()) {
            var epic = listedEpicIn(work.getKey(), work.getValue(), epicId);
            if (epic != null) {
                return epic;
            }
        }
        for (var detail : routeProjectDetails()) {
            var epic = listedEpicIn(detail.projectId(), detail.work(), epicId);
            if (epic != null) {
                return epic;
            }
        }
        return null;
    }

    private static @Nullable ListedEpic listedEpicIn(String projectId, ProjectWork work, String epicId) {
        for (var epic : work.epics()) {
            if (epicId.equals(JsonTree.string(epic, KEY_EPIC_ID))) {
                return new ListedEpic(projectId, epic, plansOfEpic(work, epic, epicId));
            }
        }
        return null;
    }

    private record RouteProjectDetail(String projectId, ProjectWork work) {
    }

    private List<RouteProjectDetail> routeProjectDetails() {
        var details = new ArrayList<RouteProjectDetail>();
        for (var entry : mergedRoutes().entrySet()) {
            if (isProjectDetailRoute(entry.getKey())) {
                var detail = JsonTree.asObject(entry.getValue().representation());
                var projectId = detail != null ? JsonTree.string(detail, KEY_PROJECT_ID) : null;
                if (projectId != null) {
                    details.add(new RouteProjectDetail(projectId, readProjectWork(detail)));
                }
            }
        }
        return details;
    }

    private static List<Map<String, Object>> plansOfEpic(ProjectWork work, Map<String, Object> epic, String epicId) {
        var rows = new ArrayList<Object>(rowsOf(epic, KEY_PLANS));
        work.plans().stream().filter(plan -> epicId.equals(JsonTree.string(plan, KEY_EPIC_ID))).forEach(rows::add);
        var plans = new LinkedHashMap<String, Map<String, Object>>();
        for (var element : rows) {
            var plan = JsonTree.asObject(element);
            var id = plan != null ? JsonTree.string(plan, KEY_PLAN_ID) : null;
            if (id != null) {
                plans.putIfAbsent(id, plan);
            }
        }
        return List.copyOf(plans.values());
    }

    /**
     * Builds the resource of an epic that only a project's row lists: one workstream of the plans
     * the row and its project name for it, each in the state its row says.
     *
     * @param epicId the requested epic id
     * @return the resource, or {@code null} when no project lists the epic
     * @throws IOException when the rows give no resource the contract reads
     */
    private @Nullable EpicResource listedEpicResource(String epicId) throws IOException {
        var listed = listedEpic(epicId);
        if (listed == null) {
            return null;
        }
        var rows = new ArrayList<Map<String, Object>>();
        for (var plan : listed.plans()) {
            var state = summaryText(plan, KEY_PHASE_STATE, ACTIVITY_RUNNING);
            var row = new LinkedHashMap<String, Object>(plan);
            row.put(KEY_STATUS, STATE_WAITING_FOR_YOU.equals(state) ? STATUS_WAITING_FOR_YOU : state);
            rows.add(row);
        }
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_EPIC_ID, epicId);
        map.put(KEY_PROJECT_ID, listed.projectId());
        map.put(SCOPE_KEY, 1);
        map.put(ACTIVITY_RUNNING,
                (int) rows.stream().filter(row -> ACTIVITY_RUNNING.equals(row.get(KEY_STATUS))).count());
        map.put("workstreams", List.of(Map.of(KEY_ID, WORKSTREAM_FIRST,
                "name", summaryText(listed.row(), KEY_TITLE, epicId), "open", true, "rows", rows)));
        return EpicResource.fromMap(map);
    }

    /**
     * Answers the process of an epic that only a project's row lists, from that row and its plans.
     *
     * @return {@code true} when a response was written
     */
    private boolean answerListedEpicProcess(String epicId, MockHttpResponse response) throws IOException {
        var listed = listedEpic(epicId);
        if (listed == null) {
            return false;
        }
        var plans = new ArrayList<EpicProcessPlan>();
        for (var plan : listed.plans()) {
            var id = summaryText(plan, KEY_PLAN_ID, epicId);
            var state = summaryText(plan, KEY_PHASE_STATE, ACTIVITY_RUNNING);
            plans.add(new EpicProcessPlan(id, summaryText(plan, KEY_TITLE, id),
                    summaryText(plan, KEY_CURRENT_PHASE, PHASE_EXECUTE), state, intMember(plan, "tasks_done"),
                    intMember(plan, KEY_TASKS_TOTAL), ACTIVITY_RUNNING.equals(state)));
        }
        response.json(200, new EpicProcess(epicId, listed.projectId(), summaryText(listed.row(), KEY_TITLE, epicId),
                ACTIVITY_RUNNING, plans, List.of(), List.of(),
                new ProcessTokens(0L, 0L, 0L, false, 0, 0, true, false), false, null, null).toMap());
        return true;
    }

    /**
     * Looks a plan id up among the members an epic lists in the state's control fixture.
     *
     * A staged, paused or shipped member can live only inside its epic's workstreams; without this
     * lookup the plan view of such a member answered {@code scope_not_found} although the scenario
     * lists it.
     *
     * @param planId the requested plan id
     * @return the summary built from the epic's row, or {@code null} when no epic lists the id
     */
    private @Nullable Map<String, Object> planListedByAnEpic(String planId) {
        synchronized (controlLock) {
            for (var epic : controlEpics.values()) {
                for (var workstream : epic.workstreams()) {
                    for (var row : workstream.rows()) {
                        if (planId.equals(row.planId())) {
                            return planRowSummary(epic.epicId(), row, planId, epic.projectId());
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * @param epicId    the epic that lists the plan
     * @param row       the epic's row for the plan
     * @param planId    the plan id
     * @param projectId the project the epic belongs to
     * @return the summary the process synthesis reads
     */
    private Map<String, Object> planRowSummary(String epicId, WorkRow row, String planId,
            @Nullable String projectId) {
        var summary = new LinkedHashMap<String, Object>();
        summary.put("id", planId);
        summary.put(KEY_TITLE, row.title().isBlank() ? planId : row.title());
        if (projectId != null) {
            summary.put(KEY_PROJECT, projectId);
        }
        summary.put("epic", Map.of(KEY_EPIC_ID, epicId));
        if (row.pullRequestNumber() != null) {
            summary.put(KEY_PULL_REQUEST, row.pullRequestNumber());
        }
        summary.put(KEY_PHASE, PHASE_EXECUTE);
        summary.put(KEY_STATE, planStateOf(rowStatusOf(epicId, row)));
        return summary;
    }

    /**
     * @param status the row's status as the epic lists it
     * @return the plan's activity state, one wire value of the closed {@code PlanActivity} set
     */
    static String planStateOf(String status) {
        if (STATUS_WAITING_FOR_YOU.equals(status)) {
            return STATE_WAITING_FOR_YOU;
        }
        // Every terminal outcome a row can carry ends the plan: an outcome the activity set does not
        // know (a `failed` landing, a `merged` scope end) is still an ended plan.
        return TERMINAL_ROW_STATUSES.contains(status) ? STATE_ENDED : status;
    }

    /**
     * @param summary the plan's summary entry
     * @param member  the member to read
     * @param fallback the value to use when the member is absent or blank
     * @return the member's text, or the fallback
     */
    private static @Nullable String summaryText(Map<String, Object> summary, String member,
            @Nullable String fallback) {
        var text = JsonTree.string(summary, member);
        return text != null && !text.isBlank() ? text : fallback;
    }

    /**
     * @param projectId the project id a plan summary names
     * @return the process tree's project reference for it
     */
    private static Map<String, Object> planProjectRef(String projectId) {
        var project = new LinkedHashMap<String, Object>();
        project.put(KEY_PROJECT_ID, projectId);
        project.put(KEY_DISPLAY_NAME, projectId);
        project.put("link", PREFIX_PROJECTS + projectId);
        return project;
    }

    /**
     * Builds the process-tree detail of a plan the scenario lists without a route of its own. The
     * tree carries the plan's own identity, its phase list is the template's, and every phase is
     * marked from the plan's own phase and state; nothing that identifies another plan (its epic,
     * pull request, activity, tokens, duration or project) is copied. The members the process resource
     * always carries ({@code tokens_so_far}, {@code duration_seconds}) are the plan's own: no token
     * measured yet and no time run.
     *
     * @param template the template representation
     * @param planId   the requested plan id
     * @param summary  the plan's summary entry
     * @return the representation to answer
     */
    private static Map<String, Object> synthesizedPlan(@Nullable Map<?, ?> template, String planId,
            Map<String, Object> summary) {
        var phase = summaryText(summary, KEY_PHASE, PHASE_EXECUTE);
        var phaseState = summaryText(summary, KEY_STATE, ACTIVITY_RUNNING);
        var copy = new LinkedHashMap<String, Object>();
        copy.put(KEY_PLAN_ID, planId);
        copy.put(KEY_TITLE, summaryText(summary, KEY_TITLE, planId));
        var projectId = summaryText(summary, KEY_PROJECT, null);
        if (projectId != null) {
            copy.put(KEY_PROJECT, planProjectRef(projectId));
        }
        // A plan synthesized from its epic's row names that epic, so the view links back to it.
        if (summary.get("epic") instanceof Map<?, ?> epicRef) {
            copy.put("epic", epicRef);
        }
        copy.put(KEY_CURRENT_PHASE, phase);
        copy.put(KEY_PHASE_STATE, phaseState);
        if (STATE_WAITING_FOR_YOU.equals(phaseState)) {
            copy.put(KEY_NEEDS_OPERATOR, true);
        }
        copy.put(KEY_INSTANCE_VERSION, 1);
        copy.put(KEY_TOKENS_SO_FAR, new ProcessTokens(0L, 0L, 0L, false, 0, 0, true, false).toMap());
        copy.put(KEY_NODES, phaseNodes(template, phase, phaseState));
        copy.put("current_position_path", List.of());
        copy.put("duration_seconds", 0L);
        return copy;
    }

    /**
     * @param template   the template representation
     * @param currentPhase the plan's current phase
     * @param phaseState the plan's state
     * @return the template's phase nodes, each marked done, current or planned
     */
    private static List<Map<String, Object>> phaseNodes(@Nullable Map<?, ?> template, String currentPhase,
            String phaseState) {
        if (template == null || !(template.get(KEY_NODES) instanceof List<?> nodes)) {
            var state = planEnded(phaseState) ? STATE_DONE : phaseFallbackState(phaseState);
            return List.of(phaseNode(currentPhase, state, "phase " + currentPhase));
        }
        var current = currentPhaseIndex(nodes, currentPhase);
        var result = new ArrayList<Map<String, Object>>(nodes.size() + 1);
        for (var index = 0; index < nodes.size(); index++) {
            var node = JsonTree.asObject(nodes.get(index));
            if (node == null) {
                continue;
            }
            result.add(phaseNode(JsonTree.string(node, KEY_NODE_ID),
                    phaseNodeState(index, current, phaseState),
                    JsonTree.string(node, KEY_TITLE)));
        }
        if (current < 0) {
            // The listed phase is not in the template, so it gets its own node rather than
            // leaving every template node planned while current_phase names another phase.
            result.add(phaseNode(currentPhase, phaseNodeState(0, 0, phaseState),
                    "phase " + currentPhase));
        }
        return result;
    }

    /**
     * @param phaseState the plan's activity state
     * @return whether the plan has ended, so its phases are all done
     */
    private static boolean planEnded(String phaseState) {
        return STATE_DONE.equals(phaseState) || STATE_ENDED.equals(phaseState);
    }

    /**
     * @param phaseState the plan's state
     * @return the state of a phase a plan without a template names
     */
    private static String phaseFallbackState(String phaseState) {
        return ACTIVITY_RUNNING.equals(phaseState) ? ACTIVITY_RUNNING : "waiting_for_operator";
    }

    /**
     * @param nodeId the node's id
     * @param state  the node's state
     * @param title  the node's title
     * @return one phase node with no sub-nodes or leaf tasks
     */
    private static Map<String, Object> phaseNode(@Nullable String nodeId, String state,
            @Nullable String title) {
        var ran = "planned".equals(state) ? 0 : 1;
        var phase = new LinkedHashMap<String, Object>();
        phase.put(KEY_NODE_ID, nodeId);
        phase.put(KEY_TITLE, title);
        phase.put("kind", KEY_PHASE);
        phase.put(KEY_STATE, state);
        phase.put("run_count", ran);
        phase.put("current_run", ran);
        phase.put("duration_seconds", 0);
        phase.put(KEY_SUB_NODES, List.of());
        phase.put(KEY_LEAF_TASKS, List.of());
        return phase;
    }

    /**
     * @param nodes        the template's phase nodes
     * @param currentPhase the plan's current phase
     * @return the index of the current phase, or {@code -1} when the template has no such node
     */
    private static int currentPhaseIndex(List<?> nodes, String currentPhase) {
        for (var index = 0; index < nodes.size(); index++) {
            var node = JsonTree.asObject(nodes.get(index));
            if (node != null && currentPhase.equals(JsonTree.string(node, KEY_NODE_ID))) {
                return index;
            }
        }
        return -1;
    }

    /**
     * @param index      the node's position in the template
     * @param current    the current phase's position, or {@code -1}
     * @param phaseState the plan's state
     * @return the node's state: done before the current phase, the current phase's own, planned after
     */
    private static String phaseNodeState(int index, int current, String phaseState) {
        if (planEnded(phaseState)) {
            return STATE_DONE;
        }
        if (current >= 0 && index < current) {
            return "done";
        }
        if (index == current) {
            return ACTIVITY_RUNNING.equals(phaseState) ? ACTIVITY_RUNNING : "waiting_for_operator";
        }
        return "planned";
    }

    @Override
    public synchronized void close() {
        if (!closed) {
            closed = true;
            cancelPendingTasks();
            cancelDrainTasks();
            scheduler.shutdownNow();
            for (var stream : activeStreams.keySet()) {
                try {
                    stream.close();
                } catch (IOException _) {
                    // Ignore error when closing active stream during engine shutdown
                }
            }
            activeStreams.clear();
            readyStreams.clear();
            pendingFrames.clear();
            replayPlans.clear();
        }
    }
}
