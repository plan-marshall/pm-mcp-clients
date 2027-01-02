/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;


import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatScopeKind;
import de.planmarshall.api.chat.ChatStatus;
import de.planmarshall.api.chat.ChatTurnAccepted;
import de.planmarshall.api.chat.ChatTurnRequest;
import de.planmarshall.api.chat.ProposalAnswerRequest;
import de.planmarshall.api.chat.ProposalState;
import de.planmarshall.api.control.ActionAvailability;
import de.planmarshall.api.control.ArchiveCheck;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.control.EpicWaitReason;
import de.planmarshall.api.control.HoldChangedEvent;
import de.planmarshall.api.control.HoldKind;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.PlanSettingsRecord;
import de.planmarshall.api.control.PlanSettingsUpdateResult;
import de.planmarshall.api.control.ReviewDisposition;
import de.planmarshall.api.control.ReviewResource;
import de.planmarshall.api.control.TokenFigure;
import de.planmarshall.api.control.WorkActions;
import de.planmarshall.api.control.WorkRow;
import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.SseEvent;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.PlanActivity;
import de.planmarshall.api.process.EpicProcess;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.StateDefinition;

@DisplayName("ControlScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class ControlScenarioTest {

    private static final String AUTH_HEADER = "Authorization";
    private static final String SCOPE_ENDED = "scope.ended";
    private static final String READY = StandardScenarios.RUNNING_WORK + "#control.ready";
    /** The answer naming the open proposal of the plan fix-relay in the state control.chat. */
    private static final String PROPOSAL_ANSWER = new ProposalAnswerRequest("T-0003").toJson();

    @Nested
    @DisplayName("The actions of a plan")
    class PlanActions {

        @Test
        @DisplayName("serves the running, waiting, held, paused, and ended states")
        void everyPlanState() throws Exception {
            try (var runtime = MockRuntime.start(READY)) {
                assertEquals(StandardScenarios.RUNNING_WORK, runtime.currentScenarioName());
                assertEquals("control.ready", runtime.currentStateName());

                var running = actions(runtime, "fix-relay");
                assertEquals("running", running.state());
                assertEquals("relay-hardening", running.epicId());
                assertTrue(running.action("pause").available());
                assertTrue(running.action("cancel").available());
                assertNull(running.action("abandon"));

                assertEquals("waiting", actions(runtime, "drop-legacy-api").state());

                var held = actions(runtime, "relay-docs");
                assertEquals("held", held.state());
                assertEquals("held", held.holdKind());
                assertTrue(held.action("cancel").available());

                var paused = actions(runtime, "relay-metrics");
                assertEquals("paused", paused.state());
                assertTrue(paused.action("start").available());
                assertTrue(paused.action("abandon").available());
                assertFalse(paused.action("chat").available());
                assertEquals("no configuration of replan qualifies yet", paused.action("chat").reason());

                var ended = actions(runtime, "docs-typo");
                assertEquals("ended", ended.state());
                assertEquals(List.of("chat"), ended.actions().stream()
                        .map(ActionAvailability::action).toList());
            }
        }

        @Test
        @DisplayName("pauses at now, after the task, and after the phase, and withdraws the pause")
        void pausePointsAndWithdrawal() throws Exception {
            for (var point : List.of("now", "task", "phase")) {
                try (var runtime = MockRuntime.start(READY)) {
                    var paused = WorkActions.fromJson(
                            post(runtime, "/api/v1/plans/fix-relay/actions/pause",
                                    JsonTree.write(Map.of("point", point))).bodyText());
                    assertEquals("pausing", paused.state(), point);
                    assertEquals(point, paused.pausingPoint(), point);

                    var resumed = WorkActions.fromJson(
                            post(runtime, "/api/v1/plans/fix-relay/actions/start", "{}").bodyText());
                    assertEquals("running", resumed.state(), point);
                    assertNull(resumed.pausingPoint(), point);
                }
            }

            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK
                         + "#control.pause-withdrawn")) {
                assertEquals("running", actions(runtime, "fix-relay").state());
            }
        }

        @Test
        @DisplayName("a later activity event replaces the pause override in the plan's process")
        void laterActivityReplacesControlOverride() throws Exception {
            try (var runtime = MockRuntime.start(READY)) {
                assertEquals(200, post(runtime, "/api/v1/plans/relay-metrics/actions/start", "{}").status());
                assertEquals(200, post(runtime, "/api/v1/plans/relay-metrics/actions/pause",
                        JsonTree.write(Map.of("point", "task"))).status());
                var before = JsonTree.asObject(JsonTree.parse(
                        get(runtime, "/api/v1/plans/relay-metrics/process").body()));
                assertEquals("pausing", before.get("phase_state"));

                runtime.engine().broadcast("activity.changed",
                        Map.of("plan_id", "relay-metrics", "activity", "paused"));

                var after = JsonTree.asObject(JsonTree.parse(
                        get(runtime, "/api/v1/plans/relay-metrics/process").body()));
                assertAll(
                        () -> assertEquals("paused", after.get("phase_state")),
                        () -> assertEquals("paused", after.get("activity")));
            }
        }

        @Test
        @DisplayName("a late pause publication does not overwrite a newer start")
        void latePausePublicationDoesNotOverwriteLaterStart() throws Exception {
            try (var runtime = MockRuntime.start(READY)) {
                assertEquals(200, post(runtime, "/api/v1/plans/relay-metrics/actions/start", "{}").status());
                assertEquals(200, post(runtime, "/api/v1/plans/relay-metrics/actions/pause",
                        JsonTree.write(Map.of("point", "task"))).status());
                assertEquals(200, post(runtime, "/api/v1/plans/relay-metrics/actions/start", "{}").status());

                runtime.engine().broadcast("activity.changed",
                        Map.of("plan_id", "relay-metrics", "activity", "pausing", "point", "task"),
                        Map.of("$action_seq", 2));

                var process = JsonTree.asObject(JsonTree.parse(
                        get(runtime, "/api/v1/plans/relay-metrics/process").body()));
                assertAll(
                        () -> assertEquals("running", process.get("phase_state")),
                        () -> assertEquals("running", process.get("activity")));
            }
        }

        @Test
        @DisplayName("cancels a plan with its reason, abandons a paused one, and ends a held one")
        void ending() throws Exception {
            try (var runtime = MockRuntime.start(READY)) {
                var cancelReason = Generators.letterStrings(4, 12).next();
                var abandonReason = Generators.letterStrings(4, 12).next();
                var heldReason = Generators.letterStrings(4, 12).next();
                var cancelled = WorkActions.fromJson(post(runtime,
                        "/api/v1/plans/fix-relay/actions/cancel",
                        JsonTree.write(Map.of("reason", cancelReason, "close_pr", true)))
                        .bodyText());
                assertEquals("ended", cancelled.state());

                var abandoned = WorkActions.fromJson(post(runtime,
                        "/api/v1/plans/relay-metrics/actions/abandon",
                        JsonTree.write(Map.of("reason", abandonReason))).bodyText());
                assertEquals("ended", abandoned.state());

                var heldEnded = post(runtime, "/api/v1/plans/relay-docs/actions/cancel",
                        JsonTree.write(Map.of("reason", heldReason)));
                assertEquals(200, heldEnded.status());
                assertTrue(holds(runtime, "relay-docs").isEmpty());
            }
        }
    }

    @Nested
    @DisplayName("The holds")
    class Holds {

        @Test
        @DisplayName("shows an integrity hold with its file, digests and coded cause, and releases it by accept-edit")
        void integrityHold() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.holds")) {
                var holds = holds(runtime, "relay-cursor-order");
                assertEquals(1, holds.size());
                var hold = HoldRecord.fromMap(JsonTree.asObject(holds.getFirst()));
                assertEquals("integrity_hold", hold.kind());
                assertEquals("store_tampered", hold.cause());
                assertEquals("references.json", hold.filePath());
                assertEquals(4812L, hold.recordedSize());
                assertEquals(5034L, hold.currentSize());
                assertTrue(hold.offers("accept-edit"));
                assertTrue(hold.offers("cancel"));
                assertFalse(hold.offers("accept"));

                var accept = resolve(runtime, "relay-cursor-order", "H-0001", "accept-edit");
                assertEquals(Boolean.TRUE, accept.get("released"));
                assertEquals("running", actions(runtime, "relay-cursor-order").state());
            }
        }

        @Test
        @DisplayName("aborts a plan from its integrity hold with cancel and ends it")
        void abortFromIntegrityHold() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.holds")) {
                var abort = resolve(runtime, "relay-cursor-order", "H-0001", "cancel");
                assertEquals(Boolean.TRUE, abort.get("released"));
                assertEquals("ended", actions(runtime, "relay-cursor-order").state());
            }
        }

        @Test
        @DisplayName("releases a plan held for an overlap and leaves one an act does not resolve held")
        void overlapHold() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.holds")) {
                var hold = holds(runtime, "relay-docs").getFirst();
                var holdRecord = HoldRecord.fromMap(JsonTree.asObject(hold));
                assertEquals("held", holdRecord.kind());
                assertEquals("lost", holdRecord.cause());
                assertEquals(List.of("retry", "cancel"), holdRecord.acts());

                var retry = resolve(runtime, "relay-docs", "H-0002", "retry");
                assertEquals(Boolean.TRUE, retry.get("released"));
                assertEquals("running", actions(runtime, "relay-docs").state());
            }
        }

        @Test
        @DisplayName("rebaseline clears the project's changed git metadata holds across its plans only")
        void rebaselineClearsOnlyTheProjectsMetadataHolds() throws Exception {
            var holds = List.of(
                    Map.of("hold_id", "H-R1", "subject_id", "fix-relay", "kind", "integrity_hold",
                            "cause", "git_metadata_changed", "attempts", 0, "acts", List.of("rebaseline", "cancel")),
                    Map.of("hold_id", "H-R2", "subject_id", "drop-legacy-api", "kind", "integrity_hold",
                            "cause", "git_metadata_changed", "attempts", 0, "acts", List.of("rebaseline", "cancel")),
                    Map.of("hold_id", "H-R3", "subject_id", "session-log", "kind", "integrity_hold",
                            "cause", "git_metadata_changed", "attempts", 0, "acts", List.of("rebaseline", "cancel")),
                    Map.of("hold_id", "H-R4", "subject_id", "fix-relay", "kind", "held",
                            "cause", "lost", "attempts", 1, "acts", List.of("retry", "cancel")),
                    Map.of("hold_id", "H-R5", "subject_id", "relay-metrics", "kind", "integrity_hold",
                            "cause", "git_metadata_changed", "attempts", 0, "acts", List.of("rebaseline", "cancel")),
                    Map.of("hold_id", "H-R6", "subject_id", "relay-cursor-order", "kind", "integrity_hold",
                            "cause", "git_metadata_changed", "attempts", 0, "acts", List.of("rebaseline", "cancel")));
            var plans = List.of(
                    Map.of("plan_id", "fix-relay", "state", "held"),
                    Map.of("plan_id", "drop-legacy-api", "state", "held"),
                    Map.of("plan_id", "relay-metrics", "state", "held"),
                    Map.of("plan_id", "relay-cursor-order", "state", "held"),
                    Map.of("plan_id", "session-log", "state", "held"));
            var representation = Map.of(
                    "scope", Map.of("kind", "workspace", "project_id", "pm-mcp-clients"),
                    "state", Map.of("state_id", "control.rebaseline"),
                    "facts", Map.of("summary", "A project's changed git metadata", "runtime",
                            Map.of("control", Map.of("plans", plans, "holds", holds))),
                    "links", List.of());
            var base = ScenarioLoader.load(StandardScenarios.RUNNING_WORK);
            var states = new LinkedHashMap<>(base.states());
            states.put("control.rebaseline", new StateDefinition(representation, Map.of(), List.of(), null));
            var scenario = new Scenario(base.formatVersion(), base.name(),
                    base.description(), "control.rebaseline", base.pairingCode(), base.routes(), states);

            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(base.name())
                         .initialScenario(scenario).timing(MockTiming.ORDERED).build())) {
                runtime.engine().broadcast("activity.changed", Map.of("plan_id", "relay-metrics",
                        "activity", "held"));
                assertEquals("held", processActivity(runtime, "relay-metrics"));
                var rebaseline = resolve(runtime, "fix-relay", "H-R1", "rebaseline");

                assertAll("rebaseline clears the project's metadata holds and keeps the others",
                        () -> assertEquals(Boolean.TRUE, rebaseline.get("released")),
                        () -> assertEquals(List.of("H-R4"), holdIds(runtime, "fix-relay")),
                        () -> assertTrue(holds(runtime, "drop-legacy-api").isEmpty()),
                        () -> assertTrue(holds(runtime, "relay-metrics").isEmpty()),
                        () -> assertEquals(List.of("H-R3"), holdIds(runtime, "session-log")),
                        () -> assertEquals(List.of("H-R6"), holdIds(runtime, "relay-cursor-order")),
                        () -> assertEquals("held", actions(runtime, "fix-relay").state()),
                        () -> assertEquals("running", actions(runtime, "relay-metrics").state()),
                        () -> assertEquals("running", processActivity(runtime, "relay-metrics")));

                // An unknown project clears only the named plan's hold, never a foreign project's.
                resolve(runtime, "relay-cursor-order", "H-R6", "rebaseline");
                assertAll("rebaseline for an unknown project leaves other projects untouched",
                        () -> assertTrue(holds(runtime, "relay-cursor-order").isEmpty()),
                        () -> assertEquals(List.of("H-R3"), holdIds(runtime, "session-log")),
                        () -> assertEquals(List.of("H-R4"), holdIds(runtime, "fix-relay")));
            }
        }

        private static String processActivity(MockRuntime runtime, String planId) throws Exception {
            return JsonTree.string(JsonTree.asObject(JsonTree.parse(
                    get(runtime, "/api/v1/plans/" + planId + "/process").body())), "activity");
        }

        private static List<String> holdIds(MockRuntime runtime, String planId) throws Exception {
            return holds(runtime, planId).stream()
                    .map(hold -> JsonTree.string(JsonTree.asObject(hold), "hold_id"))
                    .toList();
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("cancelling a held plan announces hold.cleared and scope.ended and empties holds")
        void planCancelClearsHoldAndAnnouncesIt() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.holds")) {
                var reason = Generators.letterStrings(4, 12).next();
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                try (var stream = client.open(HttpRequest.get("/api/v1/plans/relay-cursor-order/events")
                             .withHeader(AUTH_HEADER, auth))) {
                    var cancelled = post(runtime, "/api/v1/plans/relay-cursor-order/actions/cancel",
                            JsonTree.write(Map.of("reason", reason)));
                    assertEquals(200, cancelled.status());

                    var events = drainPlanEvents(runtime, stream, "relay-cursor-order");
                    var cleared = events.stream()
                            .filter(e -> HoldChangedEvent.EVENT_CLEARED.equals(e.event()))
                            .toList();
                    var planCancelled = events.stream()
                            .filter(e -> SCOPE_ENDED.equals(e.event()))
                            .toList();

                    assertAll("cancelling held plan clears hold H-0001 and emits hold.cleared and scope.ended",
                            () -> assertTrue(holds(runtime, "relay-cursor-order").isEmpty(), "holds should be empty"),
                            () -> assertEquals(1, cleared.size(), "one hold.cleared expected: " + events),
                            () -> assertEquals("H-0001", member(cleared.getFirst(), "hold_id")),
                            () -> assertEquals(1, planCancelled.size(), "one scope.ended expected: " + events),
                            () -> assertEquals(reason, JsonTree.string(
                                    JsonTree.asObject(JsonTree.parse(planCancelled.getFirst().data())), "reason")));
                }
            }
        }
    }

    @Nested
    @DisplayName("The overdue hold")
    class OverdueHold {

        private static final String OVERDUE = StandardScenarios.RUNNING_WORK + "#control.overdue";
        private static final String OVERDUE_CLEARS = StandardScenarios.RUNNING_WORK + "#control.overdue-clears";

        @Test
        @DisplayName("serves one overdue hold with what it awaits and its three acts, in a state of its own")
        void servesTheOverdueHold() throws Exception {
            try (var runtime = MockRuntime.start(OVERDUE)) {
                var holds = holds(runtime, "fix-relay");
                assertEquals(1, holds.size(), holds.toString());
                var hold = HoldRecord.fromMap(JsonTree.asObject(holds.getFirst()));
                var awaited = hold.awaited();
                assertNotNull(awaited, "an overdue hold names what its scope awaits");
                assertAll(
                        () -> assertEquals(HoldKind.OVERDUE, HoldKind.fromValue(hold.kind())),
                        () -> assertEquals("no_change", hold.cause()),
                        () -> assertEquals(List.of("observe_now", "cancel_run", "cancel"), hold.acts()),
                        () -> assertEquals(Instant.parse("2026-10-16T14:49:00Z"), hold.since()),
                        () -> assertEquals("wait", awaited.kind()),
                        () -> assertEquals("ci-214", awaited.id()),
                        () -> assertEquals(Instant.parse("2026-10-16T13:30:00Z"), awaited.since()),
                        () -> assertEquals(Duration.ofMinutes(15), awaited.duration()),
                        () -> assertEquals(Instant.parse("2026-10-16T14:02:00Z"), awaited.lastChange()),
                        () -> assertEquals("running", actions(runtime, "fix-relay").state(),
                                "an overdue wait goes on: the plan's route is unchanged"));
            }
        }

        @Test
        @DisplayName("lists the overdue plan among what needs the operator, and leaves the start state as it is")
        void listsTheOverdueNeed() throws Exception {
            List<NeedsOperatorItem> startNeeds;
            try (var start = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                startNeeds = needs(start);
                assertTrue(holds(start, "fix-relay").isEmpty(), "the start state has no hold on fix-relay");
            }
            try (var overdue = MockRuntime.start(OVERDUE)) {
                var overdueNeeds = needs(overdue);
                var added = overdueNeeds.stream().filter(item -> item.kind() == NeedsOperatorKind.OVERDUE).toList();
                var rest = overdueNeeds.stream().filter(item -> item.kind() != NeedsOperatorKind.OVERDUE).toList();
                assertAll(
                        () -> assertTrue(startNeeds.stream().noneMatch(item -> item.kind() == NeedsOperatorKind.OVERDUE),
                                startNeeds.toString()),
                        () -> assertEquals(1, added.size(), overdueNeeds.toString()),
                        () -> assertEquals("fix-relay", added.getFirst().plan().id()),
                        () -> assertEquals("/api/v1/plans/fix-relay", added.getFirst().link()),
                        () -> assertEquals("plan", added.getFirst().blocks()),
                        () -> assertEquals(Instant.parse("2026-10-16T14:49:00Z"), added.getFirst().since()),
                        () -> assertEquals(Set.copyOf(startNeeds), Set.copyOf(rest),
                                "the other needs of the scenario stay as they are"));
            }
        }

        private static List<NeedsOperatorItem> needs(MockRuntime runtime) throws Exception {
            return NeedsOperatorPage.fromJson(get(runtime, "/api/v1/machine/needs-operator").bodyText()).items();
        }

        @Test
        @DisplayName("observe_now keeps the hold where the state scripts no change, and counts no attempt")
        void observeNowKeepsTheHold() throws Exception {
            try (var runtime = MockRuntime.start(OVERDUE)) {
                var observed = resolve(runtime, "fix-relay", "H-2001", "observe_now");

                var holds = holds(runtime, "fix-relay");
                assertAll(
                        () -> assertEquals(Boolean.FALSE, observed.get("released")),
                        () -> assertNotNull(observed.get("cause")),
                        () -> assertEquals(1, holds.size()),
                        () -> assertEquals(0, HoldRecord.fromMap(JsonTree.asObject(holds.getFirst())).attempts()),
                        () -> assertNotNull(HoldRecord.fromMap(JsonTree.asObject(holds.getFirst())).awaited()));
            }
        }

        @Test
        @DisplayName("observe_now releases the hold where the state scripts an observed change")
        void observeNowReleasesTheHold() throws Exception {
            try (var runtime = MockRuntime.start(OVERDUE_CLEARS)) {
                var observed = resolve(runtime, "fix-relay", "H-2001", "observe_now");

                assertAll(
                        () -> assertEquals(Boolean.TRUE, observed.get("released")),
                        () -> assertTrue(holds(runtime, "fix-relay").isEmpty()),
                        () -> assertEquals("running", actions(runtime, "fix-relay").state()));
            }
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"control.overdue", "control.overdue-clears"})
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("cancel_run releases the hold and announces hold.cleared, whatever the state scripts for observe_now")
        void cancelRunReleasesTheHold(String state) throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#" + state)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                try (var stream = client.open(HttpRequest.get("/api/v1/plans/fix-relay/events")
                             .withHeader(AUTH_HEADER, "Bearer " + runtime.token()))) {
                    var cancelled = resolve(runtime, "fix-relay", "H-2001", "cancel_run");

                    var cleared = drainPlanEvents(runtime, stream, "fix-relay").stream()
                            .filter(e -> HoldChangedEvent.EVENT_CLEARED.equals(e.event()))
                            .toList();
                    assertAll(
                            () -> assertEquals(Boolean.TRUE, cancelled.get("released")),
                            () -> assertTrue(holds(runtime, "fix-relay").isEmpty()),
                            () -> assertEquals(1, cleared.size(), cleared.toString()),
                            () -> assertEquals("H-2001", member(cleared.getFirst(), "hold_id")),
                            () -> assertEquals("running", actions(runtime, "fix-relay").state(),
                                    "the plan goes on: the wait routes the cancelled run"));
                }
            }
        }

        @Test
        @DisplayName("cancel ends the plan from its overdue hold, and an act the hold does not offer is refused")
        void endPlanEndsThePlan() throws Exception {
            try (var runtime = MockRuntime.start(OVERDUE)) {
                var refused = post(runtime, "/api/v1/plans/fix-relay/holds/H-2001/resolve",
                        JsonTree.write(Map.of("act", "retry")));
                var ended = resolve(runtime, "fix-relay", "H-2001", "cancel");

                assertAll(
                        () -> assertEquals(409, refused.status(), refused.bodyText()),
                        () -> assertEquals(Boolean.TRUE, ended.get("released")),
                        () -> assertEquals("ended", actions(runtime, "fix-relay").state()));
            }
        }
    }

    @Nested
    @DisplayName("A plan's settings")
    class Settings {

        @Test
        @DisplayName("guards the revision, applies a change, and refuses a value")
        void revisionGuard() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.settings")) {
                var settings = PlanSettingsRecord.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/settings").bodyText());
                assertEquals(7, settings.revision());
                assertEquals("project", settings.value("landing").origin());
                assertEquals("plan", settings.value("asking").origin());

                var stale = put(runtime, "/api/v1/plans/fix-relay/settings",
                        JsonTree.write(Map.of("aspect", "method", "value", "method.tests-after",
                                "revision", 6)));
                assertEquals(409, stale.status());
                var conflict = PlanSettingsUpdateResult.fromJson(stale.bodyText());
                assertTrue(conflict.conflict());
                assertEquals("method.test-first", conflict.currentValue());

                var applied = PlanSettingsUpdateResult.fromJson(put(runtime,
                        "/api/v1/plans/fix-relay/settings",
                        JsonTree.write(Map.of("aspect", "method", "value", "method.tests-after",
                                "revision", 7))).bodyText());
                assertTrue(applied.applied());
                assertEquals(8, applied.revision());

                var refused = put(runtime, "/api/v1/plans/fix-relay/settings",
                        JsonTree.write(Map.of("aspect", "landing", "value", "landing.main",
                                "revision", 8)));
                assertEquals(400, refused.status());
                var refusal = JsonTree.asObject(JsonTree.parse(refused.bodyText()));
                assertEquals(ApiErrorCode.INVALID_ARGUMENTS,
                        ApiErrorCode.fromWireOrNull(JsonTree.string(refusal, "error")),
                        "the refusal is a member of the closed catalogue");
                assertEquals("the base branch of pm-mcp-clients is protected", JsonTree.string(refusal, "reason"));
                assertEquals(8, PlanSettingsRecord.fromJson(
                                get(runtime, "/api/v1/plans/fix-relay/settings").bodyText()).revision(),
                        "a refused value changes nothing");

                var tooLate = put(runtime, "/api/v1/plans/docs-typo/settings",
                        JsonTree.write(Map.of("aspect", "method", "value", "method.tests-after",
                                "revision", 1)));
                assertEquals(409, tooLate.status());
                var late = PlanSettingsUpdateResult.fromJson(tooLate.bodyText());
                assertFalse(late.applied());
                assertEquals("ended", late.restoreState());
            }
        }
    }

    @Nested
    @DisplayName("The epic")
    class Epic {

        @Test
        @DisplayName("serves the resource with its rows, waits, and archive check")
        void resource() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var epic = EpicResource.fromJson(get(runtime, "/api/v1/epics/relay-hardening").bodyText());
                assertEquals("relay-hardening", epic.epicId());
                assertEquals("pm-mcp-clients", epic.projectId());
                assertEquals("running", epic.state());
                assertTrue(epic.autoStart());
                assertEquals(3, epic.scope());
                assertEquals(2, epic.workstreams().size());

                var auth = epic.workstreams().get(1);
                assertEquals(EpicWaitReason.DEPENDENCY, auth.rows().get(1).waits());
                assertEquals("relay-auth-v2", auth.rows().get(1).waitPlanId());
                var docs = auth.rows().get(2);
                assertEquals(EpicWaitReason.OVERLAP, docs.waits());
                assertEquals(1, docs.overlapFiles().size());

                var check = ArchiveCheck.fromJson(
                        get(runtime, "/api/v1/epics/relay-hardening/archive-check").bodyText());
                assertFalse(check.passed());
                assertEquals(3, check.carriedFindings());
                assertEquals(5, check.carriedWatches());
                assertEquals("review-findings", check.lines().get(2).action());
            }
        }

        @Test
        @DisplayName("serves the process of a known epic without its own process route")
        void processOfKnownEpic() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var response = get(runtime, "/api/v1/epics/relay-docs-epic/process");

                assertEquals(200, response.status());
                assertEquals("relay-docs-epic", EpicProcess.fromJson(response.bodyText()).epicId());
            }
        }

        @Test
        @DisplayName("serves a shipped row's plan as an ended plan, never done")
        void endedRowServesEndedActivity() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var process = ProcessTree.fromJson(
                        get(runtime, "/api/v1/plans/relay-reconnect-backoff/process").bodyText());

                assertEquals(PlanActivity.ENDED.value(), process.phaseState());
            }
        }

        @Test
        @DisplayName("serves a row that waits for the operator with the vocabulary's own spelling")
        void waitingRowServesTheVocabularySpelling() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var process = ProcessTree.fromJson(
                        get(runtime, "/api/v1/plans/relay-auth-v2/process").bodyText());

                assertEquals(PlanActivity.WAITING_FOR_YOU.value(), process.phaseState());
            }
        }

        @Test
        @DisplayName("disables archive while the ledger lands and switches automatic to a named value")
        void actionsAndAuto() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var landing = WorkActions.fromJson(get(runtime,
                        "/api/v1/epics/relay-docs-epic/actions").bodyText());
                assertEquals("landing", landing.state());
                assertFalse(landing.action("archive").available());
                assertEquals("the ledger is landing", landing.action("archive").reason());

                var autoOff = post(runtime, "/api/v1/epics/relay-hardening/actions/auto",
                        JsonTree.write(Map.of("mode", "off")));
                assertEquals(Boolean.FALSE, JsonTree.asObject(JsonTree.parse(autoOff.bodyText()))
                        .get("auto_enabled"));
                var autoOn = post(runtime, "/api/v1/epics/relay-hardening/actions/auto",
                        JsonTree.write(Map.of("mode", "on")));
                assertEquals(Boolean.TRUE, JsonTree.asObject(JsonTree.parse(autoOn.bodyText()))
                        .get("auto_enabled"));
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("cancels the epic's plans too when with_plans is true and leaves them when it is false")
        void cancelWithPlans() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var reason = Generators.letterStrings(4, 12).next();
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                try (var stream = client.open(HttpRequest.get("/api/v1/plans/relay-cursor-order/events")
                             .withHeader(AUTH_HEADER, auth))) {
                    // A pause before the epic ends leaves an override that the end must win over,
                    // also on fix-relay's static process route.
                    var paused = post(runtime, "/api/v1/plans/fix-relay/actions/pause",
                            JsonTree.write(Map.of("point", "task")));
                    assertEquals(200, paused.status());
                    var cancelled = post(runtime, "/api/v1/epics/relay-hardening/actions/cancel",
                            JsonTree.write(Map.of("reason", reason, "with_plans", true)));
                    var endedProcess = JsonTree.asObject(
                            JsonTree.parse(get(runtime, "/api/v1/plans/fix-relay/process").body()));

                    var event = stream.events().next();
                    assertNotNull(event, "the stream ended");
                    assertEquals(SCOPE_ENDED, event.event());
                    assertEquals("relay-cursor-order", member(event, "id"));

                    var statuses = rowStatuses(epic(runtime, "relay-hardening"));
                    assertAll("the epic and the plans that ran have ended",
                            () -> assertEquals(200, cancelled.status()),
                            () -> assertEquals("ended", epic(runtime, "relay-hardening").state()),
                            () -> assertEquals(7, statuses.size()),
                            () -> assertEquals("shipped", statuses.getFirst(),
                                    "a plan that already landed keeps the outcome it ended with"),
                            () -> assertEquals(1, statuses.stream().filter("shipped"::equals).count()),
                            () -> assertEquals(6, statuses.stream().filter("cancelled"::equals).count()),
                            () -> assertEquals("ended", actions(runtime, "relay-cursor-order").state()),
                            () -> assertEquals("ended", actions(runtime, "relay-docs").state()),
                            () -> assertEquals("ended", endedProcess.get("phase_state")),
                            () -> assertEquals("ended", actions(runtime, "fix-relay").state(),
                                    "a plan the epic names without a row of its own ends too"));
                }
            }

            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var reason = Generators.letterStrings(4, 12).next();

                // The CLI's own path: the flat form of the epic's cancel.
                var cancelled = post(runtime, "/api/v1/epics/relay-hardening/cancel",
                        JsonTree.write(Map.of("reason", reason, "with_plans", false)));

                var statuses = rowStatuses(epic(runtime, "relay-hardening"));
                assertAll("the epic has ended and its plans have not",
                        () -> assertEquals(200, cancelled.status()),
                        () -> assertEquals("ended", epic(runtime, "relay-hardening").state()),
                        () -> assertEquals("running", statuses.get(1)),
                        () -> assertEquals("held", actions(runtime, "relay-cursor-order").state()),
                        () -> assertEquals("running", actions(runtime, "fix-relay").state()));
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("brings an already-ended plan's row to cancelled without a second scope.ended")
        void cancelBringsEndedPlanRowToCancelledWithoutSecondEvent() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var planReason = Generators.letterStrings(4, 12).next();
                var epicReason = Generators.letterStrings(4, 12).next();
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                try (var stream = client.open(HttpRequest.get("/api/v1/plans/relay-cursor-order/events")
                             .withHeader(AUTH_HEADER, auth))) {
                    var planCancel = post(runtime, "/api/v1/plans/relay-cursor-order/actions/cancel",
                            JsonTree.write(Map.of("reason", planReason)));
                    assertEquals(200, planCancel.status());

                    var epicCancel = post(runtime, "/api/v1/epics/relay-hardening/actions/cancel",
                            JsonTree.write(Map.of("reason", epicReason, "with_plans", true)));
                    assertEquals(200, epicCancel.status());

                    var cancelledEvents = drainPlanEvents(runtime, stream, "relay-cursor-order").stream()
                            .filter(e -> SCOPE_ENDED.equals(e.event()))
                            .toList();

                    var epicResource = epic(runtime, "relay-hardening");
                    var statuses = rowStatuses(epicResource);
                    var cursorRow = epicResource.workstreams().stream()
                            .flatMap(ws -> ws.rows().stream())
                            .filter(row -> "relay-cursor-order".equals(row.planId()))
                            .findFirst()
                            .orElseThrow();
                    assertAll("ended plan row is cancelled, every non-shipped row is cancelled, and one scope.ended fired",
                            () -> assertEquals("cancelled", cursorRow.status()),
                            () -> assertEquals(7, statuses.size()),
                            () -> assertEquals("shipped", statuses.getFirst()),
                            () -> assertEquals(1, statuses.stream().filter("shipped"::equals).count()),
                            () -> assertEquals(6, statuses.stream().filter("cancelled"::equals).count(),
                                    "every non-shipped row should be cancelled: " + statuses),
                            () -> assertEquals(1, cancelledEvents.size(), "exactly one scope.ended expected"),
                            () -> assertEquals(planReason,
                                    JsonTree.string(JsonTree.asObject(
                                            JsonTree.parse(cancelledEvents.getFirst().data())), "reason")));
                }
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("the epic's settings store how many of its plans run at once, and refuse less than one and a fraction")
        void epicSettingsStoreTheScope() throws Exception {
            var scope = Generators.integers(4, 9).next();
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var stored = put(runtime, "/api/v1/epics/relay-hardening/settings",
                        JsonTree.write(Map.of("parallelization_scope", scope)));
                var refused = put(runtime, "/api/v1/epics/relay-hardening/settings",
                        JsonTree.write(Map.of("parallelization_scope", 0)));
                var fraction = put(runtime, "/api/v1/epics/relay-hardening/settings",
                        "{\"parallelization_scope\":" + scope + ".0000000000000001}");

                assertEquals(200, stored.status(), stored.bodyText());
                assertEquals(400, refused.status(), refused.bodyText());
                assertEquals(400, fraction.status(), fraction.bodyText());
                assertEquals(scope, epic(runtime, "relay-hardening").scope());
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("an epic cancel keeps the outcome of a plan that ended by a scope.ended event")
        void cancelKeepsTheOutcomeOfAnEndedPlan() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                runtime.engine().broadcast(SCOPE_ENDED,
                        Map.of("kind", "plan", "id", "relay-cursor-order", "outcome", "failed",
                                "scope", Map.of("kind", "plan", "id", "relay-cursor-order",
                                        "project_id", "pm-mcp-clients")));

                var cancelled = post(runtime, "/api/v1/epics/relay-hardening/actions/cancel",
                        JsonTree.write(Map.of("reason", Generators.letterStrings(4, 12).next(), "with_plans",
                                true)));
                assertEquals(200, cancelled.status());

                var cursorRow = epic(runtime, "relay-hardening").workstreams().stream()
                        .flatMap(workspace -> workspace.rows().stream())
                        .filter(row -> "relay-cursor-order".equals(row.planId()))
                        .findFirst()
                        .orElseThrow();
                assertEquals("failed", cursorRow.status(),
                        "a plan that ended by scope.ended keeps the outcome it ended with");
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("epic cancel with with_plans announces hold.cleared for a held plan")
        void epicCancelAnnouncesHoldCleared() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                assertEquals("held", actions(runtime, "relay-cursor-order").state());
                var reason = Generators.letterStrings(4, 12).next();
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                try (var stream = client.open(HttpRequest.get("/api/v1/plans/relay-cursor-order/events")
                             .withHeader(AUTH_HEADER, auth))) {
                    var cancelled = post(runtime, "/api/v1/epics/relay-hardening/actions/cancel",
                            JsonTree.write(Map.of("reason", reason, "with_plans", true)));
                    assertEquals(200, cancelled.status());

                    var events = drainPlanEvents(runtime, stream, "relay-cursor-order");
                    var cleared = events.stream()
                            .filter(e -> HoldChangedEvent.EVENT_CLEARED.equals(e.event()))
                            .toList();

                    assertAll("epic cancel clears holds and publishes hold.cleared on plan stream",
                            () -> assertTrue(holds(runtime, "relay-cursor-order").isEmpty(), "holds should be empty"),
                            () -> assertEquals(1, cleared.size(), "one hold.cleared expected: " + events),
                            () -> assertEquals("H-0001", member(cleared.getFirst(), "hold_id")));
                }
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("epic cancel with with_plans clears and announces holds left on an already-ended plan")
        void epicCancelClearsHoldLeftOnAlreadyEndedPlan() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                runtime.engine().broadcast(SCOPE_ENDED, Map.of("kind", "plan", "id", "relay-cursor-order"));
                var reason = Generators.letterStrings(4, 12).next();
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                try (var stream = client.open(HttpRequest.get("/api/v1/plans/relay-cursor-order/events")
                             .withHeader(AUTH_HEADER, auth))) {
                    var cancelled = post(runtime, "/api/v1/epics/relay-hardening/actions/cancel",
                            JsonTree.write(Map.of("reason", reason, "with_plans", true)));
                    assertEquals(200, cancelled.status());

                    var events = drainPlanEvents(runtime, stream, "relay-cursor-order");
                    var cleared = events.stream()
                            .filter(e -> HoldChangedEvent.EVENT_CLEARED.equals(e.event()))
                            .toList();
                    var planCancelled = events.stream()
                            .filter(e -> SCOPE_ENDED.equals(e.event()))
                            .toList();

                    assertAll("ended child hold is cleared and announced without a second scope.ended",
                            () -> assertTrue(holds(runtime, "relay-cursor-order").isEmpty(), "holds should be empty"),
                            () -> assertEquals(1, cleared.size(), "one hold.cleared expected: " + events),
                            () -> assertEquals("H-0001", member(cleared.getFirst(), "hold_id")),
                            () -> assertTrue(planCancelled.isEmpty(),
                                    "no second scope.ended expected: " + planCancelled));
                }
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("starts the epic's next launchable row with its event, and says why nothing starts when none can")
        void nextPlan() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                try (var stream = client.open(HttpRequest.get("/api/v1/plans/relay-reconnect-metrics/events")
                             .withHeader(AUTH_HEADER, auth))) {
                    var answer = JsonTree.asObject(JsonTree.parse(
                            post(runtime, "/api/v1/epics/relay-hardening/actions/next", "{}").bodyText()));
                    assertEquals("relay-reconnect-metrics", JsonTree.string(answer, "started_plan"));

                    var event = stream.events().next();
                    assertNotNull(event, "the stream ended");
                    assertEquals("activity.changed", event.event());
                    assertEquals("relay-reconnect-metrics",
                            JsonTree.string(JsonTree.asObject(JsonTree.parse(event.data())), "plan_id"));
                }

                assertEquals("running", rowStatuses(epic(runtime, "relay-hardening")).get(3));

                var none = JsonTree.asObject(JsonTree.parse(
                        post(runtime, "/api/v1/epics/relay-hardening/actions/next", "{}").bodyText()));
                var rows = JsonTree.asArray(none.get("not_started"));
                assertAll("nothing was started and the answer names why, per row",
                        () -> assertNull(none.get("started_plan")),
                        () -> assertNotNull(rows, "the answer names the rows that cannot start"),
                        () -> assertTrue(rows.stream().map(JsonTree::asObject)
                                        .anyMatch(row -> "dependency".equals(JsonTree.string(row, "wait_reason"))),
                                String.valueOf(rows)),
                        () -> assertTrue(rows.stream().map(JsonTree::asObject)
                                        .anyMatch(row -> "overlap".equals(JsonTree.string(row, "wait_reason"))),
                                String.valueOf(rows)));
            }
        }

        @Test
        @DisplayName("starts one plan over the full scope on over_scope and leaves the scope as it is")
        void nextPlanOverTheFullScope() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
                var next = "/api/v1/epics/relay-hardening/actions/next";
                var scope = epic(runtime, "relay-hardening").scope();

                var refused = JsonTree.asObject(JsonTree.parse(
                        post(runtime, next, "{\"over_scope\":false}").bodyText()));
                var started = JsonTree.asObject(JsonTree.parse(
                        post(runtime, next, "{\"over_scope\":true}").bodyText()));

                assertAll("only the operator's answer starts a plan over the scope",
                        () -> assertNull(refused.get("started_plan"), refused.toString()),
                        () -> assertEquals("relay-reconnect-metrics", started.get("started_plan")),
                        () -> assertEquals("running", rowStatuses(epic(runtime, "relay-hardening")).get(3)),
                        () -> assertEquals(scope, epic(runtime, "relay-hardening").scope()));
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("does not start a staged row whose plan an event already ended")
        void endedPlanIsNotStarted() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                runtime.engine().broadcast(SCOPE_ENDED, Map.of("kind", "plan", "id", "relay-reconnect-metrics"));

                var answer = JsonTree.asObject(JsonTree.parse(
                        post(runtime, "/api/v1/epics/relay-hardening/actions/next", "{}").bodyText()));

                assertAll("the row is neither started nor named as one that waits",
                        () -> assertNull(answer.get("started_plan")),
                        () -> assertTrue(JsonTree.asArray(answer.get("not_started")).stream()
                                        .map(JsonTree::asObject)
                                        .noneMatch(row -> "relay-reconnect-metrics".equals(
                                                JsonTree.string(row, "plan_id"))),
                                String.valueOf(answer.get("not_started"))),
                        () -> assertEquals("staged", rowStatuses(epic(runtime, "relay-hardening")).get(3)));
            }
        }

        @Test
        @DisplayName("serves a manual epic whose completion review runs first")
        void manualEpicReviewFirst() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.archive")) {
                var check = ArchiveCheck.fromJson(
                        get(runtime, "/api/v1/epics/relay-docs-epic/archive-check").bodyText());
                assertTrue(check.completionReviewFirst());
            }
        }

        @Test
        @DisplayName("serves tokens as a floor per plan, and not measured at all")
        void tokens() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.tokens")) {
                var tokens = JsonTree.asObject(JsonTree.parse(
                        get(runtime, "/api/v1/epics/relay-hardening/tokens").body()));
                assertEquals(Boolean.FALSE, tokens.get("not_measured"));
                var figure = TokenFigure.fromMap(JsonTree.object(tokens, "total"));
                assertEquals(3_860_000L, figure.total());
                assertTrue(figure.floor());
                assertEquals(1, figure.notMeasuredTasks());

                assertEquals(1_400_000L, TokenFigure.fromJson(
                        get(runtime, "/api/v1/plans/relay-reconnect-backoff/tokens").bodyText()).total());

                var unmeasured = JsonTree.asObject(JsonTree.parse(
                        get(runtime, "/api/v1/epics/relay-docs-epic/tokens").body()));
                assertEquals(Boolean.TRUE, unmeasured.get("not_measured"));
                assertFalse(TokenFigure.fromMap(JsonTree.object(unmeasured, "total")).measured());
            }
        }
    }

    @Nested
    @DisplayName("The chat")
    class Chat {

        @Test
        @DisplayName("serves a plan's read-back, an epic's chat, and a chat about ended work")
        void chats() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.chat")) {
                var chat = ChatResource.fromJson(get(runtime, "/api/v1/plans/fix-relay/chat").bodyText());
                assertEquals("replan", chat.role().name());
                assertEquals(ChatScopeKind.PLAN, chat.scope());
                assertEquals(ChatStatus.READ_BACK, chat.state());
                assertTrue(chat.hasProposal());
                assertEquals(3, chat.turns().size());

                assertEquals("decompose", ChatResource.fromJson(
                        get(runtime, "/api/v1/epics/relay-hardening/chat").bodyText()).role().name());

                var ended = ChatResource.fromJson(get(runtime, "/api/v1/plans/docs-typo/chat").bodyText());
                assertEquals(ChatScopeKind.ARCHIVE, ended.scope());
                assertFalse(ended.hasProposal());
            }
        }

        @Test
        @DisplayName("accepts a proposal once, refuses a second, and carries the chat on with a turn")
        void proposalAndTurn() throws Exception {
            // Ordered timing plays the reply to its end before the message's 202 arrives.
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                         .scenario(StandardScenarios.RUNNING_WORK + "#control.chat").timing(MockTiming.ORDERED).build())) {
                var accepted = ChatResource.fromJson(post(runtime,
                        "/api/v1/plans/fix-relay/chat/proposal/accept", PROPOSAL_ANSWER).bodyText());
                assertEquals(ChatStatus.TURN, accepted.state());
                assertFalse(accepted.hasProposal());
                assertEquals(ProposalState.ACCEPTED, Objects.requireNonNull(accepted.proposal()).state());

                assertEquals(409, post(runtime, "/api/v1/plans/fix-relay/chat/proposal/accept",
                        PROPOSAL_ANSWER).status());

                var message = new ChatTurnRequest(Generators.letterStrings(4, 12).next(),
                        Generators.letterStrings(8, 12).next());
                var turned = post(runtime, "/api/v1/plans/fix-relay/chat/turns", message.toJson());
                assertEquals(ChatTurnAccepted.HTTP_STATUS, turned.status());
                var operatorTurnId = ChatTurnAccepted.fromJson(turned.bodyText()).turnId();

                // The role's second reply of the scripted conversation makes a new proposal, a turn of its own.
                var chat = ChatResource.fromJson(get(runtime, "/api/v1/plans/fix-relay/chat").bodyText());
                assertEquals(ChatStatus.READ_BACK, chat.state());
                assertEquals(6, chat.turns().size());
                var operatorTurn = chat.turns().get(3);
                assertEquals(operatorTurnId, operatorTurn.turnId());
                assertTrue(operatorTurn.isOperator());
                assertEquals(message.text(), operatorTurn.text());
            }
        }

        @Test
        @DisplayName("rejects a proposal and then has none left to accept")
        void reject() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.chat")) {
                var rejected = ChatResource.fromJson(post(runtime,
                        "/api/v1/plans/fix-relay/chat/proposal/reject", PROPOSAL_ANSWER).bodyText());
                assertFalse(rejected.hasProposal());
                assertEquals(ProposalState.REJECTED, Objects.requireNonNull(rejected.proposal()).state());
                assertEquals(ChatStatus.TURN, rejected.state());
                assertEquals(409, post(runtime, "/api/v1/plans/fix-relay/chat/proposal/accept",
                        PROPOSAL_ANSWER).status());
            }
        }
    }

    @Nested
    @DisplayName("The review")
    class Review {

        @Test
        @DisplayName("serves every disposition and marks an item from outside the machine untrusted")
        void dispositions() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.review")) {
                var review = ReviewResource.fromJson(get(runtime,
                        "/api/v1/epics/relay-hardening/registers/findings").bodyText());
                assertEquals("findings", review.register());
                assertEquals(2, review.decided());
                assertEquals(3, review.total());
                assertEquals(1, review.openItems().size());
                assertEquals(ReviewDisposition.OPEN, review.item("F-0004").disposition());
                assertTrue(review.item("F-0005").isUntrusted());
                assertEquals(ReviewDisposition.DROPPED, review.item("F-0006").disposition());

                var watches = ReviewResource.fromJson(get(runtime,
                        "/api/v1/epics/relay-hardening/registers/watches").bodyText());
                assertEquals("watches", watches.register());
                assertEquals(2, watches.items().size());
            }
        }

        @Test
        @DisplayName("names the version of each item's record, and leaves the route of before")
        void versions() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.review")) {
                var items = JsonTree.asObject(JsonTree.parse(
                        get(runtime, "/api/v1/epics/relay-hardening/registers/findings").body())).get("items");
                for (var item : JsonTree.asArray(items)) {
                    var version = JsonTree.string(JsonTree.asObject(item), "version");
                    assertTrue(version != null && version.matches("sha256:[0-9a-f]{64}"), String.valueOf(item));
                }
                assertEquals(404, get(runtime, "/api/v1/epics/relay-hardening/review").status());
            }
        }
    }

    @Nested
    @DisplayName("An act the state does not offer")
    class ActNotOffered {

        @Test
        @DisplayName("is refused act_not_available for a plan, whether absent or disabled")
        void planActs() throws Exception {
            try (var runtime = MockRuntime.start(READY)) {
                // An ended plan offers chat only; a pause is not among its acts.
                var absent = post(runtime, "/api/v1/plans/docs-typo/actions/pause", "{}");
                assertActNotAvailable(absent);
                assertEquals("ended", actions(runtime, "docs-typo").state());

                // A paused plan lists chat but disables it, with the reason it names.
                var disabled = post(runtime, "/api/v1/plans/relay-metrics/actions/chat", "{}");
                assertActNotAvailable(disabled);
                assertEquals("no configuration of replan qualifies yet",
                        JsonTree.string(JsonTree.asObject(JsonTree.parse(disabled.body())), "reason"));
                assertEquals("paused", actions(runtime, "relay-metrics").state());
            }
        }

        @Test
        @DisplayName("is refused act_not_available for an ended epic, after its automatic was switched by flag")
        void epicActs() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.epic")) {
                var autoOff = post(runtime, "/api/v1/epics/relay-hardening/actions/auto",
                        JsonTree.write(Map.of("enabled", false)));
                assertEquals(200, autoOff.status());
                assertEquals(Boolean.FALSE, JsonTree.asObject(JsonTree.parse(autoOff.body())).get("auto_enabled"));

                var cancelled = post(runtime, "/api/v1/epics/relay-hardening/actions/cancel", "{}");
                assertEquals(200, cancelled.status());
                assertEquals("ended", WorkActions.fromJson(get(runtime,
                        "/api/v1/epics/relay-hardening/actions").bodyText()).state());

                assertActNotAvailable(post(runtime, "/api/v1/epics/relay-hardening/actions/auto",
                        JsonTree.write(Map.of("enabled", true))));
            }
        }

        @Test
        @DisplayName("is refused act_not_available for a hold, and the hold's own end act ends the plan")
        void holdActs() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.holds")) {
                // The overlap hold offers retry and cancel, never accept-edit.
                var refused = post(runtime, "/api/v1/plans/relay-docs/holds/H-0002/resolve",
                        JsonTree.write(Map.of("act", "accept-edit")));
                assertActNotAvailable(refused);
                assertEquals(1, holds(runtime, "relay-docs").size(), "a refused act leaves the hold");

                var ended = resolve(runtime, "relay-docs", "H-0002", "cancel");
                assertEquals(Boolean.TRUE, ended.get("released"));
                assertEquals("ended", actions(runtime, "relay-docs").state());
                assertTrue(holds(runtime, "relay-docs").isEmpty(), "ending the plan ends its holds");
            }
        }

        private static void assertActNotAvailable(HttpResponse response) throws Exception {
            assertEquals(409, response.status());
            var code = JsonTree.string(JsonTree.asObject(JsonTree.parse(response.body())), "error");
            assertEquals(ApiErrorCode.ACT_NOT_AVAILABLE, ApiErrorCode.fromWireOrNull(code),
                    "the refusal is a member of the closed catalogue: " + code);
        }
    }

    @Test
    @DisplayName("answers the catalogue's scope or target code for an unknown subject")
    void unknownSubject() throws Exception {
        var unknownEpic = Generators.letterStrings(4, 10).next().toLowerCase();
        var unknownPlan = Generators.letterStrings(4, 10).next().toLowerCase();
        try (var runtime = MockRuntime.start(READY)) {
            var codes = Map.of(
                    "/api/v1/epics/" + unknownEpic, "scope_not_found",
                    "/api/v1/epics/" + unknownEpic + "/tokens", "scope_not_found",
                    "/api/v1/epics/" + unknownEpic + "/archive-check", "scope_not_found",
                    "/api/v1/epics/" + unknownEpic + "/decomposition", "scope_not_found",
                    "/api/v1/epics/" + unknownEpic + "/registers/findings", "scope_not_found",
                    "/api/v1/plans/" + unknownPlan + "/tokens", "scope_not_found",
                    "/api/v1/plans/" + unknownPlan + "/chat", "target_not_found");
            for (var entry : codes.entrySet()) {
                var response = get(runtime, entry.getKey());
                assertEquals(404, response.status(), entry.getKey());
                assertEquals(entry.getValue(), JsonTree.string(JsonTree.asObject(JsonTree.parse(response.body())),
                        "error"), entry.getKey());
            }
            var planAction = post(runtime, "/api/v1/plans/" + unknownPlan + "/actions/pause", "{}");
            assertEquals(404, planAction.status());
            assertEquals("scope_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(planAction.body())), "error"));
            var message = new ChatTurnRequest(Generators.letterStrings(4, 12).next(),
                    Generators.letterStrings(8, 12).next());
            var turn = post(runtime, "/api/v1/plans/" + unknownPlan + "/chat/turns", message.toJson());
            assertEquals(404, turn.status());
            assertEquals("target_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(turn.body())), "error"));
            var proposal = post(runtime, "/api/v1/plans/" + unknownPlan + "/chat/proposal/accept",
                    PROPOSAL_ANSWER);
            assertEquals(404, proposal.status());
            assertEquals("target_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(proposal.body())), "error"));
            var epicAction = post(runtime, "/api/v1/epics/" + unknownEpic + "/actions/cancel", "{}");
            assertEquals(404, epicAction.status());
            assertEquals("scope_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(epicAction.body())), "error"));
        }
    }

    @Test
    @DisplayName("answers target_not_found for a sub-resource a known epic does not carry")
    void knownEpicWithoutSubResource() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
            var review = get(runtime, "/api/v1/epics/relay-hardening/registers/nothing-of-that-kind");
            assertEquals(404, review.status());
            assertEquals("target_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(review.body())), "error"));

            var archiveCheck = get(runtime, "/api/v1/epics/platform-setup/archive-check");
            assertEquals(404, archiveCheck.status());
            assertEquals("target_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(archiveCheck.body())), "error"));
        }
    }

    @Test
    @DisplayName("answers target_not_found for an unknown hold of a known plan")
    void unknownHold() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#control.holds")) {
            var unknownHold = "hold-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var response = post(runtime, "/api/v1/plans/relay-cursor-order/holds/" + unknownHold + "/resolve",
                    JsonTree.write(Map.of("act", "accept-edit")));

            assertEquals(404, response.status());
            assertEquals("target_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(response.body())), "error"));
        }
    }

    private static WorkActions actions(MockRuntime runtime, String planId) throws Exception {
        return WorkActions.fromJson(get(runtime, "/api/v1/plans/" + planId + "/actions").bodyText());
    }

    private static EpicResource epic(MockRuntime runtime, String epicId) throws Exception {
        return EpicResource.fromJson(get(runtime, "/api/v1/epics/" + epicId).bodyText());
    }

    private static List<String> rowStatuses(EpicResource epic) {
        return epic.workstreams().stream()
                .flatMap(workstream -> workstream.rows().stream())
                .map(WorkRow::status)
                .toList();
    }

    private static List<Object> holds(MockRuntime runtime, String planId) throws Exception {
        var holds = JsonTree.asArray(JsonTree.parse(
                get(runtime, "/api/v1/plans/" + planId + "/holds").body()));
        assertNotNull(holds);
        return List.copyOf(holds);
    }

    private static Map<String, Object> resolve(MockRuntime runtime, String planId, String holdId,
            String act) throws Exception {
        var response = post(runtime, "/api/v1/plans/" + planId + "/holds/" + holdId + "/resolve",
                JsonTree.write(Map.of("act", act)));
        assertEquals(200, response.status(), act);
        return JsonTree.asObject(JsonTree.parse(response.body()));
    }

    private static HttpResponse get(MockRuntime runtime, String path) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.get(path).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }

    private static HttpResponse post(MockRuntime runtime, String path, String body) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.json("POST", path, body).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }

    private static HttpResponse put(MockRuntime runtime, String path, String body) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.json("PUT", path, body).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }

    private static List<SseEvent> drainPlanEvents(MockRuntime runtime,
            HttpExchange stream, String planId) throws Exception {
        // The mock sends only what the catalogue has, so the end of the drain is a check result of a random id.
        var sentinel = "sentinel-" + Generators.letterStrings(4, 8).next().toLowerCase();
        runtime.engine().broadcast("check.result", Map.of("check_id", sentinel, "result", "pass"),
                Map.of("plan_id", planId));
        var collected = new ArrayList<SseEvent>();
        SseEvent event;
        while ((event = stream.events().next()) != null && !sentinel.equals(member(event, "check_id"))) {
            collected.add(event);
        }
        return collected;
    }

    private static @Nullable String member(SseEvent event, String name) throws IOException {
        return JsonTree.string(JsonTree.asObject(JsonTree.parse(event.data())), name);
    }
}
