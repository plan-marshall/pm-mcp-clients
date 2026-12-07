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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.PmOperator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * The schema of {@code plans --json}: one document of projects, plans, epics and what needs the
 * operator, never the status ({@code doc/design/terminal-client/15-overview.adoc}, Two Ways).
 */
@DisplayName("PlansJsonSchemaTest (plans --json)")
@EnabledOnOs({OS.MAC, OS.LINUX})
class PlansJsonSchemaTest {

    private static final Set<String> PROJECT_FIELDS = Set.of(
                        "project_id", "display_name", "active_plans_count", "active_epics_count",
                        "needs_operator_count", "setup_needs_operator");

    private MockRuntime runtime;
    private RuntimeFixture fixture;

    @AfterEach
    void tearDown() throws IOException {
        if (runtime != null) {
            runtime.close();
        }
        if (fixture != null) {
            fixture.close();
        }
    }

    @Test
    @DisplayName("prints one document of projects, plans, epics and needs, not the status")
    void documentCarriesTheFourCollections() throws Exception {
        startRunningWork();

        var run = execute(runtime.environment(), "plans", "--json");

        assertEquals(0, run.exitCode(), "plans --json should exit 0: " + run.err());
        var document = JsonTree.asObject(JsonTree.parse(run.out()));
        assertNotNull(document, "plans --json printed no JSON object: " + run.out());
        assertEquals(Set.of("projects", "plans", "epics", "needs"), document.keySet(),
                            "the document carries exactly the four collections");
        assertFalse(document.containsKey("status"), "the document is never the status");
        assertFalse(document.containsKey("workers_count"), "the document is never the status");

        var projects = objects(document, "projects");
        assertEquals(3, projects.size(), "the running-work scenario serves three projects");
        for (var project : projects) {
            assertTrue(project.keySet().containsAll(PROJECT_FIELDS), "project fields: " + project);
        }
        assertEquals("pm-mcp-clients", JsonTree.string(projects.getFirst(), "project_id"));

        var plans = objects(document, "plans");
        assertEquals(5, plans.size(), "the running-work scenario serves five active plans");
        for (var plan : plans) {
            assertTrue(plan.keySet().containsAll(List.of("plan_id", "title", "current_phase",
                                "phase_state", "tasks_done", "tasks_total")), "plan fields: " + plan);
        }
        assertEquals("drop-legacy-api", JsonTree.string(plans.getFirst(), "plan_id"));

        var epics = objects(document, "epics");
        assertEquals(2, epics.size(), "the running-work scenario serves two active epics");
        for (var epic : epics) {
            assertTrue(epic.keySet().containsAll(List.of("epic_id", "title", "running_plans_count",
                                "staged_plans_count", "plans_done", "plans_total", "plans")), "epic fields: " + epic);
        }
        assertEquals("relay-hardening", JsonTree.string(epics.getFirst(), "epic_id"));

        var needs = objects(document, "needs");
        assertFalse(needs.isEmpty(), "the running-work scenario serves what needs the operator");
        for (var need : needs) {
            assertTrue(need.keySet().containsAll(List.of("kind", "blocks")), "need fields: " + need);
        }
    }

    @Test
    @DisplayName("--project keeps that project's plans, epics and needs")
    void projectFilterKeepsOneProject() throws Exception {
        startRunningWork();

        var run = execute(runtime.environment(), "plans", "--json", "--project", "pm-mcp-core");

        assertEquals(0, run.exitCode(), "plans --json --project should exit 0: " + run.err());
        var document = JsonTree.asObject(JsonTree.parse(run.out()));
        assertNotNull(document, "plans --json printed no JSON object: " + run.out());
        var projects = objects(document, "projects");
        assertEquals(1, projects.size(), "only the asked project remains");
        assertEquals("pm-mcp-core", JsonTree.string(projects.getFirst(), "project_id"));
        assertEquals(2, objects(document, "plans").size(), "pm-mcp-core serves two active plans");
        assertTrue(objects(document, "epics").isEmpty(), "pm-mcp-core serves no active epic");
        var needs = objects(document, "needs");
        assertFalse(needs.isEmpty(), "pm-mcp-core serves what needs the operator");
        for (var need : needs) {
            assertEquals("pm-mcp-core", JsonTree.string(JsonTree.object(need, "project"), "id"),
                                "a filtered need belongs to the asked project: " + need);
        }
    }

    @Test
    @DisplayName("a runtime that is not running reports its absence")
    void notRunningReportsItsAbsence() throws Exception {
        fixture = RuntimeFixture.create();

        var run = execute(fixture.environment(), "plans", "--json");

        assertEquals(0, run.exitCode(), "a missing runtime is no failure: " + run.err());
        assertEquals("{\"running\":false}\n", run.out(), "the absence is the whole stdout");
    }

    @Test
    @DisplayName("a refused projects read prints nothing on stdout and refuses on stderr")
    void refusedProjectsReadPrintsNothing() throws Exception {
        fixture = RuntimeFixture.create();
        writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(404, null,
                            "{\"error\":\"project_not_enrolled\",\"message\":\"no project\"}"));

        var run = execute(fixture.environment(), "plans", "--json");

        assertEquals(1, run.exitCode(), "a refused read exits 1: " + run.out());
        assertTrue(run.out().isEmpty(), "no partial document reaches stdout: " + run.out());
        assertFalse(run.err().isBlank(), "the refusal is reported on stderr");
    }

    @Test
    @DisplayName("what waits is read across every page")
    void needsAcrossEveryPage() throws Exception {
        fixture = RuntimeFixture.create();
        writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            var target = request.target();
            if ("/api/v1/projects".equals(target)) {
                response.json(200, "{\"projects\":[{\"project_id\":\"p\",\"display_name\":\"p\","
                                    + "\"active_plans_count\":0,\"active_epics_count\":0,"
                                    + "\"needs_operator_count\":0,\"setup_needs_operator\":false}]}");
            } else if ("/api/v1/projects/p".equals(target)) {
                response.json(200, "{\"project_id\":\"p\",\"display_name\":\"p\",\"plans\":[],"
                                    + "\"epics\":[],\"alongside_landings\":[]}");
            } else if (target.startsWith("/api/v1/machine/needs-operator")) {
                response.json(200, target.contains("page=2")
                                    ? "{\"page\":2,\"total_pages\":2,\"has_newer\":true,\"has_older\":false,"
                                                        + "\"total\":3,\"items\":[{\"kind\":\"waiver\",\"blocks\":\"nothing\"}]}"
                                    : "{\"page\":1,\"total_pages\":2,\"has_newer\":false,\"has_older\":true,"
                                                        + "\"total\":3,\"items\":[{\"kind\":\"decision\",\"blocks\":\"plan\"},"
                                                        + "{\"kind\":\"decision\",\"blocks\":\"epic\"}]}");
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });

        var run = execute(fixture.environment(), "plans", "--json");

        assertEquals(0, run.exitCode(), "both pages are read: " + run.err());
        var document = JsonTree.asObject(JsonTree.parse(run.out()));
        assertNotNull(document, "plans --json printed no JSON object: " + run.out());
        assertEquals(3, objects(document, "needs").size(), "every page's items are in the document");
    }

    private void startRunningWork() throws IOException {
        runtime = MockRuntime.start(MockRuntimeConfig.builder()
                            .webPort(0)
                            .scenario(StandardScenarios.RUNNING_WORK)
                            .timing(MockTiming.ORDERED)
                            .build());
        var stateDir = runtime.paths().stateDir();
        Files.createDirectories(stateDir);
        var self = ProcessHandle.current();
        Files.writeString(stateDir.resolve("runtime.json"),
                            "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                                                + self.info().startInstant().orElseThrow() + "\"}");
        Files.writeString(stateDir.resolve("control.token"), "mock-token");
    }

    private static void writeLiveRecord(RuntimeFixture fixture) throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid()
                            + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}");
    }

    private static List<Map<String, Object>> objects(Map<String, Object> document, String name) {
        var list = JsonTree.asArray(document.get(name));
        assertNotNull(list, "the document carries the " + name + " array");
        return list.stream().map(JsonTree::asObject).map(entry -> {
            assertNotNull(entry, "every " + name + " entry is an object: " + entry);
            return entry;
        }).toList();
    }

    private static Run execute(Map<String, String> environment, String... args) throws IOException {
        var env = new HashMap<>(environment);
        env.put("LANG", "en_US.UTF-8");
        var out = new StringWriter();
        var err = new StringWriter();
        var context = new OperatorContext(env, Path.of(System.getProperty("java.io.tmpdir")), false,
                            ClientEnvironment.capture(env), null, null);
        var exitCode = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
        return new Run(exitCode, out.toString(), err.toString());
    }

    /** One run of the operator: its exit code and its two streams. */
    private record Run(int exitCode, String out, String err) {
    }
}
