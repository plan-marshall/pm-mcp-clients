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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine.Command;

@DisplayName("ReportsCommand")
@EnableGeneratorController
class ReportsCommandTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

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

    private int executeWithLocale(String locale, String... args) {
        var clientEnv = new ClientEnvironment(locale, false, List.of(), Map.of());
        var context = new OperatorContext(fixture.environment(), tempDir, true, clientEnv, null, null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private int executeWithLocaleAndClock(String locale, Clock clock, String... args) {
        var clientEnv = new ClientEnvironment(locale, false, List.of(), Map.of());
        var context = new OperatorContext(fixture.environment(), tempDir, true, clientEnv, null, null, clock);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @Test
    @DisplayName("reports render their subjects and ages from the catalogue in both languages")
    void reportsSubjectsAndAgesAreCatalogueTexts() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "reports": [
                                        {
                                          "id": "rep-0142",
                                          "from": "pm-mcp-clients > relay-hardening > fix-relay",
                                          "kind": "plan.ended",
                                          "subject": "ended: merged (#214)",
                                          "subject_params": {"plan": "fix-relay", "outcome": "merged (#214)"},
                                          "created_at": "2026-10-16T09:20:00Z",
                                          "sent_at": "2026-10-16T09:50:00Z"
                                        },
                                        {
                                          "id": "rep-0131",
                                          "from": "pm-mcp-core",
                                          "kind": "project.onboarded",
                                          "subject": "pm-mcp-core is onboarded",
                                          "subject_params": {"project": "pm-mcp-core"},
                                          "created_at": "2026-10-15T16:40:00Z"
                                        },
                                        {
                                          "id": "rep-0139",
                                          "from": "pm-mcp-clients > docs-typo",
                                          "kind": "plan.ended",
                                          "subject": "ended: no change",
                                          "subject_params": {"plan": "docs-typo", "outcome": "no change"},
                                          "created_at": "2026-10-13T09:00:00Z"
                                        }
                                      ],
                                      "unread_count": 3,
                                      "older_count": 0,
                                      "has_older": false
                                    }
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
        var clock = Clock.fixed(Instant.parse("2026-10-16T10:00:00Z"), ZoneId.of("Europe/Berlin"));

        var germanCode = executeWithLocaleAndClock("de", clock, "reports");
        var german = out.toString();
        assertAll(
                            () -> assertEquals(0, germanCode, err.toString()),
                            () -> assertTrue(german.contains("ist beendet: zusammengef\u00fchrt (#214)"), german),
                            () -> assertTrue(german.contains("heute 11:20"), german),
                            () -> assertTrue(german.contains("gesendet 11:50"), german),
                            () -> assertTrue(german.contains("gestern 18:40"), german),
                            () -> assertTrue(german.contains("vor 3 T"), german),
                            () -> assertTrue(german.contains("pm-mcp-core ist eingerichtet"), german),
                            () -> assertTrue(german.contains("ist beendet: ohne \u00c4nderung"), german),
                            () -> assertFalse(german.contains("d ago"), german),
                            () -> assertFalse(german.contains("ended:"), german));

        out = new StringWriter();
        err = new StringWriter();
        var englishCode = executeWithLocaleAndClock("en", clock, "reports");
        var english = out.toString();
        assertAll(
                            () -> assertEquals(0, englishCode, err.toString()),
                            () -> assertTrue(english.contains("ended: merged (#214)"), english),
                            () -> assertTrue(english.contains("today 11:20"), english),
                            () -> assertTrue(english.contains("sent 11:50"), english),
                            () -> assertTrue(english.contains("yesterday 18:40"), english),
                            () -> assertTrue(english.contains("3 d ago"), english),
                            () -> assertTrue(english.contains("pm-mcp-core is onboarded"), english),
                            () -> assertTrue(english.contains("ended: no change"), english));
    }

    @Test
    @DisplayName("reports in German names this machine, the project and the later sending in German")
    void reportsListInGerman() throws Exception {
        var systemId = "rep-" + Generators.integers(1000, 4999).next();
        var projectId = "rep-" + Generators.integers(5000, 9999).next();
        var project = Generators.letterStrings(6, 12).next().toLowerCase();
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "items": [
                                        {"id":"%s","from":{"project_id":"system"},"subject":"cleanup",
                                         "created_at":"2020-03-02T10:00:00Z","sent_at":"2020-03-02T12:00:00Z"},
                                        {"id":"%s","from":{"project_id":"%s"},"subject":"onboarded",
                                         "created_at":"2020-03-02T10:00:00Z"}
                                      ],
                                      "unread_count": 2
                                    }
                                    """.formatted(systemId, projectId, project));
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithLocale("de", "reports");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(output.contains("Diese Maschine"), output),
                            () -> assertTrue(output.contains("gesendet "), output),
                            () -> assertTrue(output.contains("Projekt"), output),
                            () -> assertFalse(output.contains("This machine"), output),
                            () -> assertFalse(output.contains(" sent "), output));
    }

    @Test
    @DisplayName("reports lists unread reports")
    void reportsList() throws Exception {
        var reportId = "rep-" + Generators.integers(1000, 9999).next();
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    [
                                      {"id":"%s","subject":"fix-relay","summary":"Ended: merged (#214)"}
                                    ]
                                    """.formatted(reportId));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("Reports · 1 unread")),
                            () -> assertTrue(output.contains(reportId)),
                            () -> assertTrue(output.contains("fix-relay"))
        );
    }

    @Test
    @DisplayName("reports reports nothing new when unread list is empty")
    void reportsEmpty() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports");
        assertEquals(0, code);
        assertTrue(out.toString().contains("Nothing new. Reports you have read are not shown any more."));
    }

    @Test
    @DisplayName("reports queries with project and older options")
    void reportsFilteredAndOlder() throws Exception {
        var server = fixture.start((request, response) -> {
            if (request.target().contains("/api/v1/reports")) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "--project", "my-project", "--older");
        assertEquals(0, code);
        var req = server.awaitRequest(Duration.ofSeconds(1));
        assertTrue(req.target().contains("project=my-project"));
        assertTrue(req.target().contains("older=true"));
    }

    @Test
    @DisplayName("reports read --all reads the list first, marks the ids it read, and says nothing about older pages when there are none")
    void reportsReadAll() throws Exception {
        var firstId = "rep-" + Generators.integers(1000, 9999).next();
        var secondId = "rep-" + Generators.integers(1000, 9999).next();
        var thirdId = "rep-" + Generators.integers(1000, 9999).next();
        var unreadCount = Generators.integers(3, 9).next();
        var markedCount = Generators.integers(1, 9).next();
        var server = fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "items": [
                                        {"id":"%s","subject":"fix-relay"},
                                        {"id":"%s","subject":"docs-typo"},
                                        {"id":"%s","subject":"Onboarded"}
                                      ],
                                      "unread_count": %d,
                                      "has_older": false,
                                      "older_count": 0
                                    }
                                    """.formatted(firstId, secondId, thirdId, unreadCount));
            } else if ("/api/v1/reports/read".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"count\":" + markedCount + "}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "read", "--all");

        var requests = server.requests();
        var output = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertEquals(2, requests.size(), "one list read and one ids write"),
                            () -> assertEquals("GET", requests.get(0).method()),
                            () -> assertEquals("/api/v1/reports", requests.get(0).target()),
                            () -> assertEquals("POST", requests.get(1).method()),
                            () -> assertEquals("/api/v1/reports/read", requests.get(1).target()),
                            () -> assertTrue(requests.get(0).receivedNanos() <= requests.get(1).receivedNanos(),
                                                "the list read precedes the ids write"),
                            () -> assertTrue(requests.get(1).bodyText().contains(
                                                                    "\"report_ids\":[\"" + firstId + "\",\"" + secondId + "\",\"" + thirdId + "\"]"),
                                                requests.get(1).bodyText()),
                            () -> assertFalse(requests.get(1).bodyText().contains("\"all\""),
                                                requests.get(1).bodyText()),
                            () -> assertTrue(output.contains("✓ " + markedCount + " report"), output),
                            () -> assertFalse(output.contains("older unread reports remain"),
                                                "a list with no second page prints no older-page hint: " + out)
        );
    }

    @Test
    @DisplayName("reports read --all says that older unread reports remain when the list has a second page")
    void reportsReadAllWithOlderPage() throws Exception {
        var firstId = "rep-" + Generators.integers(1000, 4999).next();
        var secondId = "rep-" + Generators.integers(5000, 9999).next();
        var markedCount = Generators.integers(2, 9).next();
        var olderCount = Generators.integers(2, 9).next();
        var unreadCount = markedCount + olderCount;
        var server = fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "items": [
                                        {"id":"%s","subject":"fix-relay"},
                                        {"id":"%s","subject":"docs-typo"}
                                      ],
                                      "unread_count": %d,
                                      "has_older": true,
                                      "older_count": %d
                                    }
                                    """.formatted(firstId, secondId, unreadCount, olderCount));
            } else if ("/api/v1/reports/read".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"count\":" + markedCount + "}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "read", "--all");

        var output = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertEquals(2, server.requests().size(), "one list read and one ids write"),
                            () -> assertTrue(output.contains("✓ " + markedCount + " reports marked read."), output),
                            () -> assertTrue(output.contains(
                                                                    olderCount + " older unread reports remain. Run reports to see the unread list."),
                                                output)
        );
    }

    @Test
    @DisplayName("reports read --all prints the older-reports notice in the client's language")
    void reportsReadAllWithOlderPageInGerman() throws Exception {
        var firstId = "rep-" + Generators.integers(1000, 4999).next();
        var secondId = "rep-" + Generators.integers(5000, 9999).next();
        var markedCount = Generators.integers(2, 9).next();
        var olderCount = Generators.integers(2, 9).next();
        var unreadCount = markedCount + olderCount;
        var server = fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "items": [
                                        {"id":"%s","subject":"fix-relay"},
                                        {"id":"%s","subject":"docs-typo"}
                                      ],
                                      "unread_count": %d,
                                      "has_older": true,
                                      "older_count": %d
                                    }
                                    """.formatted(firstId, secondId, unreadCount, olderCount));
            } else if ("/api/v1/reports/read".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"count\":" + markedCount + "}");
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de_DE.UTF-8");
        var context = new OperatorContext(environment, tempDir, true);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                            "reports", "read", "--all");

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertEquals(2, server.requests().size(), "one list read and one ids write"),
                            () -> assertTrue(out.toString().contains(
                                                                    olderCount + " ältere ungelesene Berichte bleiben."
                                                                                        + " Führe reports aus, um die ungelesene Liste zu sehen."),
                                                out.toString())
        );
    }

    @Test
    @DisplayName("reports read --all prints nothing read and sends no read on an empty unread list")
    void reportsReadAllWithoutUnreadReports() throws Exception {
        var server = fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "{\"items\":[],\"unread_count\":0,\"has_older\":false,\"older_count\":0}");
            } else {
                response.send(500, null, "");
            }
        });

        int code = execute("reports", "read", "--all");

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(out.toString().contains("0 reports marked read.")),
                            () -> assertEquals(1, server.requests().size(), "only the list read may be sent"),
                            () -> assertEquals("/api/v1/reports", server.requests().getFirst().target())
        );
    }

    @Test
    @DisplayName("reports read without IDs or --all is a usage error on stderr and returns 2")
    void reportsReadNoIds() {
        int code = execute("reports", "read");
        assertEquals(2, code);
        assertTrue(TestText.plain(err.toString()).contains("✗ Give the report ids, or --all."), err.toString());
        assertFalse(out.toString().contains("Give the report ids"), out.toString());
    }

    @Test
    @DisplayName("reports read with specific IDs marks them read")
    void reportsReadSpecificIds() throws Exception {
        var presentId = "rep-" + Generators.integers(1000, 4999).next();
        var missingId = "rep-" + Generators.integers(5000, 9999).next();
        fixture.start((request, response) -> {
            if (("/api/v1/reports/" + presentId + "/read").equals(request.target())) {
                response.send(200, null, "");
            } else if (("/api/v1/reports/" + missingId + "/read").equals(request.target())) {
                response.send(404, null, "");
            } else {
                response.send(500, null, "");
            }
        });

        int code = execute("reports", "read", presentId, missingId);
        var refused = missingId + " is no report of this machine; pm-operator reports lists the unread ones.";
        assertEquals(1, code, "a refused id makes the verb exit 1");
        assertTrue(err.toString().contains(refused), err.toString());
        assertFalse(out.toString().contains(refused), out.toString());
        assertTrue(TestText.plain(out.toString()).contains("✓ 1 report marked read."), out.toString());
    }

    @Test
    @DisplayName("reports read prints no success line when every id is refused, and exits 1")
    void reportsReadAllRefusedPrintsNoSuccessLine() throws Exception {
        var firstId = "rep-" + Generators.integers(1000, 4999).next();
        var secondId = "rep-" + Generators.integers(5000, 9999).next();
        fixture.start((request, response) -> response.send(404, null, ""));

        int code = execute("reports", "read", firstId, secondId);

        assertAll(
                            () -> assertEquals(1, code, err.toString()),
                            () -> assertFalse(out.toString().contains("marked read"), out.toString()),
                            () -> assertEquals(2, err.toString().lines()
                                                .filter(line -> line.contains("is no report of this machine"))
                                                .count(), err.toString()));
    }

    @Test
    @DisplayName("reports read in German names an unknown id in German on stderr and exits 1")
    void reportsReadUnknownIdInGerman() throws Exception {
        var id = "rep-" + Generators.integers(1000, 9999).next();
        fixture.start((request, response) -> response.send(404, null, ""));

        int code = executeWithLocale("de", "reports", "read", id);

        var refused = id + " ist kein Bericht dieser Maschine; pm-operator reports listet die ungelesenen.";
        assertAll(
                            () -> assertEquals(1, code, err.toString()),
                            () -> assertTrue(err.toString().contains(refused), err.toString()),
                            () -> assertFalse(out.toString().contains(refused), out.toString()));
    }

    /** @return each refusal status, once with the refused id first and once with it last */
    static Stream<Arguments> refusalOrders() {
        return Stream.of(403, 409, 500)
                            .flatMap(status -> Stream.of(Arguments.of(status, true), Arguments.of(status, false)));
    }

    @ParameterizedTest(name = "a {0} on one id, refused id first: {1}")
    @MethodSource("refusalOrders")
    @DisplayName("reports read names a refusal other than 404 with its cause on stderr, marks the others and exits 1")
    void reportsReadOtherRefusal(int status, boolean refusedFirst) throws Exception {
        var markedId = "rep-" + Generators.integers(1000, 4999).next();
        var refusedId = "rep-" + Generators.integers(5000, 9999).next();
        var cause = Generators.letterStrings(8, 16).next();
        var markPath = "/api/v1/reports/" + markedId + "/read";
        var refusedPath = "/api/v1/reports/" + refusedId + "/read";
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if (markPath.equals(request.target())) {
                response.send(200, null, "");
            } else if (refusedPath.equals(request.target())) {
                response.json(status, "{\"error\":\"report_locked\",\"message\":\"%s\"}".formatted(cause));
            } else {
                response.send(404, null, "");
            }
        });

        int code = refusedFirst
                            ? execute("reports", "read", refusedId, markedId)
                            : execute("reports", "read", markedId, refusedId);

        // the recovery is proven only if each POST is sent in the order the ids were named
        var expectedPosts = refusedFirst
                            ? List.of("POST " + refusedPath, "POST " + markPath)
                            : List.of("POST " + markPath, "POST " + refusedPath);
        var posts = requests.stream().filter(request -> request.startsWith("POST ")).toList();
        var error = TestText.plain(err.toString());
        var output = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(1, code, err.toString()),
                            () -> assertTrue(requests.contains("POST " + markPath), requests.toString()),
                            () -> assertTrue(requests.contains("POST " + refusedPath), requests.toString()),
                            () -> assertEquals(expectedPosts, posts, requests.toString()),
                            () -> assertTrue(error.contains("✗ "), err.toString()),
                            () -> assertTrue(error.contains(cause), err.toString()),
                            () -> assertFalse(output.contains(cause), out.toString()),
                            () -> assertTrue(output.contains("✓ 1 report marked read."), out.toString()));
    }

    @Test
    @DisplayName("reports open prints report detail and marks read")
    void reportsOpen() throws Exception {
        var reportId = "rep-" + Generators.integers(1000, 9999).next();
        fixture.start((request, response) -> {
            if (("/api/v1/reports/" + reportId).equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "Report Detail: " + reportId + " fix-relay merged");
            } else if (("/api/v1/reports/" + reportId + "/read").equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "open", reportId);
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(out.toString().contains("Report " + reportId
                                                + " has a detail this client cannot read.")),
                            () -> assertFalse(out.toString().contains("Report Detail:"))
        );
    }

    @Test
    @DisplayName("reports open shows the project a report's detail names, and marks the report read")
    void reportsOpenShowsTheProject() throws Exception {
        var reportId = "rep-" + Generators.integers(1000, 9999).next();
        var project = Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if (request.target().endsWith("/projects/" + project)) {
                response.json(200, "{\"project_id\":\"%s\",\"display_name\":\"%s\"}".formatted(project, project));
            } else {
                response.json(200, "{\"id\":\"%s\",\"detail\":\"/api/v1/projects/%s\"}".formatted(reportId, project));
            }
        });

        int code = execute("reports", "open", reportId);

        assertAll(
                            () -> assertEquals(0, code, out + err.toString()),
                            () -> assertTrue(out.toString().contains(project), out.toString()),
                            () -> assertEquals(List.of("GET /api/v1/reports/" + reportId,
                                                "GET /api/v1/projects/" + project,
                                                "POST /api/v1/reports/" + reportId + "/read"), requests));
    }

    @Test
    @DisplayName("reports open leaves a report unread whose detail the runtime refuses to show")
    void reportsOpenLeavesUnreadWhatTheRuntimeRefuses() throws Exception {
        var reportId = "rep-" + Generators.integers(1000, 9999).next();
        var plan = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var task = "TASK-" + Generators.integers(1, 999).next();
        var detail = "/api/v1/plans/" + plan + "/tasks/" + task + "/activity";
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if (("/api/v1/reports/" + reportId).equals(request.target())) {
                response.json(200, "{\"id\":\"%s\",\"detail\":\"%s\"}".formatted(reportId, detail));
            } else if (request.target().startsWith("/api/v1/reports/")) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.json(404, "{\"error\":\"not_found\"}");
            }
        });

        int code = execute("reports", "open", reportId);

        assertAll(
                            () -> assertEquals(1, code, out + err.toString()),
                            () -> assertFalse(err.toString().isBlank(), "the refusal of the detail is said: " + out),
                            () -> assertFalse(requests.contains("POST /api/v1/reports/" + reportId + "/read"),
                                                "what was not shown stays unread: " + requests));
    }

    /** The acts {@code project} has a command for, by the command's name. */
    private static Stream<String> projectActs() {
        return Stream.of(ProjectCommand.class.getAnnotation(Command.class).subcommands())
                            .map(command -> command.getAnnotation(Command.class).name());
    }

    @ParameterizedTest(name = "project {0}")
    @MethodSource("projectActs")
    @DisplayName("reports open runs no act of a project, whatever id the detail names")
    void reportsOpenRunsNoActOfAProject(String act) throws Exception {
        var reportId = "rep-" + Generators.integers(1000, 9999).next();
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.json(200, "{\"id\":\"%s\",\"detail\":\"/api/v1/projects/%s\"}".formatted(reportId, act));
        });

        int code = execute("reports", "open", reportId);

        assertAll(
                            () -> assertEquals(1, code, out + err.toString()),
                            () -> assertEquals(List.of("GET /api/v1/reports/" + reportId), requests));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"status", "plan report fix-relay", "plans/fix-relay/completion"})
    @DisplayName("reports open runs no detail that is no local-API path, and leaves the report unread")
    void reportsOpenRunsNoDetailThatIsNoPath(String detail) throws Exception {
        var reportId = "rep-" + Generators.integers(1000, 9999).next();
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.json(200, "{\"id\":\"%s\",\"detail\":\"%s\"}".formatted(reportId, detail));
        });

        int code = execute("reports", "open", reportId);

        assertAll(
                            () -> assertEquals(1, code, out + err.toString()),
                            () -> assertEquals("\u2717 Report " + reportId + " names " + detail
                                                + ", which reports open does not run.", err.toString().trim()),
                            () -> assertEquals(List.of("GET /api/v1/reports/" + reportId), requests));
    }

    @Test
    @DisplayName("report detail API paths map to their read verbs and other API paths stay refused (TE-212)")
    void reportDetailApiPathsMapAndRefuseOthers() {
        assertAll(
                            () -> assertEquals(List.of("plan", "report", "fix-relay"),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/plans/fix-relay/completion")),
                            () -> assertEquals(List.of("plan", "p-relay"),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/plans/p-relay")),
                            () -> assertEquals(List.of("epic", "e-1"),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/epics/e-1")),
                            () -> assertEquals(List.of("project", "pm-mcp-clients"),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/projects/pm-mcp-clients")),
                            () -> assertEquals(List.of("/api/v1/system/cleanup"),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/system/cleanup")),
                            () -> assertEquals(List.of("plan", "fix-relay"),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/plans/fix-relay/")),
                            () -> assertEquals(List.of("plan", "report", "fix-relay"),
                                                ReportsCommand.OpenCommand.detailArgs(
                                                                    "/api/v1/plans/fix-relay/completion?view=1")),
                            () -> assertEquals(List.of(), ReportsCommand.OpenCommand.detailArgs("status")));
    }

    @Test
    @DisplayName("a report is one row with its time, and names its plan once (CR2-048)")
    void reportNamesItsPlanOnceOnOneRow() throws Exception {
        var plan = "plan-" + Generators.letterStrings(6, 10).next();
        var epic = "epic-" + Generators.letterStrings(6, 10).next();
        var reportId = "rep-" + Generators.integers(1000, 9999).next();
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target())) {
                response.json(200, """
                                    {"reports":[{"id":"%1$s","from":"pm-mcp-clients > %3$s > %2$s","kind":"plan.started",
                                      "subject":"%2$s started by %3$s (2 of 3 at once)",
                                      "subject_params":{"plan":"%2$s","by":"epic","epic":"%3$s","running":2,"scope":3},
                                      "created_at":"2026-10-16T09:21:00Z"}],
                                     "unread_count":1,"older_count":0,"has_older":false}
                                    """.formatted(reportId, plan, epic));
            } else {
                response.send(404, null, "");
            }
        });
        var clock = Clock.fixed(Instant.parse("2026-10-16T10:00:00Z"), ZoneId.of("Europe/Berlin"));

        int code = executeWithLocaleAndClock("en", clock, "reports");
        var row = out.toString().lines().filter(line -> line.contains(reportId) && !line.contains("reports "))
                            .findFirst().orElse("");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(1, row.split(plan, -1).length - 1, "the plan is named once: " + out),
                            () -> assertTrue(row.contains("  Started by " + epic + " (2 of 3 at once)  "), out.toString()),
                            () -> assertTrue(row.endsWith("today 11:21"), "the time stands on the row: " + out));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "{\"id\":\"rep-1\",\"kind\":\"plan.ended\",\"subject\":\"s\"} | has no detail to open.",
                        "no report at all | has a detail this client cannot read."})
    @DisplayName("reports open leaves a report unread that it cannot show (CC-017)")
    void reportsOpenLeavesUnreadWhatItCannotShow(String body, String line) throws Exception {
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.json(200, body);
        });

        int code = execute("reports", "open", "rep-1");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("Report rep-1 " + line), out.toString()),
                            () -> assertEquals(List.of("GET /api/v1/reports/rep-1"), requests));
    }

    @Test
    @DisplayName("the activity of a task and a decision below a plan or an epic map to their read verbs (CC-018)")
    void reportDetailPathsOfActivityAndDecisions() {
        var plan = "plan-" + Generators.letterStrings(4, 8).next();
        var task = "TASK-" + Generators.integers(1, 999).next();
        var epic = "epic-" + Generators.letterStrings(4, 8).next();
        assertAll(
                            () -> assertEquals(List.of("plan", plan, "--activity", task),
                                                ReportsCommand.OpenCommand.detailArgs(
                                                                    "/api/v1/plans/" + plan + "/tasks/" + task + "/activity")),
                            () -> assertEquals(List.of("plan", plan),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/plans/" + plan + "/decisions/q-1")),
                            () -> assertEquals(List.of("epic", epic),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/epics/" + epic + "/decisions/q-1")),
                            () -> assertEquals(List.of("/api/v1/projects/p/decisions/q-1"),
                                                ReportsCommand.OpenCommand.detailArgs("/api/v1/projects/p/decisions/q-1")));
    }

    @Test
    @DisplayName("a refused detail is printed without control sequences, and a malformed escape is refused as a path (CC-081)")
    void reportsOpenStripsAndRefusesAMalformedDetail() throws Exception {
        var reportId = "rep-" + Generators.integers(1000, 9999).next();
        var requests = new CopyOnWriteArrayList<String>();
        var detail = new AtomicReference<>("/api/v1/system/\\u001b[31mcleanup");
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.json(200, "{\"id\":\"%s\",\"detail\":\"%s\"}".formatted(reportId, detail.get()));
        });

        int stripped = execute("reports", "open", reportId);
        var first = err.toString();
        err = new StringWriter();
        detail.set("/api/v1/plans/%zz");
        int malformed = execute("reports", "open", reportId);

        assertAll(
                            () -> assertEquals(1, stripped, first),
                            () -> assertFalse(first.contains("\u001b"), first),
                            () -> assertEquals(1, malformed, err.toString()),
                            () -> assertEquals("\u2717 Report " + reportId
                                                + " names /api/v1/plans/%zz, which reports open does not run.",
                                                err.toString().trim()),
                            () -> assertTrue(requests.stream().noneMatch(request -> request.startsWith("POST")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("reports read --all counts the ids it sent when the runtime answers 204 without a body (CC-082)")
    void reportsReadAllAcceptsNoContent() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {"reports":[{"id":"rep-1","from":"p","kind":"plan.ended","subject":"s"},
                                                {"id":"rep-2","from":"p","kind":"plan.ended","subject":"s"}],
                                     "unread_count":2,"older_count":0,"has_older":false}
                                    """);
            } else if ("/api/v1/reports/read".equals(request.target())) {
                response.send(204, null, "");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "read", "--all");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("2 reports marked read."), out.toString()));
    }

    @Test
    @DisplayName("reports open accepts a 204 mark-read answer")
    void reportsOpenAcceptsNoContentMarkRead() throws Exception {
        fixture.start((request, response) -> {
            if ("GET".equals(request.method()) && "/api/v1/reports/rep-8".equals(request.target())) {
                response.json(200, "{\"id\":\"rep-8\",\"kind\":\"plan.ended\",\"subject\":\"s\","
                                    + "\"detail\":\"/api/v1/plans/fix-relay/completion\"}");
            } else if ("POST".equals(request.method()) && "/api/v1/reports/rep-8/read".equals(request.target())) {
                response.send(204, null, "");
            } else if ("GET".equals(request.method()) && "/api/v1/plans/fix-relay/completion".equals(request.target())) {
                response.json(200, "{\"plan\":\"fix-relay\",\"outcome\":\"merged\",\"from\":\"pm-mcp-clients > fix-relay\",\"deliverables\":[]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "open", "rep-8");

        assertEquals(0, code, out + err.toString());
    }

    @Test
    @DisplayName("reports open refuses when the mark-read call fails (TE-212)")
    void reportsOpenRefusesWhenMarkReadFails() throws Exception {
        fixture.start((request, response) -> {
            if ("GET".equals(request.method()) && "/api/v1/reports/rep-9".equals(request.target())) {
                response.json(200, "{\"id\":\"rep-9\",\"kind\":\"plan.ended\",\"subject\":\"s\","
                                    + "\"detail\":\"/api/v1/plans/fix-relay/completion\"}");
            } else if ("POST".equals(request.method()) && "/api/v1/reports/rep-9/read".equals(request.target())) {
                response.json(500, "{\"error\":\"internal_fault\"}");
            } else if ("GET".equals(request.method()) && "/api/v1/plans/fix-relay/completion".equals(request.target())) {
                response.json(200, "{\"plan\":\"fix-relay\",\"outcome\":\"merged\",\"from\":\"pm-mcp-clients > fix-relay\",\"deliverables\":[]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "open", "rep-9");

        assertEquals(1, code, out + err.toString());
    }

    @Test
    @DisplayName("reports open runs the API path of the mock's wire shape and prints the completion report (TE-212)")
    void reportsOpenRunsTheMockWireShapeDetailLink() throws Exception {
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && "/api/v1/reports/rep-0142".equals(request.target())) {
                response.json(200, """
                                    {"id":"rep-0142",
                                     "from":{"project_id":"pm-mcp-clients","epic_id":"relay-hardening","plan_id":"fix-relay"},
                                     "kind":"plan.ended","subject":"ended: merged (#214)",
                                     "subject_params":{"plan":"fix-relay","outcome":"merged (#214)"},
                                     "created_at":"2026-10-16T11:25:00Z","sent_at":"2026-10-16T11:25:00Z",
                                     "detail":"/api/v1/plans/fix-relay/completion"}
                                    """);
            } else if ("POST".equals(request.method()) && "/api/v1/reports/rep-0142/read".equals(request.target())) {
                response.json(200, "{\"marked_count\":1}");
            } else if ("GET".equals(request.method()) && "/api/v1/plans/fix-relay/completion".equals(request.target())) {
                response.json(200, """
                                    {"plan":"fix-relay","outcome":"merged","outcome_description":"merged: the pull request #214 was merged into main",
                                     "pull_request":"214","ended":"today 11:20","from":"pm-mcp-clients > relay-hardening > fix-relay",
                                     "reason":"—","deliverables":[{"title":"cursor write order","state":"done"}]}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "open", "rep-0142");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("fix-relay"), text),
                            () -> assertTrue(text.contains("merged"), text),
                            () -> assertTrue(requests.contains("GET /api/v1/plans/fix-relay/completion"), requests.toString()),
                            () -> assertTrue(requests.contains("POST /api/v1/reports/rep-0142/read"), requests.toString()));
    }

    @Test
    @DisplayName("reports open on the completion report of the mock scenario fully-onboarded prints it (TE-212)")
    void reportsOpenOnFullyOnboardedCompletionReport() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var environment = new HashMap<String, String>();
            environment.put(MachinePaths.ENV_BASE, runtime.base().toString());
            var self = ProcessHandle.current();
            var start = self.info().startInstant().orElseThrow();
            Files.writeString(runtime.paths().runtimeRecord(),
                                "{\"pid\":" + self.pid() + ",\"start_instant\":\"" + start + "\"}",
                                StandardCharsets.UTF_8);
            var context = new OperatorContext(environment, tempDir, true);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                "reports", "open", "rep-0142");
            var text = TestText.plain(out.toString());

            assertAll(
                                () -> assertEquals(0, code, text + err.toString()),
                                () -> assertTrue(text.contains("fix-relay"), text),
                                () -> assertTrue(text.contains("merged"), text));
        }
    }

    @Test
    @DisplayName("reports open follows the detail the mock's own answer names as a local-API path")
    void reportsOpenFollowsTheDetailOfTheMocksAnswer() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var environment = new HashMap<String, String>();
            environment.put(MachinePaths.ENV_BASE, runtime.base().toString());
            var self = ProcessHandle.current();
            var start = self.info().startInstant().orElseThrow();
            Files.writeString(runtime.paths().runtimeRecord(),
                                "{\"pid\":" + self.pid() + ",\"start_instant\":\"" + start + "\"}",
                                StandardCharsets.UTF_8);
            var context = new OperatorContext(environment, tempDir, true);
            var answer = context.runtime(true).send(HttpRequest.get("/api/v1/reports/rep-0142")).bodyText();
            var report = JsonTree.asObject(JsonTree.parse(answer));

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                "reports", "open", "rep-0142");
            var text = TestText.plain(out.toString());

            assertAll(
                                () -> assertEquals("/api/v1/plans/fix-relay/completion", report.get("detail"), answer),
                                () -> assertEquals(0, code, text + err),
                                () -> assertTrue(text.contains("merged"), text));
        }
    }

    @Test
    @DisplayName("reports open reports not found on 404")
    void reportsOpenNotFound() throws Exception {
        var missingId = "rep-" + Generators.integers(1000, 9999).next();
        fixture.start((request, response) -> response.send(404, null, ""));

        int code = execute("reports", "open", missingId);
        assertEquals(1, code);
        var line = missingId + " is no report of this machine; pm-operator reports lists the unread ones.";
        assertTrue(err.toString().contains(line), err.toString());
        assertFalse(out.toString().contains(line), out.toString());
    }

    @Test
    @DisplayName("reports open words a 404 that carries a body by that body, never as a bare not-found")
    void reportsOpenNotFoundWithBody() throws Exception {
        var missingId = "rep-" + Generators.integers(1000, 9999).next();
        var cause = Generators.letterStrings(8, 16).next();
        fixture.start((request, response) -> response.json(404,
                            "{\"error\":\"report_expired\",\"message\":\"%s\"}".formatted(cause)));

        int code = execute("reports", "open", missingId);

        assertAll(
                            () -> assertEquals(1, code, err.toString()),
                            () -> assertTrue(err.toString().contains(cause),
                                                "the body's own cause is shown: " + err),
                            () -> assertFalse(err.toString().contains("is no report of this machine"),
                                                "a 404 with a body is not the bare not-found line: " + err));
    }

    @Test
    @DisplayName("reports read renders a 404 whose body carries a code by that body, never as a bare not-found")
    void reportsReadNotFoundWithBody() throws Exception {
        var id = "rep-" + Generators.integers(1000, 9999).next();
        var cause = Generators.letterStrings(8, 16).next();
        fixture.start((request, response) -> {
            if (request.target().endsWith("/read")) {
                response.json(404, "{\"error\":\"report_expired\",\"message\":\"%s\"}".formatted(cause));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "read", id);

        assertAll(
                            () -> assertEquals(1, code, err.toString()),
                            () -> assertTrue(err.toString().contains(cause),
                                                "the body's own cause is shown: " + err),
                            () -> assertFalse(err.toString().contains("is no report of this machine"),
                                                "a 404 with a code is not the bare not-found line: " + err),
                            () -> assertFalse(out.toString().contains("\u2713"),
                                                "nothing was marked read: " + out));
    }

    @Test
    @DisplayName("reports open prints a 404 body's message when it carries no code, never the bare not-found line")
    void reportsOpenNotFoundWithMessageOnly() throws Exception {
        var missingId = "rep-" + Generators.integers(1000, 9999).next();
        var cause = Generators.letterStrings(8, 16).next();
        fixture.start((request, response) -> response.json(404, "{\"message\":\"%s\"}".formatted(cause)));

        int code = execute("reports", "open", missingId);

        assertAll(
                            () -> assertEquals(1, code, err.toString()),
                            () -> assertTrue(err.toString().contains(cause),
                                                "the body's own message is shown: " + err),
                            () -> assertFalse(err.toString().contains("is no report of this machine"),
                                                "a 404 that names a cause is not the bare not-found line: " + err));
    }

    @Test
    @DisplayName("reports read prints a 404 body's message when it carries no code, never the bare not-found line")
    void reportsReadNotFoundWithMessageOnly() throws Exception {
        var id = "rep-" + Generators.integers(1000, 9999).next();
        var cause = Generators.letterStrings(8, 16).next();
        fixture.start((request, response) -> {
            if (request.target().endsWith("/read")) {
                response.json(404, "{\"message\":\"%s\"}".formatted(cause));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports", "read", id);

        assertAll(
                            () -> assertEquals(1, code, err.toString()),
                            () -> assertTrue(err.toString().contains(cause),
                                                "the body's own message is shown: " + err),
                            () -> assertFalse(err.toString().contains("is no report of this machine"),
                                                "a 404 that names a cause is not the bare not-found line: " + err),
                            () -> assertFalse(out.toString().contains("\u2713"),
                                                "nothing was marked read: " + out));
    }

    @Test
    @DisplayName("reports groups hierarchically by project, epic, and plan")
    void reportsHierarchicalGrouping() throws Exception {
        var firstId = "rep-" + Generators.integers(1000, 3999).next();
        var secondId = "rep-" + Generators.integers(4000, 6999).next();
        var thirdId = "rep-" + Generators.integers(7000, 9999).next();
        var unreadCount = Generators.integers(3, 9).next();
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target())) {
                response.json(200, """
                                    {
                                      "reports": [
                                        {
                                          "id": "%s",
                                          "from": "pm-mcp-clients > relay-hardening > fix-relay",
                                          "kind": "plan.ended",
                                          "subject": "Ended: merged (#214)",
                                          "body": "3 of 3 deliverables · 2 h 40 min",
                                          "detail": "/api/v1/plans/fix-relay/completion",
                                          "created": "today 11:20"
                                        },
                                        {
                                          "id": "%s",
                                          "from": "pm-mcp-clients > docs-typo",
                                          "kind": "plan.ended",
                                          "subject": "Ended: no change",
                                          "created": "today 09:02",
                                          "sent": "today 09:40"
                                        },
                                        {
                                          "id": "%s",
                                          "from": "pm-mcp-core",
                                          "kind": "project.onboarded",
                                          "subject": "Onboarded",
                                          "created": "yesterday 18:40"
                                        }
                                      ],
                                      "unread_count": %d,
                                      "oldest_unread": "yesterday 18:40",
                                      "older_count": 0
                                    }
                                    """.formatted(firstId, secondId, thirdId, unreadCount));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("reports");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("Reports · " + unreadCount + " unread")),
                            () -> assertTrue(output.contains("pm-mcp-clients")),
                            () -> assertTrue(output.contains("  relay-hardening")),
                            () -> assertTrue(output.contains(firstId)),
                            () -> assertTrue(output.contains("fix-relay")),
                            () -> assertTrue(output.contains("Ended: merged (#214)")),
                            () -> assertTrue(output.contains("reports open " + firstId)),
                            () -> assertTrue(output.contains("docs-typo")),
                            () -> assertTrue(output.contains("sent today 09:40")),
                            () -> assertTrue(output.contains("pm-mcp-core")),
                            () -> assertTrue(output.contains(thirdId)),
                            () -> assertTrue(output.contains("reports read " + firstId + " · reports read --all"))
        );
    }

    @Test
    @DisplayName("reports fails with error on 500")
    void reportsRefused() throws Exception {
        fixture.start((request, response) -> response.send(500, null, ""));

        int code = execute("reports");
        assertEquals(PmOperator.EXIT_FAILURE, code);
    }
}

