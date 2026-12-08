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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * each print the runtime's own document as one JSON document with stable field names on stdout, and
 * no human text beside it ({@code doc/design/terminal-client/01-commands.adoc}, machine-readable
 * output; Q-26 of 2026-12-08: pass-through for every verb but {@code plans --json}).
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
    @DisplayName("status --json prints the runtime's status document")
    void statusDocument() throws Exception {
        serve(request -> "/api/v1/status".equals(request)
                            ? "{\"status\":\"ready\",\"version\":\"0.9.0\",\"pid\":42}" : null);

        var run = execute("status", "--json");

        assertEquals(0, run.exitCode(), "status --json exits 0: " + run.err());
        assertTrue(keys(run.out()).contains("status"),
                            "the status document names its status: " + run.out());
    }

    @Test
    @DisplayName("needs --json prints the runtime's needs page")
    void needsDocument() throws Exception {
        serve(request -> request.startsWith("/api/v1/machine/needs-operator")
                            ? "{\"page\":1,\"total_pages\":1,\"total\":0,\"items\":[]}" : null);

        var run = execute("needs", "--json");

        assertEquals(0, run.exitCode(), "needs --json exits 0: " + run.err());
        assertTrue(keys(run.out()).containsAll(List.of("page", "items")),
                            "the needs document is the runtime's page: " + run.out());
    }

    @Test
    @DisplayName("questions --json prints the runtime's decisions document")
    void questionsDocument() throws Exception {
        var decisionId = Generators.letterStrings(4, 10).next();
        serve(request -> "/api/v1/decisions".equals(request)
                            ? "[{\"id\":\"" + decisionId + "\",\"title\":\"choose\"}]" : null);

        var run = execute("questions", "--json");

        assertEquals(0, run.exitCode(), "questions --json exits 0: " + run.err());
        var document = JsonTree.asArray(JsonTree.parse(run.out()));
        assertNotNull(document, "questions --json prints the runtime's array: " + run.out());
        assertEquals(decisionId, JsonTree.string(JsonTree.asObject(document.getFirst()), "id"),
                            "the entry is the runtime's document, unchanged: " + run.out());
    }

    @Test
    @DisplayName("reports --json prints the runtime's reports page")
    void reportsDocument() throws Exception {
        serve(request -> "/api/v1/reports".equals(request)
                            ? "{\"unread_count\":0,\"items\":[],\"has_older\":false}" : null);

        var run = execute("reports", "--json");

        assertEquals(0, run.exitCode(), "reports --json exits 0: " + run.err());
        assertTrue(keys(run.out()).contains("items"),
                            "the reports document is the runtime's page: " + run.out());
    }

    @Test
    @DisplayName("projects --list --json prints the runtime's projects document")
    void projectsDocument() throws Exception {
        var projectId = Generators.letterStrings(4, 10).next();
        serve(request -> "/api/v1/projects".equals(request)
                            ? "{\"projects\":[{\"project_id\":\"" + projectId + "\"}]}" : null);

        var run = execute("projects", "--list", "--json");

        assertEquals(0, run.exitCode(), "projects --list --json exits 0: " + run.err());
        assertTrue(keys(run.out()).contains("projects"),
                            "the projects document is the runtime's: " + run.out());
    }

    @Test
    @DisplayName("system --json prints the runtime's snapshot document")
    void systemDocument() throws Exception {
        serve(request -> request.startsWith("/api/v1/system")
                            ? "{\"status\":\"ready\",\"version\":\"0.9.1\"}" : null);

        var run = execute("system", "--json");

        assertEquals(0, run.exitCode(), "system --json exits 0: " + run.err());
        assertTrue(keys(run.out()).contains("status"),
                            "the system document is the runtime's snapshot: " + run.out());
    }

    @Test
    @DisplayName("epic <id> --json prints the runtime's epic document")
    void epicDocument() throws Exception {
        var epicId = Generators.letterStrings(4, 10).next();
        serve(request -> ("/api/v1/epics/" + epicId).equals(request)
                            ? "{\"epic_id\":\"" + epicId + "\",\"state\":\"running\",\"workstreams\":[]}" : null);

        var run = execute("epic", epicId, "--json");

        assertEquals(0, run.exitCode(), "epic <id> --json exits 0: " + run.err());
        assertEquals(epicId, JsonTree.string(parse(run.out()), "epic_id"),
                            "the epic document is the runtime's: " + run.out());
    }

    @Test
    @DisplayName("plan <id> --json prints the runtime's process document")
    void planDocument() throws Exception {
        var planId = Generators.letterStrings(4, 10).next();
        serve(request -> ("/api/v1/plans/" + planId + "/process").equals(request)
                            ? "{\"plan_id\":\"" + planId + "\",\"nodes\":[]}" : null);

        var run = execute("plan", planId, "--json");

        assertEquals(0, run.exitCode(), "plan <id> --json exits 0: " + run.err());
        assertEquals(planId, JsonTree.string(parse(run.out()), "plan_id"),
                            "the plan document is the runtime's: " + run.out());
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

    private static Map<String, Object> parse(String text) throws IOException {
        var document = JsonTree.asObject(JsonTree.parse(text));
        assertNotNull(document, "the verb prints one JSON document: " + text);
        return document;
    }

    private static Set<String> keys(String text) throws IOException {
        return parse(text).keySet();
    }

    /** One run of the operator: its exit code and its two streams. */
    private record Run(int exitCode, String out, String err) {
    }
}
