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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.SseEvent;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.ConsentRecord;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.api.onboarding.MachineSettingsUpdateRequest;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.api.system.CleanupDurations;
import de.planmarshall.api.system.CleanupJob;
import de.planmarshall.api.system.CleanupJobState;
import de.planmarshall.api.system.RuntimeLifecycleState;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.ScenarioRegistry;

@DisplayName("SystemScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class SystemScenarioTest {

    @Test
    @DisplayName("loads system scenario and returns full system snapshot with default hour window")
    void shouldLoadScenarioAndReturnSystemSnapshot() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            assertEquals(StandardScenarios.REPORTS_AND_SYSTEM, runtime.currentScenarioName());
            assertEquals("system.running", runtime.currentStateName());

            var res = client.send(HttpRequest.get("/api/v1/system").withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var snapshot = SystemSnapshot.fromJson(res.bodyText());
            assertNotNull(snapshot.runtime());
            assertEquals("0.9.1", snapshot.runtime().version());
            assertEquals(4.0, snapshot.runtime().cpuPercent());
            assertEquals("127.0.0.1:7420", snapshot.runtime().loopbackListener());
            assertTrue(snapshot.runtime().networkListener().contains("192.168.1.20:7421"));

            assertNotNull(snapshot.work());
            assertEquals(3, snapshot.work().plansByState().get("running"));
            assertEquals(4, snapshot.work().tasksRunning());

            assertEquals(5, snapshot.workers().size());
            assertEquals("planner", snapshot.workers().get(0).role());

            assertNotNull(snapshot.jobs());
            assertEquals(3, JsonTree.integer(snapshot.jobs(), "locks_held"));
            // Each lock names what holds it. Only this mock serves the list, for the web app.
            var locks = (List<?>) snapshot.jobs().get("locks");
            assertEquals(3, locks.size());
            assertEquals(Map.of("kind", "plan", "title", "fix-relay", "project", "pm-mcp-clients", "since", "today 13:58"),
                    locks.getFirst());

            assertEquals(3, snapshot.models().size());
            var opus = snapshot.models().get(0);
            assertEquals("claude:opus-4.5", opus.harnessAndModel());
            assertEquals(42, opus.callsCount());
            assertEquals(2020000L, opus.tokensTotal());

            assertNotNull(snapshot.cleanup());
            assertEquals(12, snapshot.cleanup().plansCount());
        }
    }

    @Test
    @DisplayName("filters system snapshot by window and project query parameters")
    void shouldFilterSystemSnapshotByWindowAndProject() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var resToday = client.send(HttpRequest.get("/api/v1/system?window=today&project=pm-mcp-clients").withHeader("Authorization", auth));
            assertEquals(200, resToday.status());

            var snapToday = SystemSnapshot.fromJson(resToday.bodyText());
            assertEquals(1, snapToday.work().activeProjectsCount());
            assertEquals(2, snapToday.work().tasksRunning());

            var opusToday = snapToday.models().get(0);
            assertEquals(164, opusToday.callsCount());
            assertEquals(7890000L, opusToday.tokensTotal());

            var res7d = client.send(HttpRequest.get("/api/v1/system?window=7d").withHeader("Authorization", auth));
            assertEquals(200, res7d.status());
            var snap7d = SystemSnapshot.fromJson(res7d.bodyText());
            var opus7d = snap7d.models().get(0);
            assertEquals(980, opus7d.callsCount());
            assertEquals(48200000L, opus7d.tokensTotal());
        }
    }

    @Test
    @DisplayName("serves release notes for known and unknown versions")
    void shouldServeReleaseNotes() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/system/release-notes?version=0.10.0").withHeader("Authorization", auth));
            assertEquals(200, res.status());
            assertTrue(res.bodyText().contains("pm-mcpd 0.10.0 Release Notes"));

            var unknownVersion = Generators.integers(100, 999).next() + ".0.0";
            var res404 = client.send(HttpRequest.get("/api/v1/system/release-notes?version=" + unknownVersion)
                    .withHeader("Authorization", auth));
            assertEquals(404, res404.status());
        }
    }

    @Test
    @DisplayName("manages runtime lifecycle: stop drain, withdraw, stop now, upgrade")
    void shouldManageRuntimeLifecycle() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            // 1. Drain stop
            var drainBody = JsonTree.write(Map.of("when", "drain", "then", "exit"));
            var resDrain = client.send(HttpRequest.post("/api/v1/operator/runtime/stop").withHeader("Authorization", auth).withBody(drainBody));
            assertEquals(200, resDrain.status());

            var resStatus = client.send(HttpRequest.get("/api/v1/status").withHeader("Authorization", auth));
            var statusMap = JsonTree.asObject(JsonTree.parse(resStatus.bodyText()));
            assertEquals("draining", statusMap.get("lifecycle_state"));
            assertEquals("the console", statusMap.get("draining_by"));
            assertEquals(true, statusMap.get("can_withdraw"));
            // A drain names what it still runs, so the clients draw the list and its count.
            var drainItems = JsonTree.asArray(statusMap.get("drain_remaining_items"));
            assertNotNull(drainItems, "a drain names what it still runs");
            assertFalse(drainItems.isEmpty(), "a drain names at least one item");

            // 2. Withdraw drain
            var resWithdraw = client.send(HttpRequest.delete("/api/v1/operator/runtime/stop").withHeader("Authorization", auth));
            assertEquals(200, resWithdraw.status());

            var resStatusRunning = client.send(HttpRequest.get("/api/v1/status").withHeader("Authorization", auth));
            var statusRunning = JsonTree.asObject(JsonTree.parse(resStatusRunning.bodyText()));
            assertEquals("running", statusRunning.get("lifecycle_state"));

            // 3. Second withdraw fails with 409
            var resWithdrawFail = client.send(HttpRequest.delete("/api/v1/operator/runtime/stop").withHeader("Authorization", auth));
            assertEquals(409, resWithdrawFail.status());

            // 4. Stop now, asking for a restart: the runtime runs again at once
            var stopNowBody = JsonTree.write(Map.of("when", "now", "then", "restart"));
            var resStopNow = client.send(HttpRequest.post("/api/v1/operator/runtime/stop").withHeader("Authorization", auth).withBody(stopNowBody));
            assertEquals(200, resStopNow.status());
            assertEquals("running", JsonTree.string(JsonTree.asObject(JsonTree.parse(resStopNow.bodyText())), "lifecycle_state"));
            assertEquals(RuntimeLifecycleState.RUNNING, runtime.engine().lifecycleState());

            // The old route is gone: the contract has the operator path only.
            var oldRoute = client.send(HttpRequest.post("/api/v1/runtime/stop")
                    .withHeader("Authorization", auth).withBody(stopNowBody));
            assertEquals(404, oldRoute.status(), oldRoute.bodyText());

            // 5. Upgrade
            runtime.engine().reset();
            var upgradeBody = JsonTree.write(Map.of("version", "0.10.0"));
            var resUpgrade = client.send(HttpRequest.post("/api/v1/operator/runtime/upgrade").withHeader("Authorization", auth).withBody(upgradeBody));
            assertEquals(200, resUpgrade.status());
            assertEquals(RuntimeLifecycleState.UPGRADING, runtime.engine().lifecycleState());

            var resWithdrawUpgrade = client.send(HttpRequest.delete("/api/v1/operator/runtime/upgrade").withHeader("Authorization", auth));
            assertEquals(200, resWithdrawUpgrade.status());
            assertEquals(RuntimeLifecycleState.RUNNING, runtime.engine().lifecycleState());
            var resWithdrawNothing = client.send(HttpRequest.delete("/api/v1/operator/runtime/upgrade").withHeader("Authorization", auth));
            assertEquals(409, resWithdrawNothing.status());
            assertEquals("act_not_available", JsonTree.string(JsonTree.asObject(JsonTree.parse(resWithdrawNothing.bodyText())), "error"),
                    "with no upgrade running there is no withdrawal to offer");

            // 6. Upgrade check
            var resCheck = client.send(HttpRequest.post("/api/v1/operator/runtime/upgrade/check").withHeader("Authorization", auth));
            assertEquals(200, resCheck.status());
            var checkMap = JsonTree.asObject(JsonTree.parse(resCheck.bodyText()));
            assertEquals("0.10.0", checkMap.get("version"));
            assertEquals(true, checkMap.get("available"));
        }
    }

    @Test
    @DisplayName("a state that is seeded serves the step its fixture declares, whatever an earlier upgrade left")
    void shouldSeedTheStepOfAnUpgradeFromTheState() throws Exception {
        try (var fresh = MockRuntime.start(StandardScenarios.REPORTS_AND_SYSTEM);
             var upgraded = MockRuntime.start(StandardScenarios.REPORTS_AND_SYSTEM)) {
            var upgradedClient = new UnixSocketHttpClient(upgraded.socketPath());
            upgradedClient.send(HttpRequest.post("/api/v1/operator/runtime/upgrade")
                    .withHeader("Authorization", "Bearer " + upgraded.token()).withBody("{}"));

            fresh.goToState("system.restarting");
            upgraded.goToState("system.restarting");
            var ofFresh = status(fresh);
            var ofUpgraded = status(upgraded);
            upgraded.goToState("system.running");
            var running = status(upgraded);

            assertAll(
                    () -> assertEquals("verifying", ofFresh.get("upgrade_step"), "the step the state declares"),
                    () -> assertEquals("verifying", ofUpgraded.get("upgrade_step"),
                            "the step of the earlier upgrade does not outlive the state"),
                    () -> assertFalse(running.containsKey("upgrade_step"), "a state without a step serves none: " + running));
        }
    }

    private static Map<String, Object> status(MockRuntime runtime) throws IOException {
        var client = new UnixSocketHttpClient(runtime.socketPath());
        return JsonTree.asObject(JsonTree.parse(client.send(HttpRequest.get("/api/v1/status")
                .withHeader("Authorization", "Bearer " + runtime.token())).bodyText()));
    }

    @Test
    @DisplayName("serves the step of an upgrade in the status while it runs, and no step of its own in the answer")
    void shouldServeTheStepOfAnUpgradeInTheStatus() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var target = "1.%d.0".formatted(Generators.integers(0, 99).next());

            var accepted = client.send(HttpRequest.post("/api/v1/operator/runtime/upgrade")
                    .withHeader("Authorization", auth).withBody(JsonTree.write(Map.of("version", target))));
            var upgrading = JsonTree.asObject(JsonTree.parse(client.send(HttpRequest.get("/api/v1/status")
                    .withHeader("Authorization", auth)).bodyText()));
            client.send(HttpRequest.delete("/api/v1/operator/runtime/upgrade").withHeader("Authorization", auth));
            var withdrawn = JsonTree.asObject(JsonTree.parse(client.send(HttpRequest.get("/api/v1/status")
                    .withHeader("Authorization", auth)).bodyText()));

            assertEquals(200, accepted.status());
            assertFalse(accepted.bodyText().contains("preparing"), accepted.bodyText());
            assertEquals("fetching", upgrading.get("upgrade_step"));
            assertEquals(true, upgrading.get("upgrade_withdrawable"));
            assertFalse(withdrawn.containsKey("upgrade_step"), "a withdrawn upgrade has no step");
        }
    }

    @Test
    @DisplayName("a stop now ends without a drain, seen by its runtime.stopping event and no runtime.draining event")
    void stopNowSendsStoppingAndNoDrainingEvent() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var boundary = "subworkflow.returned";
            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();
                var events = new CopyOnWriteArrayList<String>();
                var boundaryLatch = new CountDownLatch(1);
                var reader = new Thread(() -> {
                    try {
                        SseEvent ev;
                        while ((ev = sse.next()) != null) {
                            events.add(String.valueOf(ev.event()));
                            if (boundary.equals(ev.event())) {
                                boundaryLatch.countDown();
                            }
                        }
                    }
                    catch (IOException _) {
                        // stream closed
                    }
                });
                reader.setDaemon(true);
                reader.start();

                var stop = client.send(HttpRequest.post("/api/v1/operator/runtime/stop")
                        .withHeader("Authorization", auth)
                        .withBody(JsonTree.write(Map.of("when", "now", "then", "exit"))));
                assertEquals(200, stop.status(), stop.bodyText());
                var answer = JsonTree.asObject(JsonTree.parse(stop.bodyText()));
                assertEquals("stopping", answer.get("state"));
                assertFalse(answer.containsKey("drain_remaining_items"), "a stop now starts no drain");
                runtime.engine().broadcast(boundary, Map.of());

                assertTrue(boundaryLatch.await(5, TimeUnit.SECONDS), "the boundary arrives: " + events);
                var stopping = events.indexOf("runtime.stopping");
                assertTrue(stopping >= 0, "the stop now reaches the client: " + events);
                assertFalse(events.subList(0, events.indexOf(boundary)).contains("runtime.draining"),
                        "a stop now sends no runtime.draining event: " + events);
            }
        }
    }

    @Test
    @DisplayName("withdraws an operator's drain on the operator path and refuses a drain of a signal and a stop too late")
    void shouldAnswerTheWithdrawalOnTheOperatorPath() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var withdraw = HttpRequest.delete("/api/v1/operator/runtime/stop").withHeader("Authorization", auth);

            runtime.goToState("system.draining");
            var withdrawn = client.send(withdraw);
            assertEquals(200, withdrawn.status(), withdrawn.bodyText());
            assertEquals(RuntimeLifecycleState.RUNNING, runtime.engine().lifecycleState());

            runtime.goToState("system.draining-signal");
            var signal = client.send(withdraw);
            assertEquals(409, signal.status(), signal.bodyText());
            var signalBody = JsonTree.asObject(JsonTree.parse(signal.bodyText()));
            assertEquals("not_withdrawable", signalBody.get("error"));
            assertEquals("operator.system.signal_drain", JsonTree.string(JsonTree.object(signalBody, "detail"), "key"));
            assertEquals(RuntimeLifecycleState.DRAINING, runtime.engine().lifecycleState(),
                    "a refused withdrawal leaves the drain of the signal running");

            runtime.goToState("system.force-stop");
            var tooLate = client.send(withdraw);
            assertEquals(409, tooLate.status(), tooLate.bodyText());
            var tooLateBody = JsonTree.asObject(JsonTree.parse(tooLate.bodyText()));
            assertEquals("not_withdrawable", tooLateBody.get("error"));
            assertEquals("system.stopping.too_late", JsonTree.string(JsonTree.object(tooLateBody, "detail"), "key"));
            assertEquals(RuntimeLifecycleState.STOPPING, runtime.engine().lifecycleState(),
                    "a withdrawal too late leaves the stop running");
        }
    }

    @Test
    @DisplayName("the stop_now act of a drain of a signal stops the runtime now and starts no withdrawable drain")
    void stopNowOfSignalDrainStopsImmediately() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("system.draining-signal");
            var stopNow = stopNowLinkOf(runtime, "system.draining-signal");
            var params = JsonTree.object(stopNow, "params");
            assertEquals("now", JsonTree.string(params, "when"), "the advertised act stops now");

            var stopped = client.send(HttpRequest.post(JsonTree.string(stopNow, "href"))
                    .withHeader("Authorization", auth).withBody(JsonTree.write(params)));
            assertEquals(200, stopped.status(), stopped.bodyText());
            var stoppedBody = JsonTree.asObject(JsonTree.parse(stopped.bodyText()));
            assertEquals("stopping", stoppedBody.get("state"));
            assertEquals(RuntimeLifecycleState.STOPPING, runtime.engine().lifecycleState());
            assertEquals("system.stopped", runtime.currentStateName(), "the scenario follows the act's next state");

            var withdraw = client.send(HttpRequest.delete("/api/v1/operator/runtime/stop").withHeader("Authorization", auth));
            assertEquals(409, withdraw.status(), withdraw.bodyText());
            var withdrawBody = JsonTree.asObject(JsonTree.parse(withdraw.bodyText()));
            assertEquals("not_withdrawable", withdrawBody.get("error"), "no drain was started that could be withdrawn");
            assertEquals(RuntimeLifecycleState.STOPPING, runtime.engine().lifecycleState());
        }
    }

    private static Map<String, Object> stopNowLinkOf(MockRuntime runtime, String stateId) {
        var state = runtime.engine().currentScenario().state(stateId);
        assertNotNull(state, stateId);
        var representation = JsonTree.asObject(state.representation());
        var links = JsonTree.asArray(representation.get("links"));
        assertNotNull(links, "the state offers acts");
        return links.stream().map(JsonTree::asObject)
                .filter(link -> link != null && "stop_now".equals(JsonTree.string(link, "id")))
                .findFirst().orElseThrow();
    }

    @Test
    @DisplayName("answers scope_not_found for an unknown cleanup job")
    void shouldAnswerScopeNotFoundForUnknownCleanupJob() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var unknownJob = "cln-" + Generators.integers(5000, 9999).next();

            for (var act : List.of("remind", "ignore", "delete")) {
                var response = client.send(HttpRequest.post("/api/v1/system/cleanup/" + unknownJob + "/" + act)
                        .withHeader("Authorization", auth).withBody("{}"));

                assertEquals(404, response.status(), act);
                assertEquals("scope_not_found",
                        JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "error"), act);
            }
        }
    }

    @Test
    @DisplayName("lists the kept items with their project and lets go of those a request leaves out")
    void shouldManageTheKeptItems() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var resKept = client.send(HttpRequest.get("/api/v1/system/cleanup/kept").withHeader("Authorization", auth));
            assertEquals(200, resKept.status());
            var keptList = JsonTree.asArray(JsonTree.parse(resKept.bodyText()));
            assertEquals(4, keptList.size());
            // A kept item of a project names it (a member of the mock only).
            assertEquals("pm-mcp-core", JsonTree.asObject(keptList.get(0)).get("project_id"));

            var putKeptBody = JsonTree.write(Map.of("item_ids", List.of("token-usage", "relay-auth")));
            var resPutKept = client.send(HttpRequest.put("/api/v1/system/cleanup/kept").withHeader("Authorization", auth).withBody(putKeptBody));
            assertEquals(200, resPutKept.status());
            var putAnswer = JsonTree.asObject(JsonTree.parse(resPutKept.bodyText()));
            assertEquals(2, JsonTree.integer(putAnswer, "released_count"));
            var afterPut = JsonTree.asArray(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup/kept").withHeader("Authorization", auth)).bodyText()));
            assertEquals(2, afterPut.size());

            // A page request serves one page of the list and says whether another follows.
            var pageOne = JsonTree.asObject(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup/kept?page=1&page_size=1")
                            .withHeader("Authorization", auth)).bodyText()));
            assertEquals(1, JsonTree.asArray(pageOne.get("items")).size());
            assertEquals(true, pageOne.get("has_more"));
            var pageTwo = JsonTree.asObject(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup/kept?page=2&page_size=1")
                            .withHeader("Authorization", auth)).bodyText()));
            assertEquals(1, JsonTree.asArray(pageTwo.get("items")).size());
            assertEquals(false, pageTwo.get("has_more"));

            // The contract has no "all" member: an empty list lets all go, "all" is refused.
            var allBody = JsonTree.write(Map.of("all", true));
            var resAll = client.send(HttpRequest.put("/api/v1/system/cleanup/kept")
                    .withHeader("Authorization", auth).withBody(allBody));
            assertEquals(400, resAll.status(), resAll.bodyText());
            assertEquals("invalid_arguments", JsonTree.string(JsonTree.asObject(JsonTree.parse(resAll.bodyText())), "error"));
            var stillKept = JsonTree.asArray(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup/kept").withHeader("Authorization", auth)).bodyText()));
            assertEquals(2, stillKept.size(), "a refused 'all' changes no kept item");
        }
    }

    @Test
    @DisplayName("manages cleanup job: get open job, postpone, ignore and delete")
    void shouldManageCleanupJob() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            // 1. Get open cleanup job
            var resJob = client.send(HttpRequest.get("/api/v1/system/cleanup").withHeader("Authorization", auth));
            assertEquals(200, resJob.status());
            var job = CleanupJob.fromJson(resJob.bodyText());
            assertEquals("cln-0012", job.jobId());
            assertEquals(CleanupJobState.OPEN, job.state());
            assertEquals(3, job.projectItems().size());
            // The resource carries the durations in force and the residue beside the open job.
            var jobMap = JsonTree.asObject(JsonTree.parse(resJob.bodyText()));
            assertNotNull(jobMap.get("durations"));
            assertNotNull(jobMap.get("residue"));

            // 2. Remind cleanup job
            var resRemind = client.send(HttpRequest.post("/api/v1/system/cleanup/cln-0012/remind").withHeader("Authorization", auth));
            assertEquals(200, resRemind.status());
            var remindMap = JsonTree.asObject(JsonTree.parse(resRemind.bodyText()));
            assertEquals("postponed", remindMap.get("status"));
            assertEquals(3, JsonTree.integer(remindMap, "remind_after_days"));

            // 3. Ignore cleanup job after reset
            runtime.engine().reset();
            var resIgnore = client.send(HttpRequest.post("/api/v1/system/cleanup/cln-0012/ignore").withHeader("Authorization", auth));
            assertEquals(200, resIgnore.status());
            var ignoreMap = JsonTree.asObject(JsonTree.parse(resIgnore.bodyText()));
            assertEquals("done", ignoreMap.get("status"));
            assertEquals("ignore", ignoreMap.get("decision"));

            // 4. Delete cleanup job after reset
            runtime.engine().reset();
            var deleteBody = JsonTree.write(Map.of("unchecked_ids", List.of("token-usage")));
            var resDelete = client.send(HttpRequest.post("/api/v1/system/cleanup/cln-0012/delete").withHeader("Authorization", auth).withBody(deleteBody));
            assertEquals(200, resDelete.status());
            var deleteMap = JsonTree.asObject(JsonTree.parse(resDelete.bodyText()));
            assertEquals("deleted", deleteMap.get("status"));
            assertEquals(1872127584L, JsonTree.number(deleteMap, "freed_bytes").longValue());

            // Cleanup job is now done: GET /api/v1/system/cleanup serves the job in its done state,
            // without links, beside the durations and the residue
            var resDone = client.send(HttpRequest.get("/api/v1/system/cleanup").withHeader("Authorization", auth));
            assertEquals(200, resDone.status());
            var doneMap = JsonTree.asObject(JsonTree.parse(resDone.bodyText()));
            assertEquals("cln-0012", doneMap.get("job_id"));
            assertEquals("done", doneMap.get("state"));
            assertEquals(Map.of(), doneMap.get("links"));
            assertNotNull(doneMap.get("durations"));
            assertNotNull(doneMap.get("residue"));

            // 6. Delete refused while stopping
            runtime.engine().reset();
            client.send(HttpRequest.post("/api/v1/operator/runtime/stop").withHeader("Authorization", auth));
            var resRefused = client.send(HttpRequest.post("/api/v1/system/cleanup/cln-0012/delete").withHeader("Authorization", auth));
            assertEquals(409, resRefused.status());
        }
    }

    @Test
    @DisplayName("serves the cleanup job in its four states and refuses a decision on a decided job, naming who decided")
    void shouldServeTheFourCleanupStatesAndRefuseADecidedJob() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            // open
            var open = JsonTree.asObject(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup").withHeader("Authorization", auth)).bodyText()));
            assertEquals("open", open.get("state"));
            assertNotNull(JsonTree.object(open, "links"));

            // postponed (remind) and a second decision refused with the decision and who took it
            var remind = client.send(HttpRequest.post("/api/v1/system/cleanup/cln-0012/remind")
                    .withHeader("Authorization", auth));
            assertEquals(200, remind.status(), remind.bodyText());
            var postponed = JsonTree.asObject(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup").withHeader("Authorization", auth)).bodyText()));
            assertEquals("postponed", postponed.get("state"));
            assertEquals(Map.of(), postponed.get("links"));
            var remindAgain = client.send(HttpRequest.post("/api/v1/system/cleanup/cln-0012/remind")
                    .withHeader("Authorization", auth));
            assertEquals(409, remindAgain.status(), remindAgain.bodyText());
            var decided = JsonTree.asObject(JsonTree.parse(remindAgain.bodyText()));
            assertEquals("remind", decided.get("decision"));
            assertNotNull(decided.get("who"));

            // done (ignore)
            runtime.engine().reset();
            assertEquals(200, client.send(HttpRequest.post("/api/v1/system/cleanup/cln-0012/ignore")
                    .withHeader("Authorization", auth)).status());
            var ignored = JsonTree.asObject(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup").withHeader("Authorization", auth)).bodyText()));
            assertEquals("done", ignored.get("state"));
            assertEquals(Map.of(), ignored.get("links"));

            // deleting: the state scripts progress for the active job
            runtime.engine().reset();
            runtime.goToState("cleanup.running");
            var deleting = JsonTree.asObject(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup").withHeader("Authorization", auth)).bodyText()));
            assertEquals("deleting", deleting.get("state"));
            assertEquals(Map.of(), deleting.get("links"));
        }
    }

    @Test
    @DisplayName("after a withdrawal no runtime.draining event reaches a client and lifecycle_state stays running")
    void afterWithdrawalNoDrainingEventReachesClient() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            // The boundary: an event broadcast after the withdrawal answered. Every event of the
            // drain the withdrawal ended had to be sent, or dropped, before it.
            // The mock sends only what the catalogue has: an event no part of this scenario sends marks the boundary.
            var boundary = "subworkflow.returned";

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                var events = new CopyOnWriteArrayList<String>();
                var boundaryLatch = new CountDownLatch(1);
                var reader = new Thread(() -> {
                    try {
                        SseEvent ev;
                        while ((ev = sse.next()) != null) {
                            events.add(String.valueOf(ev.event()));
                            if (boundary.equals(ev.event())) {
                                boundaryLatch.countDown();
                            }
                        }
                    } catch (IOException _) {
                        // stream closed
                    }
                });
                reader.setDaemon(true);
                reader.start();

                runtime.goToState("system.draining");
                var resWithdraw = client.send(HttpRequest.delete("/api/v1/operator/runtime/stop").withHeader("Authorization", auth));
                assertEquals(200, resWithdraw.status());
                runtime.engine().broadcast(boundary, Map.of());

                assertTrue(boundaryLatch.await(5, TimeUnit.SECONDS), "the boundary arrives: " + events);
                var withdrawn = events.indexOf("runtime.drain_withdrawn");
                assertTrue(withdrawn >= 0, "the withdrawal reaches the client: " + events);
                assertFalse(events.subList(withdrawn, events.indexOf(boundary)).contains("runtime.draining"),
                        "no runtime.draining event must reach client after withdrawal: " + events);

                var resStatus = client.send(HttpRequest.get("/api/v1/status").withHeader("Authorization", auth));
                var status = JsonTree.asObject(JsonTree.parse(resStatus.bodyText()));
                assertEquals("running", status.get("lifecycle_state"));
            }
        }
    }

    private static final String SETTINGS = "/api/v1/machine/settings";
    private static final String UPGRADE = "/api/v1/operator/runtime/upgrade";
    private static final String UPDATES_STATE = StandardScenarios.REPORTS_AND_SYSTEM + "#system.updates";

    @Test
    @DisplayName("the open cleanup job serves the durations saved in the settings, and a reminder counts by them")
    void shouldServeTheSavedDurationsWithTheOpenJob() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var days = Generators.integers(CleanupDurations.MINIMUM_RETENTION_DAYS, 90);
            // One more than the default, so a job that still serves the default is told apart.
            var saved = new CleanupDurations(days.next(), days.next(), days.next(), days.next(), days.next(),
                    CleanupDurations.DEFAULT_REMIND_DAYS + Generators.integers(1, 9).next());
            var revision = MachineSettingsRecord.fromJson(
                    client.send(HttpRequest.get(SETTINGS).withHeader("Authorization", auth)).bodyText()).revision();

            var save = client.send(HttpRequest.json("PUT", SETTINGS,
                    new MachineSettingsUpdateRequest("cleanup_durations", saved.toJson(), revision).toJson())
                    .withHeader("Authorization", auth));
            var open = JsonTree.asObject(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup").withHeader("Authorization", auth)).bodyText()));
            var settings = MachineSettingsRecord.fromJson(
                    client.send(HttpRequest.get(SETTINGS).withHeader("Authorization", auth)).bodyText());
            var remind = JsonTree.asObject(JsonTree.parse(client.send(
                    HttpRequest.post("/api/v1/system/cleanup/cln-0012/remind").withHeader("Authorization", auth))
                    .bodyText()));

            assertAll(
                    () -> assertEquals(200, save.status(), save.bodyText()),
                    () -> assertEquals("cln-0012", open.get("job_id")),
                    () -> assertEquals(saved, CleanupDurations.fromMap(JsonTree.object(open, "durations"))),
                    () -> assertEquals(saved, settings.cleanupDurations()),
                    () -> assertEquals(saved.remindAfterDays(), JsonTree.integer(remind, "remind_after_days")));
        }
    }

    private static List<String> consentKinds(UnixSocketHttpClient client, String auth) throws IOException {
        var res = client.send(HttpRequest.get(SETTINGS).withHeader("Authorization", auth));
        assertEquals(200, res.status());
        return MachineSettingsRecord.fromJson(res.bodyText()).consents().stream().map(ConsentRecord::kind).toList();
    }

    @Test
    @DisplayName("an upgrade confirmed with remember leaves install_release in the remembered consents, and withdrawing removes it")
    void shouldRememberTheConsentOfAnUpgradeConfirmedWithTheChoice() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            assertFalse(consentKinds(client, auth).contains("install_release"));

            var upgrade = client.send(HttpRequest.post(UPGRADE).withHeader("Authorization", auth)
                    .withBody(JsonTree.write(Map.of("version", "0.10.0", "when", "drain", "remember", true))));

            assertEquals(200, upgrade.status());
            assertTrue(consentKinds(client, auth).contains("install_release"),
                    "the consent is remembered with the upgrade");
            var remembered = MachineSettingsRecord.fromJson(
                    client.send(HttpRequest.get(SETTINGS).withHeader("Authorization", auth)).bodyText()).consents()
                    .stream().filter(consent -> consent.knownKind() == ConsentKind.INSTALL_RELEASE).findFirst()
                    .orElseThrow();

            // A consent is withdrawn by the id the runtime names it by, never by its kind.
            var withdrawn = client.send(HttpRequest.delete(MachineApiPaths.consent(
                    Objects.requireNonNull(remembered.consentId()))).withHeader("Authorization", auth));

            assertEquals(200, withdrawn.status());
            assertFalse(consentKinds(client, auth).contains("install_release"),
                    "a withdrawn consent is not remembered");
        }
    }

    @Test
    @DisplayName("an upgrade confirmed without the choice remembers nothing")
    void shouldRememberNothingWithoutTheChoice() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var before = consentKinds(client, auth);

            var upgrade = client.send(HttpRequest.post(UPGRADE).withHeader("Authorization", auth)
                    .withBody(JsonTree.write(Map.of("version", "0.10.0", "when", "drain"))));

            assertEquals(200, upgrade.status());
            assertEquals(before, consentKinds(client, auth));
        }
    }

    @Test
    @DisplayName("the state of unattended updates lists a consent of an unknown kind beside the consents to updates, and withdraws it by its id")
    void shouldServeAndWithdrawAConsentOfAnUnknownKind() throws Exception {
        try (var runtime = MockRuntime.start(UPDATES_STATE)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var res = client.send(HttpRequest.get(SETTINGS).withHeader("Authorization", auth));
            var settings = MachineSettingsRecord.fromJson(res.bodyText());
            assertEquals(List.of("check_updates", "update_kit_skill", "update_project_skill", "sync_calendar"),
                    settings.consents().stream().map(ConsentRecord::kind).toList());
            assertEquals("api-sheriff", settings.consents().get(2).project());
            assertFalse(settings.aspects().isEmpty(), "the record's other values are read with it");

            var unknown = settings.consents().get(3);
            var withdrawn = client.send(HttpRequest.delete(MachineApiPaths.consent(
                    Objects.requireNonNull(unknown.consentId()))).withHeader("Authorization", auth));

            assertEquals(200, withdrawn.status());
            assertEquals(List.of("check_updates", "update_kit_skill", "update_project_skill"),
                    consentKinds(client, auth));
        }
    }

    @Test
    @DisplayName("a state that declares its remembered consents says all of them: the allowed speech methods add none")
    void shouldKeepTheDeclaredConsentsBesideAnAllowedSpeechMethod() throws Exception {
        var registry = new ScenarioRegistry();
        var channel = Generators.letterStrings(4, 12).next();
        var name = consentsScenario(registry, "[{\"kind\":\"transcribe_browser\",\"status\":\"remembered\","
                + "\"remember\":true,\"channel\":\"" + channel + "\"}]", "\"speech\": {\"allowed\": [\"browser\"]},");
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().registry(registry).scenario(name)
                     .timing(MockTiming.ORDERED).build())) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var res = client.send(HttpRequest.get(SETTINGS).withHeader("Authorization", "Bearer " + runtime.token()));

            var consents = MachineSettingsRecord.fromJson(res.bodyText()).consents();
            assertEquals(List.of("transcribe_browser"), consents.stream().map(ConsentRecord::kind).toList());
            assertEquals(channel, consents.getFirst().channel());
        }
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("a scenario whose declared consents cannot be read is refused before it replaces the running one")
    @CsvSource(delimiter = '|', value = {
            "no array | {}",
            "a consent without a kind | [{\"status\":\"remembered\"}]",
            "an entry that is no object | [7]"})
    void shouldRefuseAScenarioWithUnreadableConsents(String what, String consents) throws Exception {
        var registry = new ScenarioRegistry();
        var broken = consentsScenario(registry, consents, "");
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().registry(registry)
                     .scenario("reports-and-system").timing(MockTiming.ORDERED).build())) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var before = consentKinds(client, auth);
            var engine = runtime.engine();

            var failure = assertThrows(IllegalStateException.class, () -> engine.switchScenario(broken), what);

            assertTrue(failure.getMessage().contains("facts.runtime.consents"), failure.getMessage());
            assertEquals("reports-and-system", runtime.currentScenarioName(), "the refused switch keeps the scenario");
            assertEquals(before, consentKinds(client, auth), "and its remembered consents");
        }
    }

    @Test
    @DisplayName("a scenario whose consents of projects name a kind the mock cannot seed is refused before it replaces the running one")
    void shouldRefuseAScenarioWithAnUnknownProjectConsent() throws Exception {
        var registry = new ScenarioRegistry();
        var unknown = "kind_of_" + Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
        var broken = consentsScenario(registry, "[]", "\"project_consents\": [{\"kind\":\"" + unknown
                + "\",\"status\":\"remembered\",\"remember\":true,\"project\":\"core\"}],");
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().registry(registry)
                     .scenario("reports-and-system").timing(MockTiming.ORDERED).build())) {
            var engine = runtime.engine();

            var failure = assertThrows(IllegalStateException.class, () -> engine.switchScenario(broken));

            assertTrue(failure.getMessage().contains("facts.runtime.project_consents"), failure.getMessage());
            assertTrue(failure.getMessage().contains(unknown), failure.getMessage());
            assertEquals("reports-and-system", runtime.currentScenarioName(), "the refused switch keeps the scenario");
        }
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("a scenario whose remembered consents name one id twice is refused before it replaces the running one")
    @CsvSource(delimiter = '|', value = {
            "facts.runtime.consents | [{\"kind\":\"scan_harnesses\",\"status\":\"remembered\",\"consent_id\":\"%1$s\"},"
                    + "{\"kind\":\"fetch_icons\",\"status\":\"remembered\",\"consent_id\":\"%1$s\"}] | ''",
            "facts.runtime.project_consents | [{\"kind\":\"scan_harnesses\",\"status\":\"remembered\",\"consent_id\":\"%1$s\"}]"
                    + " | \"project_consents\": [{\"kind\":\"inspect_checkout\",\"status\":\"remembered\",\"remember\":true,"
                    + "\"project\":\"core\",\"consent_id\":\"%1$s\"}],"})
    void shouldRefuseAScenarioWhoseConsentsShareAnId(String path, String consents, String otherFacts) throws Exception {
        var registry = new ScenarioRegistry();
        var id = "con-" + Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        var broken = consentsScenario(registry, consents.formatted(id), otherFacts.formatted(id));
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().registry(registry)
                     .scenario("reports-and-system").timing(MockTiming.ORDERED).build())) {
            var engine = runtime.engine();

            var failure = assertThrows(IllegalStateException.class, () -> engine.switchScenario(broken));

            assertTrue(failure.getMessage().contains(path), failure.getMessage());
            assertTrue(failure.getMessage().contains(id), failure.getMessage());
            assertEquals("reports-and-system", runtime.currentScenarioName(), "the refused switch keeps the scenario");
        }
    }

    @Test
    @DisplayName("a consent without an id is seeded with one no other record declares, however often the scenario was seeded")
    void shouldGenerateNoIdAScenarioDeclares() throws Exception {
        var registry = new ScenarioRegistry();
        // The ids the mock would generate first, whatever number of seedings came before this one.
        var declared = IntStream.rangeClosed(1, 60).mapToObj("con-%06d"::formatted).toList();
        var records = declared.stream().map(id -> "{\"kind\":\"kind_of_" + id.substring(4)
                + "\",\"status\":\"remembered\",\"consent_id\":\"" + id + "\"}").collect(Collectors.joining(","));
        var seeded = consentsScenario(registry,
                "[{\"kind\":\"fetch_icons\",\"status\":\"remembered\"}," + records + "]", "");

        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().registry(registry)
                     .scenario(seeded).timing(MockTiming.ORDERED).build())) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var res = client.send(HttpRequest.get(SETTINGS).withHeader("Authorization", "Bearer " + runtime.token()));

            var ids = MachineSettingsRecord.fromJson(res.bodyText()).consents().stream()
                    .map(ConsentRecord::consentId).toList();
            assertEquals(declared.size() + 1, ids.size(), ids.toString());
            assertEquals(declared, ids.subList(1, ids.size()));
            assertNotNull(ids.getFirst());
            assertFalse(declared.contains(ids.getFirst()), "the generated id repeats a declared one: " + ids.getFirst());
        }
    }

    private static String consentsScenario(ScenarioRegistry registry, String consents, String otherFacts) {
        var name = "consents-" + Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        registry.register(ScenarioLoader.load("""
                {
                  "format_version": 1,
                  "name": "%1$s",
                  "start": "roles.speech",
                  "states": {
                    "roles.speech": {
                      "representation": {
                        "scope": { "kind": "machine" },
                        "state": { "state_id": "roles.speech" },
                        "facts": { "runtime": { %3$s "consents": %2$s } },
                        "links": []
                      }
                    }
                  }
                }
                """.formatted(name, consents, otherFacts), name));
        return name;
    }

    @Test
    @DisplayName("the state of unattended updates serves the reports of an update, an upgrade and a failed upgrade with its reason")
    void shouldServeTheReportsOfUnattendedUpdates() throws Exception {
        try (var runtime = MockRuntime.start(UPDATES_STATE)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/reports").withHeader("Authorization", auth));

            assertEquals(200, res.status());
            var items = ReportsPage.fromJson(res.bodyText()).items();
            assertEquals(List.of("system.upgraded", "system.upgraded", "project.onboarded", "kit.updated"),
                    items.stream().map(item -> item.kind().value()).toList());
            assertEquals(List.of("The upgrade to 0.10.0 failed: the release is not attested",
                            "PM-MCP upgraded to 0.9.1", "pm-mcp-core is onboarded", "Fancy MCP updated to 1.04"),
                    items.stream().map(item -> item.localizedSubject("en")).toList());
            assertEquals("Das Upgrade auf 0.10.0 ist fehlgeschlagen: the release is not attested",
                    items.getFirst().localizedSubject("de"));
            assertEquals("/api/v1/system", items.getFirst().detail());
            assertEquals("/api/v1/system", items.get(1).detail());
            assertNull(items.getLast().detail(), "kit.updated leads nowhere until the kit is built");
        }
    }
}
