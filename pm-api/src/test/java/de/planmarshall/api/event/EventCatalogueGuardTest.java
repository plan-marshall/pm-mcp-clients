/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.event;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.planmarshall.api.changes.PlanChangeCapturedEvent;
import de.planmarshall.api.chat.ChatEndedEvent;
import de.planmarshall.api.chat.ChatProposalEvent;
import de.planmarshall.api.chat.ChatTurn;
import de.planmarshall.api.chat.ChatTurnCompletedEvent;
import de.planmarshall.api.chat.ChatTurnDeltaEvent;
import de.planmarshall.api.chat.ChatTurnProgressEvent;
import de.planmarshall.api.chat.ChatTurnStartedEvent;
import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.chat.PlanRevisionQueuedEvent;
import de.planmarshall.api.chat.ProposalKind;
import de.planmarshall.api.chat.ProposalState;
import de.planmarshall.api.chat.TurnFormat;
import de.planmarshall.api.chat.TurnKind;
import de.planmarshall.api.chat.TurnStatus;
import de.planmarshall.api.control.HoldChangedEvent;
import de.planmarshall.api.decision.DecisionAnsweredEvent;
import de.planmarshall.api.decision.DecisionChangedEvent;
import de.planmarshall.api.decision.DecisionClosedEvent;
import de.planmarshall.api.decision.DecisionOpenedEvent;
import de.planmarshall.api.entry.DevicePairedEvent;
import de.planmarshall.api.entry.DeviceRenamedEvent;
import de.planmarshall.api.entry.DeviceRevokedEvent;
import de.planmarshall.api.entry.ListenerChangedEvent;
import de.planmarshall.api.entry.ListenerKind;
import de.planmarshall.api.entry.ListenerState;
import de.planmarshall.api.overview.ActivityChangedEvent;
import de.planmarshall.api.overview.NeedsOperatorChangedEvent;
import de.planmarshall.api.overview.NeedsOperatorItemRef;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorSummary;
import de.planmarshall.api.overview.PhaseChangedEvent;
import de.planmarshall.api.overview.PlanWaitChangedEvent;
import de.planmarshall.api.overview.ProjectWorkChangedEvent;
import de.planmarshall.api.process.ActivityEvent;
import de.planmarshall.api.process.InstanceChangedEvent;
import de.planmarshall.api.process.StateEnteredEvent;
import de.planmarshall.api.process.StateLeftEvent;
import de.planmarshall.api.process.StepClosedEvent;
import de.planmarshall.api.process.StepOpenedEvent;
import de.planmarshall.api.process.SubworkflowCalledEvent;
import de.planmarshall.api.process.SubworkflowReturnedEvent;
import de.planmarshall.api.process.TaskOffTrackEvent;
import de.planmarshall.api.process.TokensChangedEvent;
import de.planmarshall.api.project.ProjectChangedEvent;
import de.planmarshall.api.report.ReportFrom;
import de.planmarshall.api.report.ReportReadEvent;
import de.planmarshall.api.report.ReportSentEvent;
import de.planmarshall.api.report.ReportUnreadEvent;
import de.planmarshall.api.system.CleanupDecidedEvent;
import de.planmarshall.api.system.CleanupJobOpenedEvent;
import de.planmarshall.api.system.RuntimeDrainingEvent;
import de.planmarshall.api.system.SystemMetricsEvent;

/**
 * Holds {@code pm-api} to the event catalogue of the specification (PM-ARCH-11): the names in both
 * directions, the streams and the members of every event, and the members every payload record
 * writes.
 * <p>
 * The catalogue stands here as a literal table, one row per event with its streams and the wire
 * names of its members in the catalogue's order, because a test reads no documentation (ADR 002).
 * Where the catalogue gives a member in prose ("the channel", "the keys changed"), the row holds
 * the wire name {@code pm-api} gives it. A change of the catalogue is made in this table and in
 * {@link EventName} together.
 */
@DisplayName("the event catalogue and pm-api say the same")
class EventCatalogueGuardTest {

    /** One row of the catalogue: the streams and the members of an event's payload. */
    private record Row(List<String> streams, List<String> members, boolean closed) {
    }

    /** A payload record of {@code pm-api}: the events it carries and a payload with every member. */
    private record Payload(Class<?> type, List<EventName> events,
                           Function<EventName, Map<String, Object>> written, boolean everyMember) {
    }

    /** A record whose payload here carries every member the catalogue gives its event. */
    private static Payload exact(Class<?> type, EventName event, Supplier<Map<String, Object>> written) {
        return new Payload(type, List.of(event), _ -> written.get(), true);
    }

    /** A record whose payload here leaves members out: what it writes must still be members of its event. */
    private static Payload subset(Class<?> type, EventName event, Supplier<Map<String, Object>> written) {
        return new Payload(type, List.of(event), _ -> written.get(), false);
    }

    private static final List<String> ALL_STREAMS = List.of("R", "P", "E", "W", "M", "N", "Rep", "A");

    private static final Map<String, Row> CATALOGUE = new LinkedHashMap<>();

    static {
        row("reset", "all");
        row("stream.closed", "all", "reason", "channel", "device", "revoked_at", "successor");
        row("runtime.draining", "R", "asked_by", "withdrawable", "then", "deadline_at");
        row("runtime.drain_withdrawn", "R");
        row("runtime.stopping", "R", "then");
        row("runtime.upgrading", "R", "version", "step", "withdrawable");
        row("runtime.upgraded", "R", "from_version", "to_version");
        row("runtime.upgrade_failed", "R", "version", "reason", "rolled_back");
        row("system.metrics", "R", "metrics");
        row("cleanup.job_opened", "R", "job_id", "counts", "freed_bytes");
        row("cleanup.decided", "R", "job_id", "decision", "remind_at");
        row("cleanup.progress", "R", "job_id", "done", "failed", "total");
        row("cleanup.done", "R", "job_id", "deleted", "failed", "kept");
        row("device.paired", "R", "device_id", "label", "paired_from");
        row("device.renamed", "R", "device_id", "label", "paired_from");
        row("device.revoked", "R", "device_id", "label", "paired_from");
        row("listener.changed", "R", "listener", "state", "port");
        row("settings.changed", "R M W P", "level", "keys", "revision", "channel");
        row("favourites.changed", "R", "project_ids", "channel");
        row("workflow.unit_put", "R", "unit", "level", "project_id", "channel");
        row("workflow.unit_deleted", "R", "unit", "level", "project_id", "channel");
        row("project.work_started", "R", "project_id");
        row("project.work_ended", "R", "project_id");
        row("project.changed", "R", "project_id", "display_name", "readiness", "released");
        row("project.mark_changed", "R", "project_id");
        row("scope.started", "R E", "kind", "id", "project_id", "epic_id", "title");
        row("scope.ended", "R E", "kind", "id", "outcome", "terminal_reason", "reason");
        row("phase.changed", "R P E", "plan_id", "phase", "phase_entered_at");
        row("plan.wait_changed", "R P E", "plan_id", "state_entered_at", "wait", "unmeasured");
        row("activity.changed", "R P E", "plan_id", "activity", "point");
        row("plan.revision_queued", "R P E", "plan_id", "queued_revision");
        row("needs_operator.changed", "R P E W", "kind", "id", "needs_operator");
        row("condition.raised", "R P E W", "condition");
        row("condition.cleared", "R P E W", "condition", "cleared_by");
        row("hold.opened", "R P E W N", "hold_id", "kind");
        row("hold.changed", "R P E W N", "hold_id", "kind");
        row("hold.cleared", "R P E W N", "hold_id", "kind", "cleared_by");
        row("epic.row_changed", "R E", "epic_id", "plan_id", "status", "waits_for", "waits_for_plan", "cause");
        row("plan.change_captured", "R P E",
                "plan_id", "head", "files_total", "insertions_total", "deletions_total", "unplanned_total");
        row("task.off_track", "R P E", "plan_id", "epic_id", "queue_task_id", "signal", "action");
        row("state.entered", "P E W M N", "node_id", "state_id", "kind");
        row("state.left", "P E W M N", "node_id", "state_id", "kind", "outcome");
        row("subworkflow.called", "P E W M N", "node_id", "subworkflow");
        row("subworkflow.returned", "P E W M N", "node_id", "subworkflow", "outcome");
        row("step.opened", "P", "node_id", "step_id", "firing");
        row("step.closed", "P", "node_id", "step_id", "firing", "outcome");
        row("instance.changed", "P", "instance_version", "composition_event");
        row("tokens.changed", "P E", "total_tokens", "tokens_in", "tokens_out", "coverage");
        row("progress.changed", "P M W N", "done", "of");
        row("check.result", "M W N", "check_id", "result", "cause", "fix");
        row("decision.opened", "P E W M N", "address", "revision");
        row("decision.changed", "P E W M N", "address", "revision");
        row("decision.answered", "P E W M N", "address", "revision", "channel");
        row("decision.closed", "P E W M N", "address", "revision", "closure");
        row("source.added", "N E", "source_id", "kind");
        row("source.removed", "N E", "source_id", "kind");
        row("source.flagged", "N E", "source_id", "kind");
        row("entry.started", "N", "kind", "id");
        row("entry.abandoned", "N");
        row("entry.moved", "N", "project_id");
        row("task.offered", "P E W M", "queue_task_id", "role", "attempt", "of");
        row("task.ended", "P E W M", "queue_task_id", "role", "attempt", "of", "outcome");
        row("job.started", "P E W", "job_id", "kind");
        row("job.ended", "P E W", "job_id", "kind", "fate");
        row("worker.started", "R", "job_id", "role", "harness");
        row("worker.recycled", "R", "job_id", "role", "harness");
        row("worker.replaced", "R", "job_id", "role", "harness");
        row("epic.auto_changed", "E", "auto_start");
        row("epic.register_changed", "E", "register", "id");
        row("epic.decomposition_changed", "E", "state");
        row("epic.mark_changed", "R E", "epic_id", "project_id");
        row("chat.turn.started", "P E W N",
                "chat_id", "turn_id", "kind", "author", "format", "untrusted", "model", "context", "text");
        row("chat.turn.delta", "P E W N", "chat_id", "turn_id", "text");
        row("chat.turn.progress", "P E W N", "chat_id", "turn_id", "step");
        row("chat.turn.completed", "P E W N",
                "chat_id", "turn_id", "kind", "status", "untrusted", "text", "refs", "reason", "lines");
        row("chat.proposal", "P E W N",
                "chat_id", "turn_id", "reply_turn_id", "kind", "state", "finding", "entry_id");
        row("chat.ended", "P E W N", "chat_id", "ended_by", "channel", "device");
        row("report.sent", "Rep", "report_id", "kind", "from");
        row("report.read", "Rep", "report_ids");
        row("report.unread", "Rep", "report_ids");
        openRow("activity", "A");
    }

    private static final Instant AT = Instant.parse("2026-03-01T08:30:00Z");

    private static final List<Payload> PAYLOADS = List.of(
            exact(RuntimeDrainingEvent.class, EventName.RUNTIME_DRAINING,
                    () -> new RuntimeDrainingEvent("operator", true, "exit", AT).toMap()),
            exact(CleanupDecidedEvent.class, EventName.CLEANUP_DECIDED,
                    () -> new CleanupDecidedEvent("job-1", "remind", AT).toMap()),
            exact(CleanupJobOpenedEvent.class, EventName.CLEANUP_JOB_OPENED,
                    () -> new CleanupJobOpenedEvent("job-1", Map.of("plans", 2), 4096L).toMap()),
            exact(SystemMetricsEvent.class, EventName.SYSTEM_METRICS,
                    () -> new SystemMetricsEvent(Map.of("tasks_running", 1)).toMap()),
            exact(DevicePairedEvent.class, EventName.DEVICE_PAIRED,
                    () -> new DevicePairedEvent("device-1", "Phone", "lan").toMap()),
            exact(DeviceRenamedEvent.class, EventName.DEVICE_RENAMED,
                    () -> new DeviceRenamedEvent("device-1", "Phone", "lan").toMap()),
            exact(DeviceRevokedEvent.class, EventName.DEVICE_REVOKED,
                    () -> new DeviceRevokedEvent("device-1", "Phone", "lan").toMap()),
            exact(ListenerChangedEvent.class, EventName.LISTENER_CHANGED,
                    () -> new ListenerChangedEvent(ListenerKind.LAN, ListenerState.OPEN, 8443).toMap()),
            new Payload(ProjectWorkChangedEvent.class,
                    List.of(EventName.PROJECT_WORK_STARTED, EventName.PROJECT_WORK_ENDED),
                    event -> new ProjectWorkChangedEvent(event, "project-1").toMap(), true),
            exact(ProjectChangedEvent.class, EventName.PROJECT_CHANGED,
                    () -> new ProjectChangedEvent("project-1", "Name", "ready", Boolean.TRUE).toMap()),
            exact(PhaseChangedEvent.class, EventName.PHASE_CHANGED,
                    () -> new PhaseChangedEvent("plan-1", "execute", AT).toMap()),
            exact(PlanWaitChangedEvent.class, EventName.PLAN_WAIT_CHANGED,
                    () -> new PlanWaitChangedEvent("plan-1", AT,
                            Map.of("group", "operator", "reason", "decision", "since", AT.toString()), true).toMap()),
            exact(ActivityChangedEvent.class, EventName.ACTIVITY_CHANGED,
                    () -> new ActivityChangedEvent("plan-1", "pausing", "task").toMap()),
            subset(PlanRevisionQueuedEvent.class, EventName.PLAN_REVISION_QUEUED,
                    () -> new PlanRevisionQueuedEvent("plan-1", null).toMap()),
            exact(PlanChangeCapturedEvent.class, EventName.PLAN_CHANGE_CAPTURED,
                    () -> new PlanChangeCapturedEvent("plan-1", "0123abc", 3, 20, 4, 1).toMap()),
            exact(NeedsOperatorChangedEvent.class, EventName.NEEDS_OPERATOR_CHANGED,
                    () -> new NeedsOperatorChangedEvent("plan", "plan-1", new NeedsOperatorSummary(1, List.of(
                            new NeedsOperatorItemRef(NeedsOperatorKind.CLEANUP_DUE, "/api/v1/system/cleanup"))))
                            .toMap()),
            new Payload(HoldChangedEvent.class,
                    List.of(EventName.HOLD_OPENED, EventName.HOLD_CHANGED, EventName.HOLD_CLEARED),
                    event -> new HoldChangedEvent(event, "hold-1", "stalled", "act").toMap(), true),
            exact(TaskOffTrackEvent.class, EventName.TASK_OFF_TRACK,
                    () -> new TaskOffTrackEvent("plan-1", "epic-1", "task-1", "repeating", "show").toMap()),
            exact(StateEnteredEvent.class, EventName.STATE_ENTERED,
                    () -> new StateEnteredEvent("node-1", "execute", "operator_wait").toMap()),
            exact(StateLeftEvent.class, EventName.STATE_LEFT,
                    () -> new StateLeftEvent("node-1", "execute", "work", "done").toMap()),
            exact(SubworkflowCalledEvent.class, EventName.SUBWORKFLOW_CALLED,
                    () -> new SubworkflowCalledEvent("node-1", "land").toMap()),
            exact(SubworkflowReturnedEvent.class, EventName.SUBWORKFLOW_RETURNED,
                    () -> new SubworkflowReturnedEvent("node-1", "land", "done").toMap()),
            exact(StepOpenedEvent.class, EventName.STEP_OPENED,
                    () -> new StepOpenedEvent("node-1", "build", 1).toMap()),
            exact(StepClosedEvent.class, EventName.STEP_CLOSED,
                    () -> new StepClosedEvent("node-1", "build", 1, "success").toMap()),
            exact(InstanceChangedEvent.class, EventName.INSTANCE_CHANGED,
                    () -> new InstanceChangedEvent(2, "waiver_granted").toMap()),
            exact(TokensChangedEvent.class, EventName.TOKENS_CHANGED,
                    () -> new TokensChangedEvent(100L, 80L, 20L, Map.of("tasks_total", 2, "tasks_measured", 1))
                            .toMap()),
            exact(DecisionOpenedEvent.class, EventName.DECISION_OPENED,
                    () -> new DecisionOpenedEvent("plan-1/q-1", 1).toMap()),
            exact(DecisionChangedEvent.class, EventName.DECISION_CHANGED,
                    () -> new DecisionChangedEvent("plan-1/q-1", 2).toMap()),
            exact(DecisionAnsweredEvent.class, EventName.DECISION_ANSWERED,
                    () -> new DecisionAnsweredEvent("plan-1/q-1", 2, "web").toMap()),
            exact(DecisionClosedEvent.class, EventName.DECISION_CLOSED,
                    () -> new DecisionClosedEvent("plan-1/q-1", 2, "answered").toMap()),
            subset(ChatTurnStartedEvent.class, EventName.CHAT_TURN_STARTED,
                    () -> new ChatTurnStartedEvent("chat-1", "turn-1", TurnKind.MESSAGE, ChatTurn.AUTHOR_OPERATOR,
                            TurnFormat.PLAIN, false, null, null, "text").toMap()),
            exact(ChatTurnDeltaEvent.class, EventName.CHAT_TURN_DELTA,
                    () -> new ChatTurnDeltaEvent("chat-1", "turn-1", "text").toMap()),
            exact(ChatTurnProgressEvent.class, EventName.CHAT_TURN_PROGRESS,
                    () -> new ChatTurnProgressEvent("chat-1", "turn-1", MessageText.of("chat.step.check")).toMap()),
            subset(ChatTurnCompletedEvent.class, EventName.CHAT_TURN_COMPLETED,
                    () -> new ChatTurnCompletedEvent("chat-1", "turn-1", TurnKind.MESSAGE, TurnStatus.FAILED, false,
                            "text", List.of(), MessageText.of("chat.reason.lost"), List.of()).toMap()),
            subset(ChatProposalEvent.class, EventName.CHAT_PROPOSAL,
                    () -> new ChatProposalEvent("chat-1", "turn-2", "turn-1", ProposalKind.REVISION,
                            ProposalState.REFUSED, MessageText.of("chat.finding.changed_since"), null).toMap()),
            exact(ChatEndedEvent.class, EventName.CHAT_ENDED,
                    () -> new ChatEndedEvent("chat-1", ChatEndedEvent.EndedBy.OPERATOR, "web", "device-1").toMap()),
            exact(ReportSentEvent.class, EventName.REPORT_SENT,
                    () -> new ReportSentEvent("report-1", "plan.ended", new ReportFrom("project-1", null, "plan-1")).toMap()),
            exact(ReportReadEvent.class, EventName.REPORT_READ,
                    () -> new ReportReadEvent(List.of("report-1", "report-2")).toMap()),
            exact(ReportUnreadEvent.class, EventName.REPORT_UNREAD,
                    () -> new ReportUnreadEvent(List.of("report-1", "report-2")).toMap()),
            subset(ActivityEvent.class, EventName.ACTIVITY, Map::of));

    /** A constant of a main source that names an event: {@code EVENT_NAME}, {@code EVENT_OPENED}, ... */
    private static final Pattern EVENT_CONSTANT = Pattern.compile(
            "String\\s+EVENT\\w*\\s*=\\s*(?:\"([^\"]*)\"|EventName\\.(\\w+)\\.wire\\(\\))");

    private static void row(String name, String streams, String... members) {
        var sent = "all".equals(streams) ? ALL_STREAMS : List.of(streams.split(" "));
        CATALOGUE.put(name, new Row(sent, List.of(members), true));
    }

    private static void openRow(String name, String streams) {
        CATALOGUE.put(name, new Row(List.of(streams.split(" ")), List.of(), false));
    }

    @Test
    @DisplayName("every name of the catalogue is a member of EventName, and every member is a name of the catalogue")
    void namesInBothDirections() {
        var catalogue = new ArrayList<>(CATALOGUE.keySet());
        var api = EventName.wireValues();

        var missingInApi = new ArrayList<>(catalogue);
        missingInApi.removeAll(api);
        var missingInCatalogue = new ArrayList<>(api);
        missingInCatalogue.removeAll(catalogue);

        assertAll(
                () -> assertEquals(List.of(), missingInApi, "names of the catalogue that pm-api lacks"),
                () -> assertEquals(List.of(), missingInCatalogue, "names of pm-api that the catalogue lacks"),
                () -> assertEquals(81, catalogue.size(), "the catalogue has eighty-one events"),
                () -> assertEquals(catalogue, api, "the names stand in the catalogue's order"));
    }

    @Test
    @DisplayName("every event has the catalogue's members and streams")
    void membersAndStreamsOfEveryEvent() {
        var checks = new ArrayList<Executable>();
        for (var name : EventName.values()) {
            var row = CATALOGUE.get(name.wire());
            if (row == null) {
                continue;
            }
            checks.add(() -> assertEquals(row.members(), List.copyOf(name.members()), "members of " + name.wire()));
            checks.add(() -> assertEquals(row.closed(), name.closedPayload(), "closed payload of " + name.wire()));
            checks.add(() -> assertEquals(Set.copyOf(row.streams()),
                    name.streams().stream().map(EventStream::wire).collect(Collectors.toSet()),
                    "streams of " + name.wire()));
        }

        assertFalse(checks.isEmpty());
        assertAll(checks);
    }

    @Test
    @DisplayName("no main source of pm-api names an event the catalogue lacks")
    void noEventNameOutsideTheCatalogue() throws Exception {
        var outside = new TreeMap<String, String>();
        for (var source : mainSources()) {
            for (var name : eventConstantsOf(source)) {
                if (!CATALOGUE.containsKey(name)) {
                    outside.put(name, source.getFileName().toString());
                }
            }
        }
        for (var kind : EventKind.values()) {
            for (var name : kind.events()) {
                if (!CATALOGUE.containsKey(name)) {
                    outside.put(name, "EventKind." + kind.name());
                }
            }
        }

        assertEquals(Map.of(), outside, "event names of pm-api's main sources that the catalogue lacks");
    }

    @Test
    @DisplayName("every payload record writes the catalogue's members of its event, and no other")
    void membersOfEveryRecord() {
        var checks = new ArrayList<Executable>();
        for (var payload : PAYLOADS) {
            for (var event : payload.events()) {
                var written = List.copyOf(payload.written().apply(event).keySet());
                var label = payload.type().getSimpleName() + " writes the members of " + event.wire();
                if (payload.everyMember()) {
                    checks.add(() -> assertEquals(List.copyOf(event.members()), written, label));
                } else {
                    checks.add(() -> assertEquals(List.of(), EventPayloads.membersOutsideCatalogue(event,
                            payload.written().apply(event)), label));
                }
            }
        }

        assertEquals(PAYLOADS.size(), PAYLOADS.stream().map(Payload::type).distinct().count());
        assertAll(checks);
    }

    @Test
    @DisplayName("one record per event name is left, and every record that names an event stands in this guard")
    void oneRecordPerEventName() throws Exception {
        var guarded = new TreeSet<String>();
        var recordsOf = new TreeMap<String, Set<String>>();
        for (var payload : PAYLOADS) {
            guarded.add(payload.type().getName());
            for (var event : payload.events()) {
                recordsOf.computeIfAbsent(event.wire(), _ -> new TreeSet<>()).add(payload.type().getName());
            }
        }
        var naming = new TreeSet<String>();
        for (var source : mainSources()) {
            if (!eventConstantsOf(source).isEmpty()) {
                naming.add(typeNameOf(source));
            }
        }
        var twice = new TreeMap<String, Set<String>>();
        recordsOf.forEach((event, records) -> {
            if (records.size() > 1) {
                twice.put(event, records);
            }
        });

        assertAll(
                () -> assertEquals(Map.of(), twice, "events with more than one record"),
                () -> assertEquals(naming, guarded, "the types that name an event are the guarded payloads"));
    }

    private static Set<String> eventConstantsOf(Path source) throws IOException {
        var names = new LinkedHashSet<String>();
        var matcher = EVENT_CONSTANT.matcher(Files.readString(source, StandardCharsets.UTF_8));
        while (matcher.find()) {
            names.add(matcher.group(1) != null ? matcher.group(1) : EventName.valueOf(matcher.group(2)).wire());
        }
        return names;
    }

    private static String typeNameOf(Path source) {
        var relative = mainRoot().relativize(source).toString().replace('\\', '/');
        return relative.substring(0, relative.length() - ".java".length()).replace('/', '.');
    }

    private static List<Path> mainSources() throws IOException {
        try (var walk = Files.walk(mainRoot())) {
            return walk.filter(path -> path.toString().endsWith(".java")).sorted().toList();
        }
    }

    /** The main sources of this module, found from the compiled location of this class. */
    private static Path mainRoot() {
        try {
            var classes = Path.of(EventCatalogueGuardTest.class.getProtectionDomain().getCodeSource().getLocation()
                    .toURI());
            var root = classes.getParent().getParent().resolve("src/main/java");
            assertTrue(Files.isDirectory(root), "the main sources of pm-api: " + root);
            return root;
        } catch (URISyntaxException e) {
            throw new IllegalStateException("the location of the test classes is no path", e);
        }
    }
}
