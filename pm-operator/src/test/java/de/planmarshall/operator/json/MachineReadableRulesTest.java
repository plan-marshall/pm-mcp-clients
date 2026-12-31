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
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.Locale;
import java.util.Map;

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
 * The rules the operator decided for machine-readable runs (Q-26 of 2026-12-08): a stopped runtime
 * prints the four empty collections, {@code find} has no {@code --json},
 * {@code --watch} beside {@code --json} is refused, and every error of a machine-readable run is the
 * error document {@code {"error":"<code>","message":…}} on stderr with a non-zero exit.
 */
@DisplayName("MachineReadableRulesTest (the --json rules)")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
class MachineReadableRulesTest {

    /** The document a stopped runtime answers for {@code plans --json}. */
    private static final String STOPPED_DOCUMENT =
                        "{\"running\":false,\"projects\":[],\"plans\":[],\"epics\":[],\"needs\":[]}";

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
    @DisplayName("a stopped runtime prints the four empty collections, so a script needs no special case")
    void stoppedRuntimePrintsTheFourCollections() {
        var run = execute("plans", "--json");

        assertEquals(0, run.exitCode(), "a missing runtime is no failure: " + run.err());
        assertEquals(STOPPED_DOCUMENT + "\n", run.out(), "the absence is the whole document");
        assertTrue(run.err().isEmpty(), "no reason line reaches stderr either: " + run.err());
    }

    @Test
    @DisplayName("system --json on a stopped runtime prints the running flag, never human text")
    void systemJsonOnStoppedRuntimePrintsNoHumanText() throws Exception {
        var run = execute("system", "--json");

        assertEquals(0, run.exitCode(), "a missing runtime is no failure: " + run.err());
        var document = JsonTree.asObject(JsonTree.parse(run.out()));
        assertNotNull(document, "the document is JSON, never a reason line: " + run.out());
        assertEquals(Boolean.FALSE, document.get("running"), "the document names the absence: " + run.out());
    }

    @Test
    @DisplayName("find has no --json: the option is a usage error")
    void findHasNoJson() {
        var text = Generators.letterStrings(4, 10).next();

        var run = execute("find", text, "--json");

        assertEquals(2, run.exitCode(), "an option find does not declare is a usage error: " + run.out());
        assertTrue(run.out().isEmpty(), "no document reaches stdout: " + run.out());
    }

    @Test
    @DisplayName("--watch beside --json is refused with the error document")
    void watchWithJsonIsRefusedForStatus() {
        writeLiveRecord();

        var run = execute("status", "--watch", "--json");

        assertRefusedWithErrorDocument(run, "status --watch --json");
    }

    @Test
    @DisplayName("system --watch beside --json is refused with the error document")
    void watchWithJsonIsRefusedForSystem() {
        writeLiveRecord();

        var run = execute("system", "--watch", "--json");

        assertRefusedWithErrorDocument(run, "system --watch --json");
    }

    @Test
    @DisplayName("plan --watch beside --json is refused with the error document")
    void watchWithJsonIsRefusedForPlan() {
        var planId = Generators.letterStrings(4, 10).next();
        writeLiveRecord();

        var run = execute("plan", planId, "--watch", "--json");

        assertRefusedWithErrorDocument(run, "plan <id> --watch --json");
    }

    @Test
    @DisplayName("plan --changes beside --json is refused: it selects another read")
    void changesWithJsonIsRefused() {
        var planId = Generators.letterStrings(4, 10).next();
        writeLiveRecord();

        var run = execute("plan", planId, "--changes", "--json");

        assertRefusedWithErrorDocument(run, "plan <id> --changes --json");
    }

    @Test
    @DisplayName("plan --json before a subcommand is refused: the subcommand prints its own output")
    void jsonOnPlanSubcommandIsRefused() {
        writeLiveRecord();

        var run = execute("plan", "--json", "report", "some-plan");

        assertRefusedWithErrorDocument(run, "plan --json report");
    }

    @Test
    @DisplayName("reports --json before read is refused: read prints its own output")
    void jsonOnReportsSubcommandIsRefused() {
        writeLiveRecord();

        var run = execute("reports", "--json", "read", "--all");

        assertRefusedWithErrorDocument(run, "reports --json read");
    }

    @Test
    @DisplayName("an epic's coded refusal survives a re-read that is only a missing route")
    void epicKeepsTheCodedRefusal() throws Exception {
        var epicId = Generators.letterStrings(4, 10).next();
        writeLiveRecord();
        fixture.start((request, response) -> {
            if (("/api/v1/epics/" + epicId).equals(request.target())) {
                response.send(404, null, "{\"error\":\"scope_not_found\"}");
            } else if (("/api/v1/epics/" + epicId + "/process").equals(request.target())) {
                response.send(404, null, "");
            } else {
                response.send(404, null, "");
            }
        });

        var run = execute("epic", epicId, "--json");

        assertAll(
                            () -> assertEquals(1, run.exitCode(), "a refused epic exits 1: " + run.out()),
                            () -> assertEquals("", run.out(), "no document reaches stdout: " + run.out()),
                            () -> assertEquals("scope_not_found", errorCode(run.err()),
                                                "the coded refusal is the one reported: " + run.err()));
    }

    @Test
    @DisplayName("a runtime that drops between the status read and the project detail answers {\"running\":false}, not an internal fault")
    void runtimeDroppingBetweenTheTwoReadsIsNotAnInternalFault() throws Exception {
        var projectId = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        writeLiveRecord();
        fixture.start((request, response) -> {
            if (request.target().startsWith("/api/v1/status")) {
                // the runtime goes away before the detail read: the second connect finds no socket.
                // The listener is closed first, so the status answer cannot be followed by a detail
                // read that the fake would answer with its own 500.
                fixture.stop();
                response.json(200, "{\"running\":true}");
            }
        });

        var run = execute("status", "--json", "--project", projectId);

        assertAll(
                            () -> assertEquals(0, run.exitCode(), "the absence is no failure: " + run.err()),
                            () -> assertEquals("{\"running\":false}\n", run.out(),
                                                "the run answers the stopped runtime, never a fault: " + run.out()),
                            () -> assertTrue(run.err().isEmpty(), "no fault document reaches stderr: " + run.err()));
    }

    @Test
    @DisplayName("a refused --json read prints the error document on stderr and no document on stdout")
    void refusedReadPrintsTheErrorDocument() throws Exception {
        writeLiveRecord();
        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.send(404, null, "{\"error\":\"runtime_refused_this\",\"message\":\"no project\"}");
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });

        var run = execute("projects", "--list", "--json");

        assertAll(
                            () -> assertEquals(1, run.exitCode(), "a refused read exits 1: " + run.out()),
                            () -> assertTrue(run.out().isEmpty(), "no partial document reaches stdout: " + run.out()),
                            () -> assertEquals("runtime_refused_this", errorCode(run.err()),
                                                "the error document names the runtime's code: " + run.err()),
                            () -> assertTrue(errorMessage(run.err()).contains("no project"),
                                                "the error document carries the refusal's text: " + run.err()));
    }

    private static void assertRefusedWithErrorDocument(Run run, String verb) {
        assertAll(
                            () -> assertEquals(2, run.exitCode(), verb + " is a wrong line, exit 2: " + run.out()),
                            () -> assertTrue(run.out().isEmpty(), verb + " prints no document: " + run.out()),
                            () -> assertEquals("refused", errorCode(run.err()),
                                                verb + " names the local refusal: " + run.err()),
                            () -> assertFalse(errorMessage(run.err()).isBlank(),
                                                verb + " names the refusal's text: " + run.err()));
    }

    private static String errorCode(String err) {
        return err.isBlank() ? "" : JsonTree.string(objectOf(err), "error");
    }

    private static String errorMessage(String err) {
        return err.isBlank() ? "" : JsonTree.string(objectOf(err), "message");
    }

    private static Map<String, Object> objectOf(String err) {
        try {
            var document = JsonTree.asObject(JsonTree.parse(err.strip()));
            assertNotNull(document, "the refusal is the error document: " + err);
            return document;
        } catch (IOException _) {
            throw new AssertionError("the refusal is no error document: " + err);
        }
    }

    private void writeLiveRecord() {
        try {
            var self = ProcessHandle.current();
            Files.createDirectories(fixture.paths().stateDir());
            Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                                + self.info().startInstant().orElseThrow() + "\"}");
        } catch (IOException failure) {
            throw new AssertionError("the live runtime record cannot be written", failure);
        }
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
