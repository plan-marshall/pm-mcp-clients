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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.control.HoldChangedEvent;
import de.planmarshall.api.decision.DecisionAnsweredEvent;
import de.planmarshall.api.decision.DecisionChangedEvent;
import de.planmarshall.api.decision.DecisionClosedEvent;
import de.planmarshall.api.decision.DecisionOpenedEvent;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.overview.ActivityChangedEvent;
import de.planmarshall.api.overview.PhaseChangedEvent;
import de.planmarshall.api.overview.PlanWaitChangedEvent;
import de.planmarshall.api.overview.ProjectWorkChangedEvent;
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
import de.planmarshall.api.report.ReportReadEvent;
import de.planmarshall.api.report.ReportSentEvent;
import de.planmarshall.api.report.ReportUnreadEvent;
import de.planmarshall.api.system.CleanupDecidedEvent;
import de.planmarshall.api.system.CleanupJobOpenedEvent;
import de.planmarshall.api.system.RuntimeDrainingEvent;

@DisplayName("the payload records of the events")
@EnableGeneratorController
class EventPayloadRecordsTest {

    /** Reads a payload into its record and writes the record back. */
    @FunctionalInterface
    private interface Codec {
        Map<String, Object> roundTrip(Map<String, Object> payload) throws IOException;
    }

    private static String text() {
        return Generators.nonBlankStrings().next();
    }

    private static Instant instant() {
        return Instant.ofEpochSecond(Generators.integers(0, Integer.MAX_VALUE).next());
    }

    private static int count() {
        return Generators.integers(0, 100_000).next();
    }

    private static Map<String, Object> payload(Object... membersAndValues) {
        var map = new LinkedHashMap<String, Object>();
        for (var i = 0; i < membersAndValues.length; i += 2) {
            map.put((String) membersAndValues[i], membersAndValues[i + 1]);
        }
        return map;
    }

    /** The member a payload cannot do without, where it is not the first one. */
    private static final Map<String, String> REQUIRED_MEMBER = Map.of("task.off_track", "queue_task_id");

    private static String requiredMemberOf(String event, Map<String, Object> payload) {
        return REQUIRED_MEMBER.getOrDefault(event, payload.keySet().iterator().next());
    }

    /** A payload with every member of its event. */
    static Stream<Arguments> payloads() {
        return Stream.of(
                Arguments.of("runtime.draining", payload("asked_by", "operator", "withdrawable", true, "then", "exit",
                        "deadline_at", instant().toString()),
                        (Codec) map -> RuntimeDrainingEvent.fromJson(RuntimeDrainingEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("cleanup.decided", payload("job_id", text(), "decision", "remind", "remind_at",
                        instant().toString()),
                        (Codec) map -> CleanupDecidedEvent.fromJson(CleanupDecidedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("cleanup.job_opened", payload("job_id", text(), "counts", Map.of("plans", count()),
                        "freed_bytes", (long) count()),
                        (Codec) map -> CleanupJobOpenedEvent.fromJson(CleanupJobOpenedEvent.fromMap(map).toJson())
                                .toMap()),
                Arguments.of("project.work_started", payload("project_id", text()),
                        (Codec) map -> ProjectWorkChangedEvent.fromJson(EventName.PROJECT_WORK_STARTED,
                                ProjectWorkChangedEvent.fromMap(EventName.PROJECT_WORK_STARTED, map).toJson()).toMap()),
                Arguments.of("project.changed", payload("project_id", text(), "display_name", text(), "readiness",
                        "ready", "released", true),
                        (Codec) map -> ProjectChangedEvent.fromJson(ProjectChangedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("phase.changed", payload("plan_id", text(), "phase", "execute", "phase_entered_at",
                        instant().toString()),
                        (Codec) map -> PhaseChangedEvent.fromJson(PhaseChangedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("plan.wait_changed", payload("plan_id", text(), "state_entered_at", instant().toString(),
                        "wait", Map.of("group", "operator", "reason", "decision", "since", instant().toString()),
                        "unmeasured", true),
                        (Codec) map -> PlanWaitChangedEvent.fromJson(PlanWaitChangedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("activity.changed", payload("plan_id", text(), "activity", "pausing", "point", "task"),
                        (Codec) map -> ActivityChangedEvent.fromJson(ActivityChangedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("hold.cleared", payload("hold_id", text(), "kind", "stalled", "cleared_by", "act"),
                        (Codec) map -> HoldChangedEvent.fromJson(EventName.HOLD_CLEARED,
                                HoldChangedEvent.fromMap(EventName.HOLD_CLEARED, map).toJson()).toMap()),
                Arguments.of("task.off_track", payload("plan_id", text(), "epic_id", text(), "queue_task_id", text(),
                        "signal", "repeating", "action", "show"),
                        (Codec) map -> TaskOffTrackEvent.fromJson(TaskOffTrackEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("state.entered", payload("node_id", text(), "state_id", text(), "kind", "operator_wait"),
                        (Codec) map -> StateEnteredEvent.fromJson(StateEnteredEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("state.left", payload("node_id", text(), "state_id", text(), "kind", "work", "outcome",
                        "done"),
                        (Codec) map -> StateLeftEvent.fromJson(StateLeftEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("subworkflow.called", payload("node_id", text(), "subworkflow", text()),
                        (Codec) map -> SubworkflowCalledEvent.fromJson(SubworkflowCalledEvent.fromMap(map).toJson())
                                .toMap()),
                Arguments.of("subworkflow.returned", payload("node_id", text(), "subworkflow", text(), "outcome", "done"),
                        (Codec) map -> SubworkflowReturnedEvent.fromJson(SubworkflowReturnedEvent.fromMap(map).toJson())
                                .toMap()),
                Arguments.of("step.opened", payload("node_id", text(), "step_id", text(), "firing", 1 + count()),
                        (Codec) map -> StepOpenedEvent.fromJson(StepOpenedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("step.closed", payload("node_id", text(), "step_id", text(), "firing", 1 + count(),
                        "outcome", "success"),
                        (Codec) map -> StepClosedEvent.fromJson(StepClosedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("instance.changed", payload("instance_version", count(), "composition_event", text()),
                        (Codec) map -> InstanceChangedEvent.fromJson(InstanceChangedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("tokens.changed", payload("coverage", Map.of("tasks_total", 2, "tasks_measured", 1)),
                        (Codec) map -> TokensChangedEvent.fromJson(TokensChangedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("decision.opened", payload("address", text(), "revision", count()),
                        (Codec) map -> DecisionOpenedEvent.fromJson(DecisionOpenedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("decision.changed", payload("address", text(), "revision", count()),
                        (Codec) map -> DecisionChangedEvent.fromJson(DecisionChangedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("decision.answered", payload("address", text(), "revision", count(), "channel", "web"),
                        (Codec) map -> DecisionAnsweredEvent.fromJson(DecisionAnsweredEvent.fromMap(map).toJson())
                                .toMap()),
                Arguments.of("decision.closed", payload("address", text(), "revision", count(), "closure", "answered"),
                        (Codec) map -> DecisionClosedEvent.fromJson(DecisionClosedEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("report.sent", payload("report_id", text(), "kind", "plan.ended", "from",
                        payload("project_id", text(), "plan_id", text())),
                        (Codec) map -> ReportSentEvent.fromJson(ReportSentEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("report.read", payload("report_ids", List.of(text(), text())),
                        (Codec) map -> ReportReadEvent.fromJson(ReportReadEvent.fromMap(map).toJson()).toMap()),
                Arguments.of("report.unread", payload("report_ids", List.of(text(), text())),
                        (Codec) map -> ReportUnreadEvent.fromJson(ReportUnreadEvent.fromMap(map).toJson()).toMap()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("payloads")
    @DisplayName("a payload with the catalogue's members is read and written back unchanged")
    void roundTrip(String event, Map<String, Object> payload, Codec codec) throws Exception {
        var written = codec.roundTrip(payload);

        assertEquals(payload, written);
        assertEquals(List.copyOf(payload.keySet()), List.copyOf(written.keySet()), "the catalogue's order");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("payloads")
    @DisplayName("a member the catalogue does not give the event is refused, and the message names it")
    void refusesAMemberOutsideTheCatalogue(String event, Map<String, Object> payload, Codec codec) {
        var outside = "x_" + Generators.letterStrings(3, 8).next();
        var withMore = new LinkedHashMap<>(payload);
        withMore.put(outside, text());

        var refusal = assertThrows(JsonFormatException.class, () -> codec.roundTrip(withMore));

        assertTrue(refusal.getMessage().contains(outside), refusal.getMessage());
        assertTrue(refusal.getMessage().contains(event), refusal.getMessage());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("payloads")
    @DisplayName("a payload without a required member is refused")
    void refusesAMissingRequiredMember(String event, Map<String, Object> payload, Codec codec) {
        var first = requiredMemberOf(event, payload);
        var without = new LinkedHashMap<>(payload);
        without.remove(first);

        var refusal = assertThrows(JsonFormatException.class, () -> codec.roundTrip(without));

        assertTrue(refusal.getMessage().contains(first), refusal.getMessage());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("payloads")
    @DisplayName("a required member of another type is refused")
    void refusesAnotherType(String event, Map<String, Object> payload, Codec codec) {
        var first = requiredMemberOf(event, payload);
        var wrong = new LinkedHashMap<>(payload);
        wrong.put(first, List.of(Map.of()));

        assertThrows(JsonFormatException.class, () -> codec.roundTrip(wrong));
    }

    /** Reads a payload into its record. */
    @FunctionalInterface
    private interface Reader {
        Object read(Map<String, Object> payload) throws IOException;
    }

    private static void assertUnreadable(Reader reader, Map<String, Object> payload) {
        assertThrows(JsonFormatException.class, () -> reader.read(payload));
    }

    @Nested
    @DisplayName("members that belong to a case")
    class CaseMembers {

        @Test
        @DisplayName("a hold that opened or changed writes no cleared_by, and one that cleared requires it")
        void clearedByBelongsToACleared() {
            var holdId = text();

            var opened = new HoldChangedEvent(EventName.HOLD_OPENED, holdId, "stalled", "act").toMap();
            var changed = new HoldChangedEvent(EventName.HOLD_CHANGED, holdId, "stalled", null).toMap();
            var early = payload("hold_id", holdId, "kind", "stalled", "cleared_by", "act");

            assertAll(
                    () -> assertEquals(List.of("hold_id", "kind"), List.copyOf(opened.keySet())),
                    () -> assertEquals(List.of("hold_id", "kind"), List.copyOf(changed.keySet())),
                    () -> assertThrows(JsonFormatException.class,
                            () -> HoldChangedEvent.fromMap(EventName.HOLD_CLEARED, changed)),
                    () -> assertThrows(JsonFormatException.class,
                            () -> HoldChangedEvent.fromMap(EventName.HOLD_OPENED, early)));
        }

        @Test
        @DisplayName("a record of several events refuses the name of another event")
        void refusesAnotherEvent() {
            var id = text();

            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> new HoldChangedEvent(EventName.SCOPE_ENDED, id, "stalled", null)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> new ProjectWorkChangedEvent(EventName.PROJECT_CHANGED, id)));
        }

        @Test
        @DisplayName("members that are absent stay absent: a drain without a deadline, figures not measured")
        void absentStaysAbsent() throws Exception {
            var drain = RuntimeDrainingEvent.fromMap(payload("asked_by", "signal", "withdrawable", false, "then",
                    "restart"));
            var tokens = TokensChangedEvent.fromMap(payload("coverage", Map.of("tasks_total", 3, "tasks_measured", 0)));
            var project = ProjectChangedEvent.fromMap(payload("project_id", text(), "released", false));

            assertAll(
                    () -> assertNull(drain.deadlineAt()),
                    () -> assertFalse(drain.toMap().containsKey("deadline_at")),
                    () -> assertNull(tokens.totalTokens()),
                    () -> assertEquals(List.of("coverage"), List.copyOf(tokens.toMap().keySet())),
                    () -> assertEquals(Boolean.FALSE, project.released()),
                    () -> assertEquals(List.of("project_id", "released"), List.copyOf(project.toMap().keySet())));
        }

        @Test
        @DisplayName("a value of a member that has another type is refused, whichever member it is")
        void refusesEveryWrongType() {
            assertAll(
                    () -> assertUnreadable(RuntimeDrainingEvent::fromMap, payload(
                            "asked_by", "operator", "withdrawable", "yes", "then", "exit")),
                    () -> assertUnreadable(RuntimeDrainingEvent::fromMap, payload(
                            "asked_by", "operator", "withdrawable", true, "then", "exit", "deadline_at", "soon")),
                    () -> assertUnreadable(StepOpenedEvent::fromMap, payload(
                            "node_id", "n", "step_id", "s", "firing", 1.5)),
                    () -> assertUnreadable(StepOpenedEvent::fromMap, payload(
                            "node_id", "n", "step_id", "s", "firing", 1L + Integer.MAX_VALUE)),
                    () -> assertUnreadable(ReportReadEvent::fromMap, payload(
                            "report_ids", List.of("r-1", 2))),
                    () -> assertUnreadable(ReportReadEvent::fromMap, payload(
                            "report_ids", "r-1")),
                    () -> assertUnreadable(ReportUnreadEvent::fromMap, payload(
                            "report_ids", List.of("r-1", 2))),
                    () -> assertUnreadable(CleanupJobOpenedEvent::fromMap, payload(
                            "job_id", "j", "counts", Map.of("plans", "two"), "freed_bytes", 1L)),
                    () -> assertUnreadable(PlanWaitChangedEvent::fromMap, payload(
                            "plan_id", "p", "state_entered_at", "2026-03-01T08:30:00Z", "wait", "none")),
                    () -> assertUnreadable(PlanWaitChangedEvent::fromMap, payload(
                            "plan_id", "p", "state_entered_at", "2026-03-01T08:30:00Z", "unmeasured", "yes")),
                    () -> assertUnreadable(ProjectChangedEvent::fromMap, payload(
                            "project_id", "p", "released", "yes")),
                    () -> assertUnreadable(ProjectChangedEvent::fromMap, payload(
                            "project_id", "p", "display_name", 7)),
                    () -> assertUnreadable(TokensChangedEvent::fromMap, payload(
                            "total_tokens", "many", "coverage", Map.of())),
                    () -> assertThrows(JsonFormatException.class, () -> RuntimeDrainingEvent.fromJson("[]")),
                    () -> assertThrows(JsonFormatException.class, () -> RuntimeDrainingEvent.fromJson("7")));
        }
    }
}
