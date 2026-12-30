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
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;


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
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.ActivityEntryKind;
import de.planmarshall.api.process.ActivityEvent;
import de.planmarshall.api.process.EpicProcess;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.OffTrackSignal;
import de.planmarshall.api.process.ProcessNode;
import de.planmarshall.api.process.ProcessTokens;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.process.PruneReason;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.mock.scenario.ScenarioLoader;

@DisplayName("PlanViewScenarioTest")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class PlanViewScenarioTest {

    private static final String AUTH_HEADER = "Authorization";

    @Nested
    @DisplayName("The running plan")
    class RunningPlan {

        @Test
        @DisplayName("serves the full process tree with its path, project, epic, and tokens")
        void processTree() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var tree = ProcessTree.fromJson(get(runtime, "/api/v1/plans/fix-relay/process").bodyText());

                assertEquals("fix-relay", tree.planId());
                assertEquals("Fix Relay Transport", tree.title());
                assertNotNull(tree.project());
                assertEquals("pm-mcp-clients", tree.project().projectId());
                assertNotNull(tree.epic());
                assertEquals("relay-hardening", tree.epic().epicId());
                assertEquals("execute", tree.currentPhase());
                assertEquals("running", tree.phaseState());
                assertEquals(1, tree.instanceVersion());
                assertEquals(List.of("execute", "execute.envelope", "TASK-003"),
                        tree.currentPositionPath());
                assertFalse(tree.nodes().isEmpty());

                var execNode = tree.nodes().stream()
                        .filter(node -> "execute".equals(node.nodeId()))
                        .findFirst().orElseThrow();
                assertEquals(NodeState.RUNNING, NodeState.fromValue(execNode.state()));
                assertFalse(execNode.subNodes().isEmpty());

                var task003 = execNode.subNodes().getFirst().leafTasks().stream()
                        .filter(task -> "TASK-003".equals(task.taskId()))
                        .findFirst().orElseThrow();
                assertNotNull(task003.offTrack());
                assertEquals(OffTrackSignal.REPEATING, OffTrackSignal.fromValue(task003.offTrack().signal()));
                assertNotNull(task003.activityLink());
            }
        }

        @Test
        @DisplayName("serves the land-lane plan with its pruned lane")
        void prunedLane() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.pruned-lane")) {
                var tree = ProcessTree.fromJson(get(runtime, "/api/v1/plans/docs-typo/process").bodyText());
                assertEquals("docs-typo", tree.planId());

                var pruned = tree.nodes().stream()
                        .filter(node -> node.pruneReason() != null)
                        .findFirst().orElseThrow();
                assertEquals(PruneReason.OTHER_LANE, PruneReason.fromValue(pruned.pruneReason()));
                assertEquals(NodeState.NOT_IN_PLAN, NodeState.fromValue(pruned.state()));
            }
        }

        @Test
        @DisplayName("serves a plan in each phase")
        void eachPhase() throws Exception {
            // Read from the scenario, so that a phase added there is tested here.
            var prefix = "process.phase.";
            var phases = ScenarioLoader.load(StandardScenarios.RUNNING_WORK).states().keySet().stream()
                    .filter(state -> state.startsWith(prefix)).map(state -> state.substring(prefix.length())).toList();
            var named = MessageCatalogue.getMessages("en", "common").keySet().stream()
                    .filter(key -> key.startsWith("phase.name.")).map(key -> key.substring("phase.name.".length()));
            assertEquals(named.collect(Collectors.toSet()), Set.copyOf(phases), "a state for each phase the clients name");
            for (var phase : phases) {
                try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.phase." + phase)) {
                    var tree = ProcessTree.fromJson(
                            get(runtime, "/api/v1/plans/fix-relay/process").bodyText());
                    assertEquals(phase, tree.currentPhase(), phase);
                    var current = tree.nodes().stream()
                            .filter(node -> phase.equals(node.nodeId()))
                            .findFirst().orElseThrow();
                    assertEquals(NodeState.RUNNING, NodeState.fromValue(current.state()), phase);
                }
            }
        }

        @Test
        @DisplayName("names the sanity check in the list of the plans too, and leaves the other plans as they are")
        void sanityCheckInTheListOfPlans() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.phase.sanity-check");
                 var start = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var expected = plans(start);
                // The whole entries, so that the list of the state cannot drift from the one it stands for.
                for (var plan : expected) {
                    if ("fix-relay".equals(plan.get("id"))) {
                        plan.put("phase", "sanity-check");
                    }
                }

                assertEquals(expected, plans(runtime));
            }
        }

        @Test
        @DisplayName("names the sanity check in the process of the epic too, and leaves the rest of the epic as it is")
        void sanityCheckInTheEpic() throws Exception {
            var route = "/api/v1/epics/relay-hardening/process";
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.phase.sanity-check");
                 var start = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var epic = new LinkedHashMap<>(JsonTree.asObject(JsonTree.parse(get(start, route).bodyText())));
                var plan = new LinkedHashMap<>(JsonTree.asObject(JsonTree.asArray(epic.get("running_plans")).getFirst()));
                plan.put("current_phase", "sanity-check");
                plan.put("tasks_done", plan.get("tasks_total"));
                epic.put("running_plans", List.of(plan));

                assertEquals(epic, JsonTree.parse(get(runtime, route).bodyText()));
            }
        }

        private static List<Map<String, @Nullable Object>> plans(MockRuntime runtime) throws Exception {
            var answer = JsonTree.asObject(JsonTree.parse(get(runtime, "/api/v1/plans").bodyText()));
            var plans = new ArrayList<Map<String, @Nullable Object>>();
            for (var plan : JsonTree.asArray(answer.get("plans"))) {
                plans.add(new LinkedHashMap<>(JsonTree.asObject(plan)));
            }
            return plans;
        }

        @Test
        @DisplayName("keeps the envelope first among the sub-nodes of execute in a plan in execute")
        void executeEnvelopeStaysFirst() throws Exception {
            var execute = executeOfPhaseExecute();

            var first = execute.subNodes().getFirst();
            assertEquals("execute.envelope", first.nodeId());
            assertEquals(NodeState.RUNNING, NodeState.fromValue(first.state()));
            assertEquals(List.of("TASK-001"),
                    first.leafTasks().stream().map(LeafTask::taskId).toList());
        }

        @Test
        @DisplayName("serves a step of execute the process did not take")
        void executeNotTakenStep() throws Exception {
            var execute = executeOfPhaseExecute();

            var notTaken = execute.subNodes().stream()
                    .filter(node -> NodeState.NOT_TAKEN == NodeState.fromValue(node.state()))
                    .toList();
            assertEquals(List.of("execute.remediation"),
                    notTaken.stream().map(ProcessNode::nodeId).toList());
        }

        @Test
        @DisplayName("serves a sub-step the process did not take below a sub-workflow it takes")
        void executeNotTakenSubStep() throws Exception {
            var execute = executeOfPhaseExecute();

            var verify = execute.subNodes().stream()
                    .filter(node -> "execute.verify".equals(node.nodeId()))
                    .findFirst().orElseThrow();
            assertNotEquals(NodeState.NOT_TAKEN, NodeState.fromValue(verify.state()));
            var notTaken = verify.subNodes().stream()
                    .filter(node -> NodeState.NOT_TAKEN == NodeState.fromValue(node.state()))
                    .map(ProcessNode::nodeId)
                    .toList();
            assertEquals(List.of("execute.verify.integration-tests"), notTaken);
        }

        @Test
        @DisplayName("shows a phase that runs a second time")
        void loopback() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.loopback")) {
                var tree = ProcessTree.fromJson(get(runtime, "/api/v1/plans/fix-relay/process").bodyText());
                var refine = tree.nodes().stream()
                        .filter(node -> "refine".equals(node.nodeId()))
                        .findFirst().orElseThrow();
                assertEquals(2, refine.runCount());
                assertEquals(2, refine.currentRun());
            }
        }

        @Test
        @DisplayName("shows a sub-workflow nested three levels deep")
        void nestedThreeDeep() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.nested-3-deep")) {
                var tree = ProcessTree.fromJson(get(runtime, "/api/v1/plans/fix-relay/process").bodyText());
                assertEquals(List.of("execute", "execute.envelope",
                        "execute.envelope.remediation", "execute.envelope.remediation.fix",
                        "fix.apply"), tree.currentPositionPath());

                var execute = tree.nodes().stream()
                        .filter(node -> "execute".equals(node.nodeId()))
                        .findFirst().orElseThrow();
                var level1 = execute.subNodes().getFirst();
                var level2 = level1.subNodes().getFirst();
                var level3 = level2.subNodes().getFirst();
                assertEquals("execute.envelope", level1.nodeId());
                assertEquals("execute.envelope.remediation", level2.nodeId());
                assertEquals("execute.envelope.remediation.fix", level3.nodeId());
            }
        }

        @Test
        @DisplayName("shows the new instance version on the plan")
        void newVersion() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.new-version")) {
                var tree = ProcessTree.fromJson(get(runtime, "/api/v1/plans/fix-relay/process").bodyText());
                assertEquals(2, tree.instanceVersion());
            }
        }
    }

    @Nested
    @DisplayName("The worker's activity")
    class Activity {

        @Test
        @DisplayName("serves the live activity with every entry kind and the off-track signal")
        void liveActivity() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.failed-tool")) {
                var activity = TaskActivity.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/tasks/TASK-003/activity").bodyText());
                assertEquals("TASK-003", activity.taskId());
                assertNotNull(activity.offTrack());
                assertEquals(OffTrackSignal.REPEATING, OffTrackSignal.fromValue(activity.offTrack().signal()));
                assertFalse(activity.entries().isEmpty());

                var kinds = activity.entries().stream().map(ActivityEntry::knownKind).toList();
                assertTrue(kinds.contains(ActivityEntryKind.TEXT));
                assertTrue(kinds.contains(ActivityEntryKind.TOOL_CALL));
                assertTrue(kinds.contains(ActivityEntryKind.FILE_CHANGED));
                assertTrue(kinds.contains(ActivityEntryKind.QUESTION));
            }
        }

        @Test
        @DisplayName("serves a failed tool call as two entries, the call and its result")
        void failedToolCallIsTwoEntries() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.failed-tool")) {
                var entries = TaskActivity.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/tasks/TASK-003/activity").bodyText()).entries();

                var call = entries.stream()
                        .filter(entry -> entry.tool() != null && "bash".equals(entry.tool().name()))
                        .findFirst().orElseThrow();
                var result = entries.stream()
                        .filter(entry -> entry.seq() > call.seq() && entry.result() != null)
                        .findFirst().orElseThrow();

                assertAll(
                        () -> assertEquals(ActivityEntryKind.TOOL_CALL, call.knownKind()),
                        () -> assertEquals(new ActivityEntry.Tool("bash", "./mvnw -pl pm-relay test"), call.tool()),
                        () -> assertNull(call.result(), "the call carries no result of its own"),
                        () -> assertEquals(ActivityEntryKind.TOOL_RESULT, result.knownKind()),
                        () -> assertEquals(call.attempt(), result.attempt()),
                        () -> assertEquals(new ActivityEntry.Result(4096L, true), result.result()));
            }
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {StandardScenarios.RUNNING_WORK, StandardScenarios.FULLY_ONBOARDED})
        @DisplayName("serves two overlapping calls whose results arrive in the other order, and a pair without an id")
        void overlappingCallsCarryTheirIds(String scenario) throws Exception {
            try (var runtime = MockRuntime.start(scenario)) {
                var entries = TaskActivity.fromJson(
                        get(runtime, "/api/v1/plans/session-log/tasks/TASK-003/activity").bodyText()).entries();

                var tools = entries.stream().filter(entry -> entry.tool() != null || entry.result() != null)
                        .map(ActivityEntry::toMap).map(entry -> entry.get("kind") + " " + entry.get("call_id")).toList();

                assertEquals(List.of("tool_call null", "tool_result null",
                        "tool_call toolu_mock_test", "tool_call toolu_mock_read",
                        "tool_result toolu_mock_read", "tool_result toolu_mock_test"), tools);
            }
        }

        @Test
        @DisplayName("serves an ended task's activity as it was")
        void endedActivity() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.ended-task")) {
                var activity = TaskActivity.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/tasks/TASK-001/activity").bodyText());
                assertEquals("TASK-001", activity.taskId());
                assertEquals(25_000, activity.tokensSoFar());
                assertEquals(ActivityEntryKind.ATTEMPT_END, activity.entries().getLast().knownKind());
                assertEquals("closed", activity.entries().getLast().end());
            }
        }

        @Test
        @DisplayName("streams the event activity with an entry of the journal on the task's own stream")
        void activityStream() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                var served = TaskActivity.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/tasks/TASK-003/activity").bodyText()).entries();

                try (var exchange = client.open(HttpRequest
                             .get("/api/v1/plans/fix-relay/tasks/TASK-003/activity/events")
                             .withHeader(AUTH_HEADER, auth))) {
                    assertTrue(exchange.isEventStream());
                    var event = exchange.events().next();
                    assertNotNull(event);
                    assertEquals("activity", event.event());
                    assertEquals(ActivityEvent.EVENT_NAME, event.event());
                    var entry = ActivityEvent.fromJson(event.data()).entry();
                    assertAll(
                            () -> assertEquals(ActivityEntryKind.TEXT, entry.knownKind()),
                            () -> assertEquals("harness", entry.source()),
                            () -> assertEquals(served.getLast().seq() + 1, entry.seq()),
                            () -> assertEquals(1, entry.attempt()),
                            () -> assertDoesNotThrow(() -> Instant.parse(entry.at())),
                            () -> assertEquals("Analyzing module dependencies...", entry.text()));
                    assertEquals(List.of(), violations("stream", List.of(
                            withoutEnvelope(JsonTree.asObject(JsonTree.parse(event.data()))))));
                }
            }
        }

        @Test
        @DisplayName("serves the journal a page at a time: the first page, a further one at its cursor, and the last without more")
        void pagesTheJournal() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var path = "/api/v1/plans/fix-relay/tasks/TASK-003/activity";
                var whole = TaskActivity.fromJson(get(runtime, path).bodyText());
                var all = whole.entries();
                var size = Generators.integers(1, all.size() / 2 - 1).next();

                var first = TaskActivity.fromJson(get(runtime, path + "?limit=" + size).bodyText());
                var second = TaskActivity.fromJson(
                        get(runtime, path + "?cursor=" + first.nextCursor() + "&limit=" + size).bodyText());
                var rest = TaskActivity.fromJson(get(runtime, path + "?cursor=" + second.nextCursor()).bodyText());
                var beyond = TaskActivity.fromJson(get(runtime, path + "?cursor=" + rest.nextCursor()).bodyText());

                assertAll(
                        () -> assertFalse(whole.hasMore(), "the journal fits the page of 200"),
                        () -> assertEquals(Long.valueOf(all.getLast().seq()), whole.nextCursor()),
                        () -> assertEquals(all.subList(0, size), first.entries()),
                        () -> assertTrue(first.hasMore()),
                        () -> assertEquals(Long.valueOf(first.entries().getLast().seq()), first.nextCursor()),
                        () -> assertEquals(all.subList(size, 2 * size), second.entries()),
                        () -> assertTrue(second.hasMore()),
                        () -> assertEquals(all.subList(2 * size, all.size()), rest.entries()),
                        () -> assertFalse(rest.hasMore()),
                        () -> assertEquals(Long.valueOf(all.getLast().seq()), rest.nextCursor()),
                        () -> assertEquals(whole.offTrack(), first.offTrack(), "every page carries the head of the task"),
                        () -> assertEquals(List.of(), beyond.entries()),
                        () -> assertFalse(beyond.hasMore()),
                        () -> assertEquals(rest.nextCursor(), beyond.nextCursor(),
                                "a page without an entry leaves the client where it was"));
            }
        }

        @Test
        @DisplayName("pages the journal of a task without a route of its own too")
        void pagesATemplateTask() throws Exception {
            var taskId = "TASK-" + Generators.integers(900, 999).next();
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var page = TaskActivity.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/tasks/" + taskId + "/activity?limit=1").bodyText());

                assertAll(
                        () -> assertEquals(taskId, page.taskId()),
                        () -> assertEquals(1, page.entries().size()),
                        () -> assertTrue(page.hasMore()),
                        () -> assertEquals(Long.valueOf(page.entries().getFirst().seq()), page.nextCursor()));
            }
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"limit=0", "limit=201", "limit=many", "cursor=-1", "cursor=last"})
        @DisplayName("refuses a limit outside 1 to 200 and a cursor that is no position, and clamps neither")
        void refusesAPageOutsideTheContract(String query) throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var path = "/api/v1/plans/fix-relay/tasks/TASK-003/activity";
                var refused = get(runtime, path + "?" + query);

                assertAll(
                        () -> assertEquals(400, refused.status(), refused.bodyText()),
                        () -> assertTrue(refused.bodyText().contains("invalid_arguments"), refused.bodyText()),
                        () -> assertEquals(200, get(runtime, path + "?limit=200").status()),
                        () -> assertEquals(200, get(runtime, path + "?limit=1&cursor=0").status()));
            }
        }

        @Test
        @DisplayName("opens the stream at the cursor of the read: every later entry of the journal under its position, then the live entry")
        @Timeout(30)
        void streamAtTheCursor() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var path = "/api/v1/plans/fix-relay/tasks/TASK-003/activity";
                var all = TaskActivity.fromJson(get(runtime, path).bodyText()).entries();
                var held = Generators.integers(1, all.size() - 2).next();
                var page = TaskActivity.fromJson(get(runtime, path + "?limit=" + held).bodyText());
                var later = all.subList(held, all.size()).stream().map(ActivityEntry::seq).toList();

                try (var exchange = client.open(HttpRequest.get(path + "/events?cursor=" + page.nextCursor())
                             .withHeader(AUTH_HEADER, "Bearer " + runtime.token()))) {
                    var positions = new ArrayList<Long>();
                    var ids = new ArrayList<String>();
                    var sent = new ArrayList<ActivityEntry>();
                    for (int index = 0; index <= later.size(); index++) {
                        var event = exchange.events().next();
                        assertNotNull(event);
                        assertEquals(ActivityEvent.EVENT_NAME, event.event());
                        var entry = ActivityEvent.fromJson(event.data()).entry();
                        sent.add(entry);
                        positions.add(entry.seq());
                        ids.add(event.id());
                    }
                    var expected = new ArrayList<>(later);
                    expected.add(all.getLast().seq() + 1);

                    assertAll(
                            () -> assertEquals(expected, positions,
                                    "nothing of the journal is lost between the read and the connect"),
                            () -> assertEquals(expected.stream().map(String::valueOf).toList(), ids,
                                    "the SSE id of an event is the entry's position"),
                            () -> assertEquals(all.subList(held, all.size()), sent.subList(0, later.size()),
                                    "the stream sends the entries the read would answer"));
                }
            }
        }

        @Test
        @DisplayName("sends a client that holds the whole journal the live entry alone, and refuses a cursor that is no position")
        @Timeout(30)
        void streamAtTheEndOfTheJournal() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var path = "/api/v1/plans/fix-relay/tasks/TASK-003/activity";
                var last = TaskActivity.fromJson(get(runtime, path).bodyText()).nextCursor();

                try (var exchange = client.open(HttpRequest.get(path + "/events?cursor=" + last)
                             .withHeader(AUTH_HEADER, "Bearer " + runtime.token()))) {
                    var event = exchange.events().next();
                    assertNotNull(event);
                    assertEquals(last + 1, ActivityEvent.fromJson(event.data()).entry().seq(),
                            "no entry of the journal is sent again");
                    assertEquals(String.valueOf(last + 1), event.id());
                }
                var refused = get(runtime, path + "/events?cursor=last");
                assertEquals(400, refused.status(), refused.bodyText());
                assertTrue(refused.bodyText().contains("invalid_arguments"), refused.bodyText());
            }
        }

        @Test
        @DisplayName("seeds a task without a route of its own one position above the entries its read answers")
        void activityStreamOfATemplateTask() throws Exception {
            var taskId = "TASK-" + Generators.integers(900, 999).next();
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var path = "/api/v1/plans/fix-relay/tasks/" + taskId + "/activity";
                var served = TaskActivity.fromJson(get(runtime, path).bodyText()).entries();

                try (var exchange = client.open(HttpRequest.get(path + "/events")
                             .withHeader(AUTH_HEADER, "Bearer " + runtime.token()))) {
                    var event = exchange.events().next();
                    assertNotNull(event);
                    var entry = ActivityEvent.fromJson(event.data()).entry();

                    assertAll(
                            () -> assertFalse(served.isEmpty(), "the template answers the task's read"),
                            () -> assertEquals(served.getLast().seq() + 1, entry.seq()),
                            () -> assertTrue(served.stream().noneMatch(held -> held.seq() == entry.seq()),
                                    "the live entry takes no position the read already answered"));
                }
            }
        }

        @Test
        @DisplayName("does not seed an explicitly empty task activity route")
        void emptyActivityDoesNotSeed() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                try (var exchange = client.open(HttpRequest
                             .get("/api/v1/plans/session-log/tasks/TASK-002/activity/events")
                             .withHeader(AUTH_HEADER, auth))) {
                    assertTrue(exchange.isEventStream());
                    // The read blocks until the exchange closes, so it gets a thread of its own: JUnit runs
                    // this test on a ForkJoinPool worker, which get() may otherwise use to run the read.
                    var future = CompletableFuture.supplyAsync(() -> {
                        try {
                            return exchange.events().next();
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    }, Thread.ofVirtual()::start);
                    assertThrows(TimeoutException.class,
                            () -> future.get(400, TimeUnit.MILLISECONDS));
                }
            }
        }
    }

    @Nested
    @DisplayName("The tokens so far")
    class Tokens {

        @Test
        @DisplayName("is fully measured")
        void complete() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.tokens-complete")) {
                var tokens = tokens(runtime);
                assertEquals(17, tokens.tasksMeasured());
                assertEquals(17, tokens.tasksTotal());
                assertFalse(tokens.floor());
                assertFalse(tokens.noneYet());
                assertFalse(tokens.notMeasured());
                assertEquals(512_000, tokens.total());
            }
        }

        @Test
        @DisplayName("is partly measured: the total is a floor with its coverage")
        void partial() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.tokens-partial")) {
                var tokens = tokens(runtime);
                assertEquals(15, tokens.tasksMeasured());
                assertEquals(17, tokens.tasksTotal());
                assertTrue(tokens.floor());
                assertFalse(tokens.notMeasured());
            }
        }

        @Test
        @DisplayName("has none before the first model call")
        void noneYet() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.tokens-none")) {
                var tokens = tokens(runtime);
                assertTrue(tokens.noneYet());
                assertEquals(0, tokens.tasksMeasured());
                assertFalse(tokens.floor());
            }
        }

        @Test
        @DisplayName("is not measured at all after model calls: no total and no floor")
        void notMeasured() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.tokens-not-measured")) {
                var tokens = tokens(runtime);
                assertTrue(tokens.notMeasured());
                assertEquals(0, tokens.tasksMeasured());
                assertEquals(17, tokens.tasksTotal());
                assertFalse(tokens.floor());
            }
        }
    }

    @Test
    @DisplayName("serves the epic process with the running and staged plans")
    void epicProcess() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
            var epic = EpicProcess.fromJson(get(runtime, "/api/v1/epics/relay-hardening/process").bodyText());
            assertEquals("relay-hardening", epic.epicId());
            assertEquals("pm-mcp-clients", epic.project());
            assertEquals("fix-relay", epic.runningPlans().getFirst().planId());
            assertEquals("relay-auth-v2", epic.stagedPlans().getFirst().planId());
        }
    }

    @Test
    @DisplayName("synthesizes the dynamic routes and refuses an unknown plan id")
    void dynamicRoutes() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
            var tree = ProcessTree.fromJson(
                    get(runtime, "/api/v1/plans/drop-legacy-api/process").bodyText());
            assertEquals("drop-legacy-api", tree.planId());
            assertEquals("Drop the legacy endpoints", tree.title());
            assertEquals("finalize", tree.currentPhase());
            assertEquals("waiting_for_you", tree.phaseState());

            var unknownPlan = Generators.letterStrings(4, 10).next().toLowerCase();
            var unknown = get(runtime, "/api/v1/plans/" + unknownPlan + "/process");
            assertEquals(404, unknown.status());
            assertTrue(unknown.bodyText().contains("scope_not_found"),
                    "an unknown plan id answers scope_not_found");

            var activity = TaskActivity.fromJson(
                    get(runtime, "/api/v1/plans/drop-legacy-api/tasks/TASK-042/activity").bodyText());
            assertEquals("TASK-042", activity.taskId());

            var servedActivity = TaskActivity.fromJson(
                    get(runtime, "/api/v1/plans/docs-typo/tasks/TASK-001/activity").bodyText());
            assertEquals("TASK-001", servedActivity.taskId());

            // The held plan the control walk opens is listed, so its process answers.
            var held = ProcessTree.fromJson(
                    get(runtime, "/api/v1/plans/relay-cursor-order/process").bodyText());
            assertEquals("relay-cursor-order", held.planId());
            assertEquals("waiting_for_you", held.phaseState());

            var unknownActivity = get(runtime,
                    "/api/v1/plans/" + unknownPlan + "/tasks/TASK-042/activity");
            assertEquals(404, unknownActivity.status());
            assertTrue(unknownActivity.bodyText().contains("scope_not_found"),
                    "an unknown plan id has no task activity");

            var unknownEpic = Generators.letterStrings(4, 10).next().toLowerCase();
            var unknownEpicProcess = get(runtime, "/api/v1/epics/" + unknownEpic + "/process");
            assertEquals(404, unknownEpicProcess.status());
            assertTrue(unknownEpicProcess.bodyText().contains("scope_not_found"),
                    "an unknown epic id answers scope_not_found");
        }
    }

    /**
     * @return the execute node of the plan the {@code process.phase.execute} state serves
     * @throws Exception when the mock runtime cannot serve the process
     */
    private static ProcessNode executeOfPhaseExecute() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#process.phase.execute")) {
            var tree = ProcessTree.fromJson(get(runtime, "/api/v1/plans/fix-relay/process").bodyText());
            assertEquals(List.of("execute", "execute.envelope", "TASK-001"), tree.currentPositionPath());
            return tree.nodes().stream()
                    .filter(node -> "execute".equals(node.nodeId()))
                    .findFirst().orElseThrow();
        }
    }

    private static ProcessTokens tokens(MockRuntime runtime) throws Exception {
        var tree = ProcessTree.fromJson(get(runtime, "/api/v1/plans/fix-relay/process").bodyText());
        return tree.tokensSoFar();
    }

    private static HttpResponse get(MockRuntime runtime, String path) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.get(path).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }

    @Nested
    @DisplayName("The activity entries the scenarios serve")
    class ServedEntries {

        @Test
        @DisplayName("are entries of the journal: its required members, its closed kinds, and no other member, nested ones included")
        void areJournalEntries() throws Exception {
            var journals = new ArrayList<List<Map<String, Object>>>();
            var found = new ArrayList<String>();
            for (var resource : SCENARIO_RESOURCES) {
                var before = journals.size();
                collectJournals(JsonTree.parse(scenario(resource)), journals);
                for (int index = before; index < journals.size(); index++) {
                    found.addAll(violations(resource + " journal " + (index - before), journals.get(index)));
                }
            }
            var kinds = journals.stream().flatMap(List::stream)
                    .map(entry -> JsonTree.string(entry, "kind")).collect(Collectors.toCollection(TreeSet::new));

            assertAll(
                    () -> assertEquals(List.of(), found),
                    () -> assertEquals(17, journals.size(), "the journals of both scenarios"),
                    () -> assertEquals(new TreeSet<>(KINDS), kinds, "every kind is served at least once"));
        }

        @Test
        @DisplayName("refuse a nested member that lacks what its schema requires or carries another member")
        void refuseAMalformedNestedMember() {
            var name = Generators.letterStrings(3, 8).next();
            var bytes = Generators.integers(0, 1_000_000).next();
            var call = head(1, "tool_call");
            call.put("tool", Map.of("name", name));
            var result = head(2, "tool_result");
            result.put("result", Map.of("bytes", bytes, "failed", false, "content", name));

            var found = violations("nested", List.of(call, result));

            assertEquals(List.of(
                    "nested[0]: member tool lacks target",
                    "nested[1]: member result carries content, which is not in the schema"), found);
        }

        @Test
        @DisplayName("refuse a value of the wrong type before the lenient reader drops or rounds it")
        void refuseAValueOfTheWrongType() {
            var name = Generators.letterStrings(3, 8).next();
            var fraction = Generators.integers(1, 1_000).next() + 0.5;
            var text = head(1, "text");
            text.put("format_version", 1.5);
            text.put("seq", fraction);
            text.put("attempt", 1.5);
            text.put("text", name);
            var call = head(1_001, "tool_call");
            var tool = new LinkedHashMap<String, Object>();
            tool.put("name", name);
            tool.put("target", 7);
            call.put("tool", tool);
            var result = head(1_002, "tool_result");
            result.put("result", Map.of("bytes", String.valueOf(fraction), "failed", "true"));

            var found = violations("typed", List.of(text, call, result));

            assertAll(
                    () -> assertTrue(found.contains("typed[0]: member format_version is no integer"), found::toString),
                    () -> assertTrue(found.contains("typed[0]: member seq is no integer"), found::toString),
                    () -> assertTrue(found.contains("typed[0]: member attempt is no integer"), found::toString),
                    () -> assertTrue(found.contains("typed[1]: member tool carries target of the wrong type"),
                            found::toString),
                    () -> assertTrue(found.contains("typed[2]: member result carries bytes of the wrong type"),
                            found::toString),
                    () -> assertTrue(found.contains("typed[2]: member result carries failed of the wrong type"),
                            found::toString));
        }

        @Test
        @DisplayName("refuse a call id on another kind and one that is no text of 1 to 128 characters")
        void refuseAnUnusableCallId() {
            var callId = Generators.letterStrings(3, 8).next();
            var text = head(1, "text");
            text.put("text", callId);
            text.put("call_id", callId);
            var call = head(2, "tool_call");
            call.put("tool", Map.of("name", callId, "target", callId));
            call.put("call_id", callId.repeat(50));
            var valid = head(3, "tool_call");
            valid.put("tool", Map.of("name", callId, "target", callId));
            valid.put("call_id", callId);

            var found = violations("ids", List.of(text, call, valid));

            assertEquals(List.of(
                    "ids[0]: member call_id is no text of 1 to 128 characters on a tool call or a tool result",
                    "ids[1]: member call_id is no text of 1 to 128 characters on a tool call or a tool result"), found);
        }

        @Test
        @DisplayName("accept an integer head and a target that is null")
        void acceptAnIntegerHeadAndANullTarget() {
            var call = head(Generators.integers(1, 1_000).next(), "tool_call");
            var tool = new LinkedHashMap<String, @Nullable Object>();
            tool.put("name", Generators.letterStrings(3, 8).next());
            tool.put("target", null);
            call.put("tool", tool);

            assertEquals(List.of(), violations("valid", List.of(call)));
        }

        @Test
        @DisplayName("refuse the flat form the clients read before")
        void refuseTheFlatForm() {
            var flat = Map.<String, Object>of("timestamp", Generators.letterStrings(3, 8).next(), "kind", "tool",
                    "tool_name", Generators.letterStrings(3, 8).next(),
                    "tool_target", Generators.letterStrings(3, 8).next(), "tool_failed", true,
                    "size", Generators.letterStrings(3, 8).next());

            var found = violations("flat", List.of(flat));

            assertAll(
                    () -> assertTrue(found.contains("flat[0]: member timestamp is not in the schema"), found::toString),
                    () -> assertTrue(found.contains("flat[0]: member tool_name is not in the schema"), found::toString),
                    () -> assertTrue(found.contains("flat[0]: required member at is missing"), found::toString),
                    () -> assertTrue(found.contains("flat[0]: kind tool is outside the closed list"), found::toString));
        }
    }

    private static final List<String> SCENARIO_RESOURCES =
            List.of("scenarios/fully-onboarded.json", "scenarios/running-work.json");

    /** The members the journal's closed schema allows in an entry. */
    private static final Set<String> MEMBERS = Set.of("format_version", "seq", "attempt", "source", "kind", "at",
            "text", "truncated", "tool", "result", "call_id", "path", "stop_reason", "usage", "link", "question_id", "signal",
            "egress", "launch_model", "served_model", "end", "unmapped_lines");

    private static final List<String> REQUIRED = List.of("format_version", "seq", "attempt", "source", "kind", "at");

    private static final List<String> KINDS = List.of("text", "tool_call", "tool_result", "file_changed", "turn",
            "link", "question", "answer_ack", "signal", "egress", "model_differs", "attempt_end");

    private static final Set<String> SOURCES = Set.of("harness", "runtime", "server");

    /** The members of the head the schema types as integers. */
    private static final List<String> INTEGERS = List.of("format_version", "seq", "attempt", "unmapped_lines");

    /**
     * The nested members of the schema with the members each one requires, which are all it allows,
     * and the type of each.
     */
    private static final Map<String, Map<String, Shape>> NESTED = Map.of(
            "tool", Map.of("name", Shape.TEXT, "target", Shape.TEXT_OR_NULL),
            "result", Map.of("bytes", Shape.INTEGER, "failed", Shape.BOOLEAN),
            "link", Map.of("rel", Shape.TEXT, "target", Shape.TEXT_OR_NULL),
            "signal", Map.of("signal", Shape.TEXT, "action", Shape.TEXT),
            "egress", Map.of("destination", Shape.TEXT));

    private static final Set<String> RELATIONS = Set.of("ack", "submit", "ask", "consult", "yield", "infeasible");

    private static String scenario(String resource) throws IOException {
        try (var in = PlanViewScenarioTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(in, resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Collects every activity journal of a scenario: the {@code entries} of each object that names a
     * task, wherever the scenario holds it (a route's representation or a state's own routes).
     */
    @SuppressWarnings("unchecked")
    private static void collectJournals(Object tree, List<List<Map<String, Object>>> journals) {
        if (tree instanceof Map<?, ?> map) {
            if (map.get("task_id") instanceof String && map.get("entries") instanceof List<?> entries) {
                journals.add((List<Map<String, Object>>) entries);
            }
            map.values().forEach(value -> collectJournals(value, journals));
        } else if (tree instanceof List<?> list) {
            list.forEach(value -> collectJournals(value, journals));
        }
    }

    /**
     * @param data the {@code data} object of a stream event
     * @return the entry it carries: the object without the envelope's own {@code event} and {@code scope}
     */
    private static Map<String, Object> withoutEnvelope(Map<String, Object> data) {
        var entry = new LinkedHashMap<>(data);
        entry.remove("event");
        entry.remove("scope");
        return entry;
    }

    /**
     * @param label   what the journal is called in a violation
     * @param journal the entries of one journal, in the order served
     * @return what in them the journal's schema does not allow, empty when they are entries of the journal
     */
    private static List<String> violations(String label, List<Map<String, Object>> journal) {
        var found = new ArrayList<String>();
        long lastSeq = 0;
        for (int index = 0; index < journal.size(); index++) {
            var raw = journal.get(index);
            var at = label + "[" + index + "]";
            raw.keySet().stream().filter(member -> !MEMBERS.contains(member)).sorted()
                    .forEach(member -> found.add(at + ": member " + member + " is not in the schema"));
            REQUIRED.stream().filter(member -> raw.get(member) == null)
                    .forEach(member -> found.add(at + ": required member " + member + " is missing"));
            INTEGERS.stream().filter(member -> raw.get(member) != null && !Shape.INTEGER.holds(raw.get(member)))
                    .forEach(member -> found.add(at + ": member " + member + " is no integer"));
            NESTED.forEach((member, shapes) -> nestedViolations(found, at, member, shapes, raw.get(member)));
            var entry = ActivityEntry.fromMap(raw);
            var version = JsonTree.number(raw, "format_version");
            check(found, version != null && version.intValue() == 1, at + ": format_version is not 1");
            check(found, entry.seq() > lastSeq, at + ": seq " + entry.seq() + " does not rise");
            check(found, entry.attempt() >= 1, at + ": attempt " + entry.attempt() + " is below 1");
            check(found, SOURCES.contains(entry.source()), at + ": source " + entry.source() + " is unknown");
            check(found, KINDS.contains(entry.kind()), at + ": kind " + entry.kind() + " is outside the closed list");
            check(found, isInstant(entry.at()), at + ": at is no instant");
            check(found, raw.get("call_id") == null || raw.get("call_id").equals(entry.toMap().get("call_id")),
                    at + ": member call_id is no text of 1 to 128 characters on a tool call or a tool result");
            check(found, carriesItsMember(entry), at + ": the member of kind " + entry.kind() + " is missing");
            lastSeq = Math.max(lastSeq, entry.seq());
        }
        return found;
    }

    /**
     * A nested member of the journal's schema is closed and requires every member it names; only a
     * {@code target} may be {@code null}.
     */
    private static void nestedViolations(List<String> found, String at, String member, Map<String, Shape> shapes,
            @Nullable Object value) {
        if (!(value instanceof Map<?, ?> nested)) {
            return;
        }
        nested.keySet().stream().map(String::valueOf).filter(name -> !shapes.containsKey(name)).sorted()
                .forEach(name -> found.add(at + ": member " + member + " carries " + name
                        + ", which is not in the schema"));
        shapes.forEach((name, shape) -> {
            if (!nested.containsKey(name)) {
                found.add(at + ": member " + member + " lacks " + name);
            } else if (!shape.holds(nested.get(name))) {
                found.add(at + ": member " + member + " carries " + name + " of the wrong type");
            }
        });
    }

    /** The type the schema gives a member, checked on the value as the scenario carries it. */
    private enum Shape {
        TEXT, TEXT_OR_NULL, INTEGER, BOOLEAN;

        boolean holds(@Nullable Object value) {
            return switch (this) {
                case TEXT -> value instanceof String;
                case TEXT_OR_NULL -> value == null || value instanceof String;
                case INTEGER -> isInteger(value);
                case BOOLEAN -> value instanceof Boolean;
            };
        }

        private static boolean isInteger(@Nullable Object value) {
            return switch (value) {
                case Integer _ -> true;
                case Long _ -> true;
                case JsonNumber(String text) -> text.matches("-?\\d+");
                case null, default -> false;
            };
        }
    }

    /**
     * @param seq  the entry's position
     * @param kind the entry's kind
     * @return the head of a valid entry of that kind, at a generated instant, to which a test adds members
     */
    private static Map<String, @Nullable Object> head(int seq, String kind) {
        var head = new LinkedHashMap<String, @Nullable Object>();
        head.put("format_version", 1);
        head.put("seq", seq);
        head.put("attempt", 1);
        head.put("source", "harness");
        head.put("kind", kind);
        head.put("at", Instant.ofEpochSecond(Generators.integers(0, Integer.MAX_VALUE).next()).toString());
        return head;
    }

    private static void check(List<String> found, boolean holds, String violation) {
        if (!holds) {
            found.add(violation);
        }
    }

    private static boolean isInstant(String at) {
        try {
            Instant.parse(at);
            return true;
        } catch (DateTimeParseException _) {
            return false;
        }
    }

    private static boolean carriesItsMember(ActivityEntry entry) {
        var kind = entry.knownKind();
        if (kind == null) {
            return false;
        }
        var link = entry.link();
        var questionId = entry.questionId();
        return switch (kind) {
            case TEXT -> entry.text() != null;
            case TOOL_CALL -> entry.tool() != null;
            case TOOL_RESULT -> entry.result() != null;
            case FILE_CHANGED -> entry.path() != null;
            case TURN -> true;
            case LINK -> link != null && RELATIONS.contains(link.rel());
            case QUESTION, ANSWER_ACK -> questionId != null && questionId.matches("^Q-[0-9]{3,6}$");
            case SIGNAL -> entry.signal() != null;
            case EGRESS -> entry.egress() != null;
            case MODEL_DIFFERS -> entry.launchModel() != null && entry.servedModel() != null;
            case ATTEMPT_END -> entry.end() != null;
        };
    }
}
