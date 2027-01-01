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
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * A plan's pull request in a printed verb ({@code 19-actions.adoc}): its number is a terminal
 * hyperlink (OSC 8) where the terminal takes escape sequences, and the plain number elsewhere.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("The pull request number of a printed verb")
class PullRequestLinkTest {

    private static final String OSC_8 = "\u001b]8;;";
    private static final String ST = "\u001b\\";

    @TempDir
    Path home;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private int number;
    private String url;
    private final Map<String, String> documents = new ConcurrentHashMap<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        number = Generators.integers(1, 9_999).next();
        url = "https://github.com/" + Generators.letterStrings(4, 12).next() + "/pull/" + number;
        serveEpic(url);
        fixture.start((request, response) -> {
            var document = documents.get(request.target());
            if (document != null) {
                response.json(200, document);
            } else {
                response.send(404, null, "");
            }
        });
    }

    private void serveEpic(String address) {
        var epic = """
                            {"epic_id":"relay-hardening","project_id":"pm-mcp-clients",
                             "display_name":"pm-mcp-clients","state":"running","auto_start":true,
                             "overlap_max_files":0,"scope":1,"running":0,
                             "workstreams":[{"id":"WS-1","name":"Reconnect","open":true,"rows":[
                               {"plan_id":"relay-reconnect-backoff","title":"relay-reconnect-backoff",
                                "status":"shipped","pull_request_number":%d,"pull_request_url":"%s"}]}],
                             "sources":[],"landings":1,
                             "findings":{"new":0,"open":0,"kept":0},"watches":{"new":0,"open":0,"kept":0},
                             "tokens":{"total":{"total":0,"input":0,"output":0,"measured":false,"floor":false,
                                               "measured_tasks":0,"not_measured_tasks":0},
                                       "own":{"total":0,"input":0,"output":0,"measured":false,"floor":false,
                                              "measured_tasks":0,"not_measured_tasks":0},"plans":[]},
                             "events":[]}
                            """.formatted(number, address);
        documents.put("/api/v1/epics/relay-hardening", epic);
    }

    /** Serves what the verb reads, with the pull request of this test, and gives the line to run. */
    private String[] serveFor(String verb) {
        var plan = "pln-" + Generators.letterStrings(4, 8).next();
        var project = "prj-" + Generators.letterStrings(4, 8).next();
        var now = Instant.parse("2026-11-14T12:00:00Z");
        return switch (verb) {
            case "status" -> {
                var summary = new ProjectSummary(project, project, 1, 0, 0, null, false, now, null, false);
                var row = new ActivePlanSummary(plan, Generators.letterStrings(6, 12).next(), "execute", "running",
                                    null, now, now, 1, 2, null, null, number, url, null, null, null, null, null, null, null,
                                    null, false);
                documents.put("/api/v1/projects", new ProjectOverviewResponse(List.of(summary)).toJson());
                documents.put("/api/v1/projects/" + project,
                                    new ProjectDetailResponse(project, project, List.of(row), List.of(), List.of(), null)
                                                        .toJson());
                documents.put("/api/v1/status", "{\"version\":\"0.1.0\",\"workers_count\":1}");
                yield new String[]{"status"};
            }
            case "status --ended" -> {
                documents.put("/api/v1/projects/" + project + "/ended?page=1", """
                                    {"project_id":"%s","page":1,"total_pages":1,"has_older":false,"has_newer":false,
                                     "items":[{"id":"%s","kind":"plan","title":"%s","outcome":"merged",
                                               "ended_at":"2026-11-13T10:00:00Z","pull_request_number":%d,
                                               "pull_request_url":"%s"}]}
                                    """.formatted(project, plan, Generators.letterStrings(6, 12).next(), number, url));
                yield new String[]{"status", "--ended", "--project", project};
            }
            case "plan" -> {
                documents.put("/api/v1/plans/" + plan + "/process", """
                                    {"plan_id":"%s","current_phase":"execute","phase_state":"running",
                                     "pull_request_number":%d,"pull_request_url":"%s","nodes":[]}
                                    """.formatted(plan, number, url));
                yield new String[]{"plan", plan, "--print"};
            }
            default -> {
                documents.put("/api/v1/plans/" + plan + "/completion", """
                                    {"plan_id":"%s","outcome":"merged","pull_request_number":%d,"pull_request_url":"%s",
                                     "deliverables":[],"own_calls":[]}
                                    """.formatted(plan, number, url));
                yield new String[]{"plan", "report", plan};
            }
        };
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private int epic(String term, String language, boolean terminal) {
        return run(term, language, terminal, "epic", "relay-hardening");
    }

    private int run(String term, String language, boolean terminal, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("TERM", term);
        environment.put("LANG", language);
        var context = new OperatorContext(environment, home, terminal);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"status", "status --ended", "plan", "plan report"})
    @DisplayName("is a hyperlink in status, status --ended, plan <id> and plan report (CR2-043)")
    void isAHyperlinkInEveryVerb(String verb) {
        var line = serveFor(verb);

        var exit = run("xterm-256color", "en_US.UTF-8", true, line);

        var opened = OSC_8 + url + ST;
        var closed = number + OSC_8 + ST;
        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertTrue(out.toString().contains(opened + closed)
                                                || out.toString().contains(opened + "#" + closed), out.toString())
        );
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"file:///Users/x/.ssh/id_rsa", "ssh://host.example/pull/1", "https:///pull/1",
                        "https://host.example/a b/pull/1", "/pull/1"})
    @DisplayName("is the plain number where the served address is no http or https address without a blank (R3-M2)")
    void isPlainForAnAddressThatIsNoWebAddress(String address) {
        serveEpic(address);

        var exit = epic("xterm-256color", "en_US.UTF-8", true);

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertTrue(out.toString().contains("#" + number), out.toString()),
                            () -> assertFalse(out.toString().contains(OSC_8), out.toString())
        );
    }

    @Test
    @DisplayName("is a hyperlink on a terminal that takes escape sequences")
    void isAHyperlinkOnATerminal() {
        var exit = epic("xterm-256color", "en_US.UTF-8", true);

        var link = OSC_8 + url + ST + "#" + number + OSC_8 + ST;
        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals(2, ConsoleSession.count(out.toString(), link),
                                                "the plan's row and its landing: " + out)
        );
    }

    @ParameterizedTest(name = "TERM={0} LANG={1} terminal={2}")
    @CsvSource({"dumb, en_US.UTF-8, true", "xterm-256color, C, true", "xterm-256color, en_US.UTF-8, false"})
    @DisplayName("is the plain number on a dumb terminal, in ASCII and in a pipe")
    void isPlainElsewhere(String term, String language, boolean terminal) {
        var exit = epic(term, language, terminal);

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertTrue(out.toString().contains("#" + number), out.toString()),
                            () -> assertFalse(out.toString().contains(OSC_8), out.toString())
        );
    }
}
