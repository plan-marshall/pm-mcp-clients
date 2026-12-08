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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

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
@EnableGeneratorController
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
    @DisplayName("--project keeps exactly that project's plans, epics and needs")
    void projectFilterKeepsOneProject() throws Exception {
        startRunningWork();
        var unfiltered = execute(runtime.environment(), "plans", "--json");
        var complete = JsonTree.asObject(JsonTree.parse(unfiltered.out()));
        var serving = objects(complete, "plans").stream()
                            .map(plan -> JsonTree.string(plan, "project_id"))
                            .distinct()
                            .toList();
        var asked = serving.get(Generators.integers(0, serving.size() - 1).next());

        var run = execute(runtime.environment(), "plans", "--json", "--project", asked);

        assertEquals(0, run.exitCode(), "plans --json --project should exit 0: " + run.err());
        var document = JsonTree.asObject(JsonTree.parse(run.out()));
        assertNotNull(document, "plans --json printed no JSON object: " + run.out());
        var projects = objects(document, "projects");
        assertEquals(1, projects.size(), "only the asked project remains");
        assertEquals(asked, JsonTree.string(projects.getFirst(), "project_id"));
        assertFalse(objects(document, "plans").isEmpty(), "the asked project serves a plan");
        assertEquals(attributedTo(complete, "plans", asked), objects(document, "plans"),
                            "the filtered plans are exactly the asked project's");
        assertEquals(attributedTo(complete, "epics", asked), objects(document, "epics"),
                            "the filtered epics are exactly the asked project's");
        var needs = objects(complete, "needs").stream()
                            .filter(need -> asked.equals(JsonTree.string(JsonTree.object(need, "project"), "id")))
                            .toList();
        assertEquals(needs, objects(document, "needs"),
                            "the filtered needs are exactly the asked project's");
    }

    @Test
    @DisplayName("a runtime that is not running reports its absence as the four empty collections")
    void notRunningReportsItsAbsence() throws Exception {
        fixture = RuntimeFixture.create();

        var run = execute(fixture.environment(), "plans", "--json");

        assertEquals(0, run.exitCode(), "a missing runtime is no failure: " + run.err());
        assertEquals("{\"running\":false,\"projects\":[],\"plans\":[],\"epics\":[],\"needs\":[]}\n", run.out(),
                            "the absence is the whole stdout, and needs no special case");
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
        var projectId = Generators.letterStrings(4, 10).next();
        var pages = Generators.integers(2, 4).next();
        var perPage = Generators.integers(1, 3).next();
        fixture.start((request, response) -> {
            var target = request.target();
            if ("/api/v1/projects".equals(target)) {
                response.json(200, "{\"projects\":[" + project(projectId) + "]}");
            } else if (("/api/v1/projects/" + projectId).equals(target)) {
                response.json(200, "{\"project_id\":\"" + projectId + "\",\"display_name\":\""
                                    + projectId + "\",\"plans\":[],\"epics\":[],\"alongside_landings\":[]}");
            } else if (target.startsWith("/api/v1/machine/needs-operator")) {
                response.json(200, needsPage(target, pages, perPage));
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });

        var run = execute(fixture.environment(), "plans", "--json");

        assertEquals(0, run.exitCode(), "every page is read: " + run.err());
        var document = JsonTree.asObject(JsonTree.parse(run.out()));
        assertNotNull(document, "plans --json printed no JSON object: " + run.out());
        assertEquals(pages * perPage, objects(document, "needs").size(),
                            "every page's items are in the document");
    }

    /**
     * @param target the request target, whose {@code page} parameter selects the page
     * @param pages  how many pages the served list has
     * @param perPage how many items each page carries
     * @return the page's JSON body
     */
    private static String needsPage(String target, int pages, int perPage) {
        var number = target.contains("page=")
                            ? Integer.parseInt(target.substring(target.indexOf("page=") + "page=".length()))
                            : 1;
        var items = new StringBuilder();
        for (int index = 0; index < perPage; index++) {
            if (index > 0) {
                items.append(',');
            }
            items.append("{\"kind\":\"decision\",\"blocks\":\"plan\"}");
        }
        return "{\"page\":" + number + ",\"total_pages\":" + pages
                            + ",\"has_newer\":" + (number > 1) + ",\"has_older\":" + (number < pages)
                            + ",\"total\":" + (pages * perPage) + ",\"items\":[" + items + "]}";
    }

    @Test
    @DisplayName("every plan and epic names its project, so one plan_id in two projects stays unambiguous")
    void everyPlanAndEpicNamesItsProject() throws Exception {
        fixture = RuntimeFixture.create();
        writeLiveRecord(fixture);
        var alpha = Generators.letterStrings(4, 10).next();
        var drawn = Generators.letterStrings(4, 10).next();
        var beta = drawn.equals(alpha) ? drawn + alpha : drawn;
        var planId = Generators.letterStrings(4, 10).next();
        var epicId = Generators.letterStrings(4, 10).next();
        fixture.start((request, response) -> {
            var target = request.target();
            if ("/api/v1/projects".equals(target)) {
                response.json(200, "{\"projects\":[" + project(alpha) + "," + project(beta) + "]}");
            } else if (("/api/v1/projects/" + alpha).equals(target)) {
                response.json(200, projectDetail(alpha, planId, epicId));
            } else if (("/api/v1/projects/" + beta).equals(target)) {
                response.json(200, projectDetail(beta, planId, epicId));
            } else if (target.startsWith("/api/v1/machine/needs-operator")) {
                response.json(200, "{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,"
                                    + "\"total\":0,\"items\":[]}");
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });

        var run = execute(fixture.environment(), "plans", "--json");

        assertEquals(0, run.exitCode(), "plans --json should exit 0: " + run.err());
        var document = JsonTree.asObject(JsonTree.parse(run.out()));
        assertNotNull(document, "plans --json printed no JSON object: " + run.out());
        var plans = objects(document, "plans");
        assertEquals(2, plans.size(), "one plan per project: " + plans);
        assertEquals(Set.of(alpha, beta), projectIds(plans),
                            "two projects share one plan_id; each entry must name its project: " + plans);
        for (var plan : plans) {
            var named = JsonTree.string(plan, "project_id");
            assertEquals("plan of " + named, JsonTree.string(plan, "title"),
                                "the plan names the project it was read from: " + plan);
        }
        var epics = objects(document, "epics");
        assertEquals(2, epics.size(), "one epic per project: " + epics);
        assertEquals(Set.of(alpha, beta), projectIds(epics),
                            "two projects share one epic_id; each entry must name its project: " + epics);
        for (var epic : epics) {
            var named = JsonTree.string(epic, "project_id");
            assertEquals("epic of " + named, JsonTree.string(epic, "title"),
                                "the epic names the project it was read from: " + epic);
            for (var nested : objects(epic, "plans")) {
                assertEquals(named, JsonTree.string(nested, "project_id"),
                                    "a plan nested in an epic names its project too: " + nested);
            }
        }
    }

    @Test
    @DisplayName("plans --json --ended prints the ended work the runtime serves")
    void plansJsonEndedPrintsTheEndedWork() throws Exception {
        fixture = RuntimeFixture.create();
        writeLiveRecord(fixture);
        var projectId = Generators.letterStrings(4, 10).next();
        var ended = "{\"project_id\":\"" + projectId + "\",\"items\":[],\"page\":1,\"total_pages\":1,"
                            + "\"has_newer\":false,\"has_older\":false}";
        var overviewServed = new AtomicBoolean(true);
        fixture.start((request, response) -> {
            var target = request.target();
            if ("/api/v1/projects".equals(target)) {
                if (overviewServed.get()) {
                    response.json(200, "{\"projects\":[]}");
                } else {
                    response.send(404, null, "{\"error\":\"not_found\"}");
                }
            } else if (target.startsWith("/api/v1/status")) {
                response.json(200, ended);
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });

        var withOverview = execute(fixture.environment(), "plans", "--json", "--ended");
        overviewServed.set(false);
        var withoutOverview = execute(fixture.environment(), "plans", "--json", "--ended");

        assertAll(
                            () -> assertEquals(0, withOverview.exitCode(),
                                                "plans --json --ended should exit 0: " + withOverview.err()),
                            () -> assertEquals(ended + "\n", withOverview.out(),
                                                "the ended document is the runtime's, printed as one document"),
                            () -> assertEquals(0, withoutOverview.exitCode(),
                                                "a --json run never falls back to the plan view: "
                                                                    + withoutOverview.err()),
                            () -> assertEquals(ended + "\n", withoutOverview.out(),
                                                "the ended document does not depend on the project overview"));
    }

    @Test
    @DisplayName("plans --json=true is the machine-readable spelling picocli accepts")
    void jsonTrueSpellingIsMachineReadable() throws Exception {
        fixture = RuntimeFixture.create();

        var run = execute(fixture.environment(), "plans", "--json=true");

        assertEquals(0, run.exitCode(), "the spelling is accepted and the run prints a document: " + run.err());
        assertEquals("{\"running\":false,\"projects\":[],\"plans\":[],\"epics\":[],\"needs\":[]}\n", run.out(),
                            "the document is the machine-readable one");
    }

    private static String project(String projectId) {
        return "{\"project_id\":\"" + projectId + "\",\"display_name\":\"" + projectId + "\","
                            + "\"active_plans_count\":1,\"active_epics_count\":1,\"needs_operator_count\":0,"
                            + "\"setup_needs_operator\":false}";
    }

    private static String projectDetail(String projectId, String planId, String epicId) {
        return "{\"project_id\":\"" + projectId + "\",\"display_name\":\"" + projectId + "\","
                            + "\"plans\":[{\"plan_id\":\"" + planId + "\",\"title\":\"plan of " + projectId + "\","
                            + "\"current_phase\":\"execute\",\"phase_state\":\"running\","
                            + "\"tasks_done\":0,\"tasks_total\":1}],"
                            + "\"epics\":[{\"epic_id\":\"" + epicId + "\",\"title\":\"epic of " + projectId + "\","
                            + "\"running_plans_count\":1,\"staged_plans_count\":0,\"plans_done\":0,"
                            + "\"plans_total\":1,\"plans\":[{\"plan_id\":\"" + planId + "\","
                            + "\"title\":\"plan of " + projectId + "\",\"current_phase\":\"execute\","
                            + "\"phase_state\":\"running\",\"tasks_done\":0,\"tasks_total\":1}]}],"
                            + "\"alongside_landings\":[]}";
    }

    private static List<Map<String, Object>> attributedTo(Map<String, Object> document, String collection,
                        String projectId) {
        return objects(document, collection).stream()
                            .filter(entry -> projectId.equals(JsonTree.string(entry, "project_id")))
                            .toList();
    }

    private static Set<String> projectIds(List<Map<String, Object>> entries) {
        return entries.stream()
                            .map(entry -> JsonTree.string(entry, "project_id"))
                            .collect(Collectors.toSet());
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

    private static Run execute(Map<String, String> environment, String... args) {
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
