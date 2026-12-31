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
import java.time.Instant;
import java.util.List;
import java.util.Set;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.report.PlanCompletionReport;
import de.planmarshall.api.report.ReadReportsRequest;
import de.planmarshall.api.report.ReadReportsResponse;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportKind;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.api.report.UnreadReportsResponse;

@DisplayName("ReportsScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class ReportsScenarioTest {

    @Test
    @DisplayName("loads reports scenario and serves paged unread reports")
    void shouldLoadScenarioAndListReports() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            assertEquals(StandardScenarios.REPORTS_AND_SYSTEM, runtime.currentScenarioName());
            assertEquals("reports.unread", runtime.currentStateName());

            var res = client.send(HttpRequest.get("/api/v1/reports").withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var page = ReportsPage.fromJson(res.bodyText());
            assertEquals(5, page.items().size());
            assertEquals(7, page.unreadCount());
            assertTrue(page.hasOlder());
            assertEquals(2, page.olderCount());
            assertNotNull(page.oldestUnreadTime());

            var first = page.items().get(0);
            assertTrue("rep-0143".equals(first.id()) || "rep-0144".equals(first.id()));

            // Check item sent significantly later
            var typo = page.items().stream().filter(r -> "rep-0139".equals(r.id())).findFirst().orElseThrow();
            assertTrue(typo.isSentLater());
            assertEquals(ReportKind.PLAN_ENDED, typo.kind());
        }
    }

    @Test
    @DisplayName("pages older reports with ?older=true")
    void shouldPageOlderReports() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/reports?older=true").withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var page = ReportsPage.fromJson(res.bodyText());
            assertEquals(2, page.items().size());
            assertFalse(page.hasOlder());
            assertEquals("rep-0120", page.items().get(0).id());
            assertEquals("rep-0110", page.items().get(1).id());
        }
    }

    @Test
    @DisplayName("filters reports by project query parameter")
    void shouldFilterReportsByProject() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/reports?project=pm-mcp-core").withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var page = ReportsPage.fromJson(res.bodyText());
            assertEquals(2, page.items().size());
            assertTrue(page.items().stream().allMatch(r -> "pm-mcp-core".equals(r.from().projectId())));
        }
    }

    @Test
    @DisplayName("marks single report read and broadcasts SSE event")
    void shouldMarkSingleReportReadAndBroadcastEvent() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                var res = client.send(HttpRequest.json("POST", "/api/v1/reports/rep-0142/read", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, res.status());

                var event = sse.next();
                assertNotNull(event);
                assertEquals("report.read", event.event());
                var eventData = JsonTree.asObject(JsonTree.parse(event.data()));
                assertEquals(List.of("rep-0142"), eventData.get("report_ids"), event.data());

                // Verify report leaves unread list
                var listRes = client.send(HttpRequest.get("/api/v1/reports").withHeader("Authorization", auth));
                var page = ReportsPage.fromJson(listRes.bodyText());
                assertFalse(page.items().stream().anyMatch(r -> "rep-0142".equals(r.id())));

                // Second call returns already_read
                var secondRes = client.send(HttpRequest.json("POST", "/api/v1/reports/rep-0142/read", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, secondRes.status());
                var secondData = JsonTree.asObject(JsonTree.parse(secondRes.body()));
                assertEquals("already_read", JsonTree.string(secondData, "status"));
            }
        }
    }

    @Test
    @DisplayName("announces one report.read for all reports of a marking")
    void shouldAnnounceOneEventForAllReportsOfAMarking() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var shown = ReportsPage.fromJson(client.send(HttpRequest.get("/api/v1/reports")
                    .withHeader("Authorization", auth)).bodyText()).items().stream().map(ReportItem::id).toList();
            var count = Generators.integers(2, shown.size() - 1).next();
            var several = shown.subList(0, count);
            var after = shown.get(count);

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                var marked = client.send(HttpRequest.json("POST", "/api/v1/reports/read",
                        ReadReportsRequest.of(several).toJson()).withHeader("Authorization", auth));
                assertEquals(200, marked.status(), marked.bodyText());
                // The marking after it tells where the first one's events end.
                var next = client.send(HttpRequest.json("POST", "/api/v1/reports/" + after + "/read", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, next.status(), next.bodyText());

                var first = sse.next();
                var second = sse.next();
                assertNotNull(first);
                assertNotNull(second);
                assertAll(
                        () -> assertEquals(count, ReadReportsResponse.fromJson(marked.bodyText()).markedCount()),
                        () -> assertEquals("report.read", first.event()),
                        () -> assertEquals(Set.copyOf(several), idsOf(first.data()), first.data()),
                        () -> assertEquals("report.read", second.event()),
                        () -> assertEquals(Set.of(after), idsOf(second.data()),
                                "one event carried every report of the first marking"));
            }
        }
    }

    @Test
    @DisplayName("takes the reading back for exactly the named reports and announces them")
    void shouldTakeBackTheReadingOfTheNamedReports() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var shown = unreadPage(client, auth).items().stream().map(ReportItem::id).toList();
            var before = unreadPage(client, auth).unreadCount();
            // Another client has read the first one: it is no part of this marking.
            assertEquals(200, client.send(HttpRequest.json("POST", "/api/v1/reports/" + shown.get(0) + "/read", "{}")
                    .withHeader("Authorization", auth)).status());
            var marked = ReadReportsResponse.fromJson(client.send(HttpRequest.json("POST", "/api/v1/reports/read",
                    ReadReportsRequest.of(shown.subList(0, 4)).toJson()).withHeader("Authorization", auth)).bodyText());
            var gone = "rep-" + Generators.integers(9000, 9999).next();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                var sse = exchange.events();
                var named = List.of(shown.get(1), shown.get(3), gone);
                var answer = client.send(HttpRequest.json("POST", "/api/v1/reports/unread",
                        ReadReportsRequest.of(named).toJson()).withHeader("Authorization", auth));
                assertEquals(200, answer.status(), answer.bodyText());
                var event = sse.next();
                var page = unreadPage(client, auth);
                var unread = page.items().stream().map(ReportItem::id).toList();

                assertNotNull(event);
                assertAll(
                        () -> assertEquals(Set.copyOf(shown.subList(1, 4)), Set.copyOf(marked.reportIds()),
                                "the report another client had read is no part of the marking"),
                        () -> assertEquals(Set.of(shown.get(1), shown.get(3)),
                                Set.copyOf(UnreadReportsResponse.fromJson(answer.bodyText()).reportIds()),
                                "a report that is gone is left out, never an error"),
                        () -> assertEquals("report.unread", event.event()),
                        () -> assertEquals(Set.of(shown.get(1), shown.get(3)), idsOf(event.data())),
                        () -> assertEquals(before - 2, page.unreadCount()),
                        () -> assertTrue(unread.containsAll(List.of(shown.get(1), shown.get(3))), unread.toString()),
                        () -> assertFalse(unread.contains(shown.get(0)), "read by another client, not named"),
                        () -> assertFalse(unread.contains(shown.get(2)), "marked with them, not named"));
            }
        }
    }

    @Test
    @DisplayName("refuses to take a reading back without naming a report")
    void shouldRefuseUnreadWithoutReportIds() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var res = client.send(HttpRequest.json("POST", "/api/v1/reports/unread", "{}")
                    .withHeader("Authorization", "Bearer " + runtime.token()));

            assertEquals(400, res.status());
            assertEquals("invalid_arguments",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(res.body())), "error"));
        }
    }

    private static ReportsPage unreadPage(UnixSocketHttpClient client, String auth) throws IOException {
        return ReportsPage.fromJson(client.send(HttpRequest.get("/api/v1/reports")
                .withHeader("Authorization", auth)).bodyText());
    }

    private static Set<Object> idsOf(String data) throws IOException {
        var event = JsonTree.asObject(JsonTree.parse(data));
        assertNotNull(event, data);
        return event.get("report_ids") instanceof List<?> ids ? Set.copyOf(ids) : Set.of();
    }

    @ParameterizedTest(name = "{0} has no report of {1}")
    @CsvSource({
            "reports.empty, fix-relay",
            "reports.completion-landed, docs-typo",
            "reports.completion-nothing, fix-relay",
            "reports.completion-aborted, relay-failed",
            "reports.completion-failed, relay-aborted"})
    @DisplayName("answers 404 for a completion report the state does not carry, though the scenario has a route for it")
    void shouldServeOnlyTheCompletionReportsOfTheState(String state, String planId) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS_AND_SYSTEM + "#" + state)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var res = client.send(HttpRequest.get("/api/v1/plans/" + planId + "/completion")
                    .withHeader("Authorization", "Bearer " + runtime.token()));

            assertEquals(404, res.status(), res.bodyText());
            assertEquals("scope_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(res.body())), "error"));
        }
    }

    @Test
    @DisplayName("marks shown reports read via POST /api/v1/reports/read")
    void shouldMarkAllReportsRead() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var listBefore = client.send(HttpRequest.get("/api/v1/reports").withHeader("Authorization", auth));
            var pageBefore = ReportsPage.fromJson(listBefore.bodyText());
            var shownIds = pageBefore.items().stream().map(ReportItem::id).toList();
            assertEquals(5, shownIds.size());

            // A non-prefix selection: the second and the fourth shown report. A selection of the
            // first n would pass even if the mock ignored which ids it was given.
            var chosenIds = List.of(shownIds.get(1), shownIds.get(3));
            var untouchedIds = shownIds.stream().filter(id -> !chosenIds.contains(id)).toList();

            var reqBody = ReadReportsRequest.of(chosenIds).toJson();
            var res = client.send(HttpRequest.json("POST", "/api/v1/reports/read", reqBody)
                    .withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var readResp = ReadReportsResponse.fromJson(res.bodyText());
            assertEquals(2, readResp.markedCount());

            // Five of the seven unread reports remain: the three unrequested shown ones and the two
            // older ones.
            var listRes = client.send(HttpRequest.get("/api/v1/reports").withHeader("Authorization", auth));
            var page = ReportsPage.fromJson(listRes.bodyText());
            var remainingIds = page.items().stream().map(ReportItem::id).toList();
            assertAll(
                    () -> assertEquals(5, page.unreadCount()),
                    () -> assertEquals(5, page.items().size()),
                    () -> assertTrue(chosenIds.stream().noneMatch(remainingIds::contains),
                            "every requested id left the unread list: " + remainingIds),
                    () -> assertTrue(remainingIds.containsAll(untouchedIds),
                            "every unrequested shown id stays unread: " + remainingIds));
        }
    }

    @Test
    @DisplayName("refuses a mark-all body that carries no list of report ids, or one with a member that is no id")
    void shouldRefuseMarkAllWithoutReportIds() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            for (var body : List.of("{\"all\":true}", "", "{\"report_ids\":\"rep-0142\"}",
                    "{\"report_ids\":[\"rep-0142\",null]}", "{\"report_ids\":[\"rep-0142\",7]}")) {
                var res = client.send(HttpRequest.json("POST", "/api/v1/reports/read", body)
                        .withHeader("Authorization", auth));
                var refusal = JsonTree.asObject(JsonTree.parse(res.bodyText()));

                assertAll(
                        () -> assertEquals(400, res.status(), "body: " + body),
                        () -> assertEquals("invalid_arguments", JsonTree.string(refusal, "error"), "body: " + body),
                        () -> assertNotNull(JsonTree.string(refusal, "message"), "body: " + body));
            }

            // None of the refused bodies marked a report: the page still lists the same five.
            var listRes = client.send(HttpRequest.get("/api/v1/reports").withHeader("Authorization", auth));
            var page = ReportsPage.fromJson(listRes.bodyText());
            assertAll(
                    () -> assertEquals(7, page.unreadCount(), "a refused body marks nothing"),
                    () -> assertEquals(5, page.items().size()));
        }
    }

    @Test
    @DisplayName("serves plan completion report with full token breakdown")
    void shouldServePlanCompletionReport() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/plans/fix-relay/completion")
                    .withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var report = PlanCompletionReport.fromJson(res.bodyText());
            assertEquals("fix-relay", report.planId());
            assertEquals("merged", report.outcome());
            assertEquals(214, report.pullRequestNumber());
            assertEquals(3, report.deliverables().size());
            assertEquals(1, report.replanningRecords().size());
            assertEquals(2, report.decisionRecords().size());
            // The mock serves the plan's own start and end times, which the client reads as they are.
            assertEquals(Instant.parse("2026-10-16T08:40:00Z"), report.startedAt());
            assertEquals(Instant.parse("2026-10-16T11:20:00Z"), report.endedAt());

            assertNotNull(report.tokenUsage());
            assertEquals(412000L, report.tokenUsage().totalTokens());
            assertTrue(report.tokenUsage().isFloor());
            assertEquals("their worker was terminated", report.tokenUsage().unmeasuredReason());
            assertEquals(4, report.tokenUsage().byPhase().size());
            assertEquals(3, report.tokenUsage().byRole().size());
            assertEquals(3, report.tokenUsage().byModel().size());
            assertEquals(3, report.tokenUsage().wasteRecords().size());
            assertEquals(52000L, report.tokenUsage().totalWasteTokens());
            assertEquals(13, report.tokenUsage().wasteSharePercent());
        }
    }

    @Test
    @DisplayName("serves a completion report with the plan's own calls and a change map")
    void shouldServeOwnCallsAndChangeMap() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/plans/fix-relay/completion")
                    .withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var report = PlanCompletionReport.fromJson(res.bodyText());
            assertEquals(3, report.ownCalls().size());
            var shortcut = report.ownCalls().getFirst();
            assertEquals("shortcut", shortcut.kind());
            assertEquals("the single-subscriber path only", shortcut.limit());
            assertEquals("a second subscriber connects", shortcut.endsWhen());
            assertEquals("conflicts", shortcut.judgment());
            assertEquals("a test per transport, websocket and SSE", shortcut.conflictTarget());
            assertNotNull(report.changeMap());
            assertEquals("partial", report.changeMap().state());
            assertEquals("the vendored tree is not tracked", report.changeMap().cause());
            assertTrue(report.changeMap().diagram().contains("cursor"), report.changeMap().diagram());
        }
    }

    @Test
    @DisplayName("serves a completion report without own calls or a change map")
    void shouldServeCompletionReportWithoutOwnCalls() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/plans/docs-typo/completion")
                    .withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var report = PlanCompletionReport.fromJson(res.bodyText());
            assertEquals("docs-typo", report.planId());
            assertTrue(report.ownCalls().isEmpty());
            assertNull(report.changeMap());
        }
    }

    @Test
    @DisplayName("refuses completion report for running plan with 409 Conflict")
    void shouldRefuseCompletionReportForRunningPlan() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/plans/relay-token-store/completion")
                    .withHeader("Authorization", auth));
            assertEquals(409, res.status());

            var body = JsonTree.asObject(JsonTree.parse(res.body()));
            // A running plan does not offer its completion report yet: the catalogue's act_not_available.
            assertEquals("act_not_available", JsonTree.string(body, "error"));
            assertTrue(JsonTree.string(body, "message").contains("running"));
        }
    }

    @Test
    @DisplayName("serves the aborted and the failed completion report from the scenario fixtures")
    void shouldServeTheAbortedAndFailedCompletionReports() throws Exception {
        try (var aborted = MockRuntime.start(StandardScenarios.REPORTS_AND_SYSTEM + "#reports.completion-aborted")) {
            var client = new UnixSocketHttpClient(aborted.socketPath());
            var res = client.send(HttpRequest.get("/api/v1/plans/relay-aborted/completion")
                    .withHeader("Authorization", "Bearer " + aborted.token()));

            var report = PlanCompletionReport.fromJson(res.bodyText());
            assertEquals("aborted", report.outcome());
            assertNotNull(report.reason());
            assertEquals(18000L, report.tokenUsage().totalTokens());
        }

        try (var failed = MockRuntime.start(StandardScenarios.REPORTS_AND_SYSTEM + "#reports.completion-failed")) {
            var client = new UnixSocketHttpClient(failed.socketPath());
            var res = client.send(HttpRequest.get("/api/v1/plans/relay-failed/completion")
                    .withHeader("Authorization", "Bearer " + failed.token()));

            var report = PlanCompletionReport.fromJson(res.bodyText());
            assertEquals("failed", report.outcome());
            assertTrue(report.tokenUsage().isFloor());
            assertEquals("the reviewer's harness reported no tokens", report.tokenUsage().unmeasuredReason());
        }
    }

    @Test
    @DisplayName("serves an empty inbox from the reports.empty state fixture")
    void shouldServeTheEmptyInboxState() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS_AND_SYSTEM + "#reports.empty")) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var res = client.send(HttpRequest.get("/api/v1/reports")
                    .withHeader("Authorization", "Bearer " + runtime.token()));

            var page = ReportsPage.fromJson(res.bodyText());
            assertEquals(0, page.unreadCount());
            assertTrue(page.items().isEmpty());
        }
    }

    @Test
    @DisplayName("returns 404 for non-existent report or completion report")
    void shouldReturn404ForNonExistentResources() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var unknownReport = "rep-" + Generators.integers(1000, 9999).next();
            var unknownPlan = Generators.letterStrings(4, 10).next().toLowerCase();
            var res1 = client.send(HttpRequest.get("/api/v1/reports/" + unknownReport)
                    .withHeader("Authorization", auth));
            assertEquals(404, res1.status());
            assertEquals("scope_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(res1.bodyText())), "error"));

            var res2 = client.send(HttpRequest.json("POST", "/api/v1/reports/" + unknownReport + "/read", "{}")
                    .withHeader("Authorization", auth));
            assertEquals(404, res2.status());
            assertEquals("scope_not_found",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(res2.bodyText())), "error"));

            var res3 = client.send(HttpRequest.get("/api/v1/plans/" + unknownPlan + "/completion")
                    .withHeader("Authorization", auth));
            assertEquals(404, res3.status());
        }
    }

    @Test
    @DisplayName("filters reports by project=. dot alias and fetches single report")
    void shouldFilterByDotAliasAndFetchSingleReport() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.REPORTS)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/reports?project=.").withHeader("Authorization", auth));
            assertEquals(200, res.status());
            var page = ReportsPage.fromJson(res.bodyText());
            assertTrue(page.items().stream().allMatch(r -> "pm-mcp-clients".equals(r.from().projectId())));

            var singleRes = client.send(HttpRequest.get("/api/v1/reports/rep-0142").withHeader("Authorization", auth));
            assertEquals(200, singleRes.status());
            var singleData = JsonTree.asObject(JsonTree.parse(singleRes.body()));
            assertEquals("rep-0142", JsonTree.string(singleData, "id"));

            // Mark specific reports read
            var markReq = ReadReportsRequest.of(List.of("rep-0142", "rep-0139")).toJson();
            var markRes = client.send(HttpRequest.json("POST", "/api/v1/reports/read", markReq)
                    .withHeader("Authorization", auth));
            assertEquals(200, markRes.status());
            var markResp = ReadReportsResponse.fromJson(markRes.bodyText());
            assertEquals(2, markResp.markedCount());
        }
    }
}
