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
 * The contract is the bytes: a pass-through verb prints the body the read served, unchanged, so a
 * document that rewrote or dropped a field would fail here. {@code status --json} re-serialises the
 * tree it read, so its own case asserts the same tree instead of the same bytes.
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
    @DisplayName("status --json prints the runtime's status tree")
    void statusDocument() throws Exception {
        var body = "{\"status\":\"ready\",\"version\":\"0.9.0\",\"pid\":42}";
        serve(request -> "/api/v1/status".equals(request) ? body : null);

        var run = execute("status", "--json");

        assertAll(
                            () -> assertEquals(0, run.exitCode(), "status --json exits 0: " + run.err()),
                            () -> assertEquals(JsonTree.asObject(JsonTree.parse(body)),
                                                JsonTree.asObject(JsonTree.parse(run.out())),
                                                "the status document is the runtime's tree: " + run.out()));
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
