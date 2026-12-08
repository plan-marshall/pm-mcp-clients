/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.json;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.function.Function;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.PmOperator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * One schema test per listing verb: {@code status}, {@code needs}, {@code questions},
 * {@code reports}, {@code projects --list}, {@code system}, {@code epic <id>} and {@code plan <id>}
 * each print the runtime's own document on stdout and nothing beside it
 * ({@code doc/design/terminal-client/01-commands.adoc}, Machine-Readable Output; Q-26 of 2026-12-08:
 * pass-through for every verb but {@code plans --json}).
 * <p>
 * The contract is the bytes: every verb prints the body the read served, unchanged, so a document
 * that rewrote or dropped a field would fail here.
 */
@DisplayName("ListingJsonSchemaTest (--json of the listing verbs)")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
class ListingJsonSchemaTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (fixture != null) {
            fixture.close();
        }
    }

    @Test
    @DisplayName("status --json prints the runtime's status document unchanged")
    void statusDocument() throws Exception {
        var body = "{ \"status\" : \"ready\", \"version\" : \"0.9.0\", \"pid\" : 42 }";
        serve(request -> "/api/v1/status".equals(request) ? body : null);

        var run = execute("status", "--json");

        assertPassedThrough(run, body, "status --json");
    }

    @Test
    @DisplayName("status --json --project prints the project's detail unchanged")
    void statusProjectDetailDocument() throws Exception {
        var projectId = Generators.letterStrings(4, 10).next();
        var detail = "{\"project_id\":\"" + projectId + "\",\"display_name\":\"" + projectId + "\","
                            + "\"plans\":[],\"epics\":[],\"alongside_landings\":[]}";
        serve(request -> {
            if (("/api/v1/projects/" + projectId).equals(request)) {
                return detail;
            }
            if (("/api/v1/status?project=" + projectId).equals(request)) {
                return "{\"status\":\"ready\"}";
            }
            return null;
        });

        var run = execute("status", "--json", "--project", projectId);

        assertPassedThrough(run, detail, "status --json --project");
    }

    @Test
    @DisplayName("needs --json prints the runtime's needs page unchanged")
    void needsDocument() throws Exception {
        var body = "{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,"
                            + "\"total\":0,\"items\":[]}";
        serve(request -> request.startsWith("/api/v1/machine/needs-operator") ? body : null);

        var run = execute("needs", "--json");

        assertPassedThrough(run, body, "needs --json");
    }

    @Test
    @DisplayName("questions --json prints the runtime's decisions document unchanged")
    void questionsDocument() throws Exception {
        var decisionId = Generators.letterStrings(4, 10).next();
        var body = "[{\"id\":\"" + decisionId + "\",\"title\":\"choose\",\"blocks\":\"plan\"}]";
        serve(request -> "/api/v1/decisions".equals(request) ? body : null);

        var run = execute("questions", "--json");

        assertPassedThrough(run, body, "questions --json");
    }

    @Test
    @DisplayName("reports --json prints the runtime's reports page unchanged")
    void reportsDocument() throws Exception {
        var body = "{\"unread_count\":0,\"oldest_unread_time\":null,\"items\":[],\"has_older\":false,"
                            + "\"older_count\":0}";
        serve(request -> "/api/v1/reports".equals(request) ? body : null);

        var run = execute("reports", "--json");

        assertPassedThrough(run, body, "reports --json");
    }

    @Test
    @DisplayName("projects --list --json prints the runtime's explorer document unchanged")
    void projectsDocument() throws Exception {
        var projectId = Generators.letterStrings(4, 10).next();
        var body = "{\"favourites\":[],\"recent\":[],\"all_projects\":[{\"project_id\":\"" + projectId
                            + "\",\"display_name\":\"" + projectId + "\"}],\"being_added\":[]}";
        serve(request -> "/api/v1/projects".equals(request) ? body : null);

        var run = execute("projects", "--list", "--json");

        assertPassedThrough(run, body, "projects --list --json");
    }

    @Test
    @DisplayName("system --json prints the runtime's snapshot document unchanged")
    void systemDocument() throws Exception {
        var body = "{\"status\":\"ready\",\"version\":\"0.9.1\"}";
        serve(request -> request.startsWith("/api/v1/system") ? body : null);

        var run = execute("system", "--json");

        assertPassedThrough(run, body, "system --json");
    }

    @Test
    @DisplayName("epic <id> --json prints the runtime's epic document unchanged")
    void epicDocument() throws Exception {
        var epicId = Generators.letterStrings(4, 10).next();
        var body = "{\"epic_id\":\"" + epicId + "\",\"state\":\"running\",\"workstreams\":[]}";
        serve(request -> ("/api/v1/epics/" + epicId).equals(request) ? body : null);

        var run = execute("epic", epicId, "--json");

        assertPassedThrough(run, body, "epic <id> --json");
    }

    @Test
    @DisplayName("plan <id> --json prints the runtime's process document unchanged")
    void planDocument() throws Exception {
        var planId = Generators.letterStrings(4, 10).next();
        var body = "{\"plan_id\":\"" + planId + "\",\"nodes\":[]}";
        serve(request -> ("/api/v1/plans/" + planId + "/process").equals(request) ? body : null);

        var run = execute("plan", planId, "--json");

        assertPassedThrough(run, body, "plan <id> --json");
    }

    private static void assertPassedThrough(Run run, String body, String verb) {
        assertAll(
                            () -> assertEquals(0, run.exitCode(), verb + " exits 0: " + run.err()),
                            () -> assertEquals(body + "\n", run.out(),
                                                verb + " prints the runtime's document unchanged"));
    }

    @Test
    @DisplayName("a refused project detail is the run's refusal, never a fallback to the status body")
    void refusedProjectDetailIsTheRunsRefusal() throws Exception {
        var projectId = Generators.letterStrings(4, 10).next();
        serveRefusingDetail(projectId, 403);

        var run = execute("status", "--json", "--project", projectId);

        assertAll(
                            () -> assertEquals(1, run.exitCode(), "a refused detail exits 1: " + run.out()),
                            () -> assertEquals("", run.out(), "no other document reaches stdout: " + run.out()),
                            () -> assertEquals("project_not_enrolled", code(run.err()),
                                                "the refusal names the runtime's code: " + run.err()));
    }

    @Test
    @DisplayName("a runtime without the detail route answers the status body")
    void missingDetailRouteAnswersTheStatusBody() throws Exception {
        var projectId = Generators.letterStrings(4, 10).next();
        var status = "{\"status\":\"ready\"}";
        serveRefusingDetailWithoutCode(projectId);

        var run = execute("status", "--json", "--project", projectId);

        assertPassedThrough(run, status, "status --json on a runtime without the detail route");
    }

    @Test
    @DisplayName("a 404 that names the project's refusal is that refusal, not the status body")
    void namedDetailRefusalIsThatRefusal() throws Exception {
        var projectId = Generators.letterStrings(4, 10).next();
        serveRefusingDetail(projectId, 404);

        var run = execute("status", "--json", "--project", projectId);

        assertAll(
                            () -> assertEquals(1, run.exitCode(), "a named refusal exits 1: " + run.out()),
                            () -> assertEquals("", run.out(), "no other document reaches stdout: " + run.out()),
                            () -> assertEquals("project_not_enrolled", code(run.err()),
                                                "the refusal names the runtime's code: " + run.err()));
    }

    @Test
    @DisplayName("a 404 that names an unknown code beside a trace is still no missing route")
    void unreadableDetailRefusalIsNoMissingRoute() throws Exception {
        var projectId = Generators.letterStrings(4, 10).next();
        writeLiveRecord();
        var traced = "{\"error\":\"some_new_code\",\"message\":\"boom\\n\\tat X.y(Z.java:1)\"}";
        fixture.start((request, response) -> {
            if (("/api/v1/status?project=" + projectId).equals(request.target())) {
                response.json(200, "{\"status\":\"ready\"}");
            } else if (("/api/v1/projects/" + projectId).equals(request.target())) {
                response.send(404, null, traced);
            } else {
                response.send(404, null, "");
            }
        });

        var run = execute("status", "--json", "--project", projectId);

        assertAll(
                            () -> assertEquals(1, run.exitCode(), "an unreadable refusal exits 1: " + run.out()),
                            () -> assertEquals("", run.out(), "no other document reaches stdout: " + run.out()),
                            () -> assertEquals("unreadable", code(run.err()),
                                                "the body is no missing route: " + run.err()));
    }

    /**
     * Serves the status read and answers the project detail with one status and body.
     *
     * @param projectId the project whose detail is refused
     * @param detailStatus the status the detail read answers
     */
    private void serveRefusingDetail(String projectId, int detailStatus) throws IOException {
        writeLiveRecord();
        fixture.start((request, response) -> {
            if (("/api/v1/status?project=" + projectId).equals(request.target())) {
                response.json(200, "{\"status\":\"ready\"}");
            } else if (("/api/v1/projects/" + projectId).equals(request.target())) {
                response.send(detailStatus, null, "{\"error\":\"project_not_enrolled\",\"message\":\"no project\"}");
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });
    }

    /**
     * Serves the status read and a detail route the runtime does not know: a 404 whose body names no
     * code.
     *
     * @param projectId the project whose detail route is missing
     */
    private void serveRefusingDetailWithoutCode(String projectId) throws IOException {
        writeLiveRecord();
        fixture.start((request, response) -> {
            if (("/api/v1/status?project=" + projectId).equals(request.target())) {
                response.json(200, "{\"status\":\"ready\"}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    private static String code(String err) throws IOException {
        var document = JsonTree.asObject(JsonTree.parse(err.strip()));
        assertNotNull(document, "the error is one document: " + err);
        return JsonTree.string(document, "error");
    }

    private void serve(Function<String, String> bodyFor) throws IOException {
        writeLiveRecord();
        fixture.start((request, response) -> {
            var body = bodyFor.apply(request.target());
            if (body != null) {
                response.json(200, body);
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });
    }

    private void writeLiveRecord() throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
    }

    private Run execute(String... args) {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        env.put("TERM", "dumb");
        var out = new StringWriter();
        var err = new StringWriter();
        var context = new OperatorContext(env, tempDir, true);
        var exitCode = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
        return new Run(exitCode, out.toString(), err.toString());
    }

    /** One run of the operator: its exit code and its two streams. */
    private record Run(int exitCode, String out, String err) {
    }
}
