/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CopyOnWriteArrayList;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("reports D4 findings: open guard, already read, and the sent time")
class ReportsD4Test {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final CopyOnWriteArrayList<String> requests = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int execute(String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private int executeAt(Clock clock, String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()), null, null, clock);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private void stubReport(String body, String readResponse) throws IOException {
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && request.target().startsWith("/api/v1/reports/")) {
                response.send(200, null, body);
            } else if ("POST".equals(request.method()) && request.target().endsWith("/read")) {
                response.json(200, readResponse);
            } else if ("GET".equals(request.method()) && "/api/v1/reports".equals(request.target())) {
                response.json(200, "{\"items\":[],\"unread_count\":0,\"has_older\":false,\"older_count\":0}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("reports open on a report without a detail prints a catalogue text, not the raw body (TE-211)")
    void openWithoutDetailPrintsCatalogueText() throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\"}", "{\"marked_count\":1}");

        int code = execute("reports", "open", "rep-1");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("rep-1"), text),
                            () -> assertFalse(text.contains("\"kind\""), text));
    }

    @Test
    @DisplayName("reports open on an unreadable body prints a catalogue text, not the raw body (TE-211)")
    void openUnreadableBodyPrintsCatalogueText() throws Exception {
        stubReport("<html>boom</html>", "{\"marked_count\":1}");

        int code = execute("reports", "open", "rep-1");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("rep-1"), text),
                            () -> assertFalse(text.contains("boom"), text));
    }

    @Test
    @DisplayName("reports open refuses an operator act in the detail and sends no read (TE-212)")
    void openRefusesOperatorAct() throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\",\"detail\":\"plan cancel fix-relay\"}",
                            "{\"marked_count\":1}");

        int code = execute("reports", "open", "rep-1");
        var text = TestText.plain(out.toString() + err.toString());

        assertAll(
                            () -> assertEquals(1, code, text),
                            () -> assertTrue(text.contains("cancel"), text),
                            () -> assertTrue(requests.stream().noneMatch(r -> r.contains("/read")), requests.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"plan fix-relay", "epic relay-hardening", "status"})
    @DisplayName("reports open runs allow-listed read details and marks the report read (TE-212)")
    void openRunsReadDetails(String detail) throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\",\"detail\":\"" + detail + "\"}",
                            "{\"marked_count\":1}");

        execute("reports", "open", "rep-1");

        assertAll(
                            () -> assertTrue(requests.contains("POST /api/v1/reports/rep-1/read"), requests.toString()),
                            () -> assertTrue(requests.stream().anyMatch(r -> r.startsWith("GET ")
                                                && !r.contains("/reports/")), requests.toString()));
    }

    @Test
    @DisplayName("reports open runs reports with its project option (TE-212)")
    void openRunsReportsWithProjectOption() throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\","
                            + "\"detail\":\"reports --project my-project\"}", "{\"marked_count\":1}");

        execute("reports", "open", "rep-1");

        assertTrue(requests.stream().anyMatch(r -> r.startsWith("GET /api/v1/reports?project=my-project")),
                            requests.toString());
    }

    @Test
    @DisplayName("reports open runs the project view detail and marks the report read (TE-212)")
    void openRunsProjectsDetail() throws Exception {
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && request.target().startsWith("/api/v1/reports/")) {
                response.send(200, null, "{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\","
                                    + "\"detail\":\"projects --filter pm-mcp-core\"}");
            } else if ("POST".equals(request.method()) && request.target().endsWith("/read")) {
                response.json(200, "{\"marked_count\":1}");
            } else if ("GET".equals(request.method()) && "/api/v1/projects".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "open", "rep-1");
        var text = TestText.plain(out.toString() + err.toString());

        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(requests.contains("POST /api/v1/reports/rep-1/read"), requests.toString()),
                            () -> assertTrue(requests.contains("GET /api/v1/projects"), requests.toString()));
    }

    @Test
    @DisplayName("reports open refuses an option value that looks like a read subcommand (TE-212)")
    void openRefusesOptionValueLookalike() throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\","
                            + "\"detail\":\"plan --task report cancel fix-relay\"}", "{\"marked_count\":1}");

        int code = execute("reports", "open", "rep-1");
        var text = TestText.plain(out.toString() + err.toString());

        assertAll(
                            () -> assertEquals(1, code, text),
                            () -> assertTrue(text.contains("plan") || text.contains("cancel"), text),
                            () -> assertTrue(requests.stream().noneMatch(r -> r.contains("/read")), requests.toString()));
    }

    @Test
    @DisplayName("reports open refuses an operator act under the reports verb (TE-212)")
    void openRefusesReportsAct() throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\","
                            + "\"detail\":\"reports read rep-2\"}", "{\"marked_count\":1}");

        int code = execute("reports", "open", "rep-1");
        var text = TestText.plain(out.toString() + err.toString());

        assertAll(
                            () -> assertEquals(1, code, text),
                            () -> assertTrue(text.contains("read"), text),
                            () -> assertTrue(requests.stream().noneMatch(r -> r.contains("/read")), requests.toString()));
    }

    @Test
    @DisplayName("reports open runs plan report when the plan id spells an operator act (TE-212)")
    void openRunsPlanReportForPlanNamedLikeAct() throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\","
                            + "\"detail\":\"plan report cancel\"}", "{\"marked_count\":1}");

        execute("reports", "open", "rep-1");

        assertAll(
                            () -> assertTrue(requests.contains("POST /api/v1/reports/rep-1/read"), requests.toString()),
                            () -> assertTrue(requests.contains("GET /api/v1/plans/cancel/completion"),
                                                requests.toString()));
    }

    @Test
    @DisplayName("reports open refuses a detail carrying --yes and sends no read (TE-212)")
    void openRefusesYes() throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\",\"detail\":\"plan fix-relay --yes\"}",
                            "{\"marked_count\":1}");

        int code = execute("reports", "open", "rep-1");
        var text = TestText.plain(out.toString() + err.toString());

        assertAll(
                            () -> assertEquals(1, code, text),
                            () -> assertTrue(text.contains("--yes"), text),
                            () -> assertTrue(requests.stream().noneMatch(r -> r.contains("/read")), requests.toString()));
    }

    @Test
    @DisplayName("reports open runs an allow-listed read verb and marks the report read (TE-212)")
    void openRunsAllowedReadVerb() throws Exception {
        stubReport("{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\",\"detail\":\"reports\"}",
                            "{\"marked_count\":1}");

        int code = execute("reports", "open", "rep-1");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(requests.stream().anyMatch(r -> r.contains("/read")), requests.toString()),
                            () -> assertTrue(requests.stream().anyMatch("GET /api/v1/reports"::equals),
                                                requests.toString()));
    }

    @Test
    @DisplayName("reports read prints that the report was already read (TE-214)")
    void readPrintsAlreadyRead() throws Exception {
        stubReport("{}", "{\"count\":0,\"marked_count\":0,\"status\":\"already_read\"}");

        int code = execute("reports", "read", "rep-1");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("rep-1 was already read."), text));
    }

    @Test
    @DisplayName("printed reports show the sent time as a clock time, not the created age (TE-225)")
    void printedReportsShowSentAsClockTime() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {"items":[{"id":"rep-1","from":{"project_id":"pm-mcp-clients"},
                                      "kind":"plan.ended","subject":"ended: merged","subject_params":{"plan":"p","outcome":"merged"},
                                      "created_at":"2026-08-03T10:00:00Z","sent_at":"2026-08-03T10:05:00Z"}],
                                     "unread_count":1,"has_older":false,"older_count":0}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
        var clock = Clock.fixed(Instant.parse("2026-10-01T12:00:00Z"), ZoneOffset.UTC);

        int code = executeAt(clock, "reports");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("sent 10:05"), text),
                            () -> assertFalse(text.contains("sent 59 d ago"), text),
                            () -> assertFalse(text.contains("sent last month"), text),
                            () -> assertTrue(text.contains("last month"), text));
    }
}
