/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.control.ReviewResource;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.system.CleanupKind;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.http.MockHttpRequest;
import de.planmarshall.mock.http.MockHttpResponse;
import de.planmarshall.mock.scenario.ScenarioRegistry;

/**
 * The fixture consistency pairs of CC-F-09: a number the mock shows in one place is the number it
 * shows in the other. Each assertion names the two resources the app reads, so a fixture edit that
 * breaks the agreement fails here instead of on a conformance walk.
 */
@DisplayName("FixtureConsistencyTest")
@EnableGeneratorController
class FixtureConsistencyTest {

    private String runtimeToken;
    private String deviceSecret;
    private String auth;

    @BeforeEach
    void drawCredentials() {
        runtimeToken = Generators.letterStrings(8, 16).next();
        deviceSecret = Generators.letterStrings(8, 16).next();
        auth = "Bearer " + runtimeToken;
    }

    /** The suffix every onboarding summary follows when it names a role count. */
    private static final String ROLE_COUNT_SUFFIX = " roles";

    @Nested
    @DisplayName("The cleanup summary and its details")
    class Cleanup {

        @Test
        @DisplayName("the summary counts and the freed bytes are the sum of the project items")
        void summaryIsTheSumOfTheProjectItems() throws Exception {
            try (var engine = engine(StandardScenarios.REPORTS_AND_SYSTEM)) {
                assertCleanupAgrees(engine, "/api/v1/system/cleanup");
            }
        }

        @Test
        @DisplayName("the preview state's own job is the sum of the project items")
        void previewStateAppliesItsOwnJob() throws Exception {
            try (var engine = engine(StandardScenarios.REPORTS_AND_SYSTEM)) {
                var before = JsonTree.number(JsonTree.object(get(engine, "/api/v1/system/cleanup"), "summary"),
                        "freed_bytes").longValue();
                engine.goToState("cleanup.preview");
                var after = JsonTree.number(JsonTree.object(get(engine, "/api/v1/system/cleanup"), "summary"),
                        "freed_bytes").longValue();
                assertNotEquals(before, after, "the preview state must apply its own job");
                assertCleanupAgrees(engine, "/api/v1/system/cleanup");
            }
        }

        @Test
        @DisplayName("the delete response frees what the job's summary says")
        void deleteResponseMatchesTheSummary() throws Exception {
            try (var engine = engine(StandardScenarios.REPORTS_AND_SYSTEM)) {
                var summary = JsonTree.object(get(engine, "/api/v1/system/cleanup"), "summary");
                assertNotNull(summary);
                var deleted = JsonTree.asObject(JsonTree.parse(
                        body(engine, "POST", "/api/v1/system/cleanup/cln-0012/delete")));
                assertNotNull(deleted);
                assertEquals(JsonTree.number(summary, "freed_bytes").longValue(),
                        JsonTree.number(deleted, "freed_bytes").longValue(), "freed_bytes");
            }
        }

        @Test
        @DisplayName("the delete response leaves out an unchecked item's size and counts")
        void deleteResponseLeavesOutTheUncheckedItem() throws Exception {
            try (var engine = engine(StandardScenarios.REPORTS_AND_SYSTEM)) {
                var job = get(engine, "/api/v1/system/cleanup");
                var summary = JsonTree.object(job, "summary");
                assertNotNull(summary);
                var exclusion = itemsOf(job).stream()
                        .filter(entry -> "token-usage".equals(JsonTree.string(entry, "id")))
                        .findFirst();
                assertTrue(exclusion.isPresent(), "the fixture knows no token-usage item");
                var entry = exclusion.get();
                var body = JsonTree.write(Map.of("unchecked_ids", List.of("token-usage")))
                        .getBytes(StandardCharsets.UTF_8);
                var deleted = JsonTree.asObject(JsonTree.parse(
                        body(engine, "POST", "/api/v1/system/cleanup/cln-0012/delete", body)));
                assertNotNull(deleted);
                assertEquals(JsonTree.number(summary, "freed_bytes").longValue()
                        - JsonTree.number(entry, "size_bytes").longValue(),
                        JsonTree.number(deleted, "freed_bytes").longValue(), "freed_bytes");
            }
        }

        @Test
        @DisplayName("a kept item's kind is one the contract's closed set knows")
        void keptItemKindIsFromTheClosedSet() throws Exception {
            try (var engine = engine(StandardScenarios.REPORTS_AND_SYSTEM)) {
                var body = JsonTree.write(Map.of("unchecked_ids", List.of("logs-relay-docs")))
                        .getBytes(StandardCharsets.UTF_8);
                body(engine, "POST", "/api/v1/system/cleanup/cln-0012/delete", body);

                var kept = JsonTree.asArray(JsonTree.parse(body(engine, "/api/v1/system/cleanup/kept")));
                assertNotNull(kept, "the kept list must answer an array");
                var added = JsonTree.asObject(kept.get(kept.size() - 1));
                assertNotNull(added, "the delete must append a kept item");
                assertEquals("logs-relay-docs", JsonTree.string(added, "id"),
                        "id of the item the delete added");
                assertEquals("logs", JsonTree.string(added, "kind"),
                        "kind of the item the delete added");
                assertEquals("logs of relay-docs", JsonTree.string(added, "title"),
                        "title of the item the delete added");
                for (var element : kept) {
                    var kind = JsonTree.string(JsonTree.asObject(element), "kind");
                    assertNotNull(CleanupKind.fromValue(kind),
                            "kept item kind " + kind + " is outside CleanupKind");
                }
            }
        }

        @Test
        @DisplayName("the system snapshot carries the same cleanup summary as the job")
        void snapshotCarriesTheSameSummary() throws Exception {
            try (var engine = engine(StandardScenarios.REPORTS_AND_SYSTEM)) {
                var job = get(engine, "/api/v1/system/cleanup");
                var summary = JsonTree.object(job, "summary");
                var snapshot = JsonTree.object(get(engine, "/api/v1/system"), "cleanup");
                assertNotNull(summary);
                assertNotNull(snapshot);
                for (var key : List.of("plans_count", "epics_count", "logs_count", "reports_count",
                        "projects_count", "freed_bytes", "kept_for_good_count")) {
                    assertEquals(summary.get(key), snapshot.get(key), key);
                }
            }
        }
    }

    @Nested
    @DisplayName("The epic's counts")
    class EpicCounts {

        @Test
        @DisplayName("the running count is the number of running rows")
        void runningIsTheNumberOfRunningRows() throws Exception {
            try (var engine = engine(StandardScenarios.RUNNING_WORK)) {
                var epic = epic(engine);
                assertEquals(rowsWithStatus(epic, "running"), epic.running(), "running");
            }
        }

        @Test
        @DisplayName("the landings count is the number of shipped rows")
        void landingsIsTheNumberOfShippedRows() throws Exception {
            try (var engine = engine(StandardScenarios.RUNNING_WORK)) {
                var epic = epic(engine);
                assertEquals(rowsWithStatus(epic, "shipped"), epic.landings(), "landings");
            }
        }

        @Test
        @DisplayName("the epic list's running count is the epic resource's running count")
        void listAgreesWithTheResource() throws Exception {
            try (var engine = engine(StandardScenarios.RUNNING_WORK)) {
                var epic = epic(engine);
                var listed = JsonTree.integer(epicListItem(engine, epic.epicId()), "running_plans_count");
                assertEquals(epic.running(), listed, "running_plans_count");
            }
        }

        @Test
        @DisplayName("the long-list close-up derives its workstream rows and running count from the overview plan list")
        void longListDerivesRowsAndRunningFromOverviewPlans() throws Exception {
            try (var engine = engine(StandardScenarios.RUNNING_WORK)) {
                engine.goToState("work.long-list");
                var detail = ProjectDetailResponse.fromMap(get(engine, "/api/v1/projects/pm-mcp-clients"));
                var listedEpic = detail.epics().stream()
                        .filter(entry -> "relay-hardening".equals(entry.epicId()))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("project detail omits relay-hardening"));
                var resource = EpicResource.fromJson(body(engine, "/api/v1/epics/relay-hardening"));
                var planProcess = JsonTree.asObject(JsonTree.parse(body(engine, "/api/v1/plans/long-plan-01/process")));
                var rows = resource.workstreams().stream()
                        .flatMap(stream -> stream.rows().stream())
                        .toList();
                var runningRows = rows.stream().filter(row -> "running".equals(row.status())).count();
                assertAll(
                        () -> assertEquals(listedEpic.plans().size(), rows.size(), "workstream rows"),
                        () -> assertEquals(runningRows, (long) resource.running(), "resource running count"),
                        () -> assertEquals(runningRows, (long) listedEpic.runningPlansCount(),
                                "overview running count"),
                        () -> assertEquals(30, rows.size(), "long-list rows"),
                        () -> assertEquals(25L, runningRows, "long-list running rows"),
                        () -> assertEquals("long-plan-01", JsonTree.string(planProcess, "plan_id"),
                                "the listed plan resolves to its process"),
                        () -> assertEquals("relay-hardening",
                                JsonTree.string(JsonTree.asObject(planProcess.get("epic")), "epic_id"),
                                "the nested plan carries its enclosing epic"));
            }
        }

        @Test
        @DisplayName("the fully-onboarded fixture agrees on running and paused counts across epic resource, epic list, and project detail")
        void fullyOnboardedListAgreesWithItsRows() throws Exception {
            try (var engine = engine(StandardScenarios.FULLY_ONBOARDED)) {
                var epic = epic(engine);
                var listed = JsonTree.integer(epicListItem(engine, epic.epicId()), "running_plans_count");
                var detail = ProjectDetailResponse.fromJson(body(engine, "/api/v1/projects/pm-mcp-clients"));
                var detailEpic = detail.epics().stream()
                        .filter(entry -> epic.epicId().equals(entry.epicId()))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("project detail omits " + epic.epicId()));
                var detailRunning = detail.plans().stream()
                        .filter(plan -> epic.epicId().equals(plan.epicId()) && "running".equals(plan.phaseState()))
                        .count();
                var detailPaused = detail.plans().stream()
                        .filter(plan -> epic.epicId().equals(plan.epicId()) && "paused".equals(plan.phaseState()))
                        .count();
                var nestedRunning = detailEpic.plans().stream()
                        .filter(plan -> "running".equals(plan.phaseState()))
                        .count();

                assertEquals(1, rowsWithStatus(epic, "running"),
                        "the epic resource must draw one running plan");
                assertEquals(2, rowsWithStatus(epic, "paused"),
                        "the epic resource must draw two paused plans");
                assertEquals(1L, detailRunning,
                        "the project detail top-level rows must draw one running plan for the epic");
                assertEquals(1L, detailPaused,
                        "the project detail top-level rows must draw one paused plan for the epic");
                assertEquals(1L, nestedRunning,
                        "the project detail nested epic.plans must draw one running plan");
                assertEquals(rowsWithStatus(epic, "running"), epic.running(),
                        "the epic resource's own running count");
                assertEquals(epic.running(), listed, "/api/v1/epics running_plans_count");
                assertEquals(epic.running(), detailEpic.runningPlansCount(),
                        "/api/v1/projects/pm-mcp-clients epic running_plans_count");
            }
        }
    }

    @Nested
    @DisplayName("The findings register")
    class Findings {

        @Test
        @DisplayName("the epic's findings counts are the register's item states")
        void countsAreTheRegisterItemStates() throws Exception {
            try (var engine = engine(StandardScenarios.RUNNING_WORK)) {
                var epic = epic(engine);
                var review = ReviewResource.fromJson(body(engine,
                        "/api/v1/epics/relay-hardening/registers/findings"));
                var states = review.items().stream().map(item -> item.disposition().value()).toList();
                assertEquals(countOf(states, "new"), epic.findings().newCount(), "new");
                assertEquals(countOf(states, "open"), epic.findings().open(), "open");
                assertEquals(countOf(states, "kept"), epic.findings().kept(), "kept");
            }
        }
    }

    @Nested
    @DisplayName("The role counts")
    class Roles {

        @Test
        @DisplayName("the completed roles step names the number the machine settings show")
        void stepSummaryNamesTheSettingsNumber() throws Exception {
            try (var engine = engine(StandardScenarios.ONBOARDING)) {
                engine.goToState("settings.record");
                var state = get(engine, "/api/v1/onboarding/state");
                var summaries = JsonTree.object(state, "step_summaries");
                assertNotNull(summaries);
                var step = String.valueOf(summaries.get(String.valueOf(OnboardingAspect.ROLES.step())));
                var settings = get(engine, "/api/v1/machine/settings");
                var roles = aspect(settings, "roles");
                assertNotNull(roles);
                assertEquals(leadingNumber(JsonTree.string(roles, "summary")), leadingNumber(step));
            }
        }

        @Test
        @DisplayName("the figures beside an aspect's sentence are the ones the sentence names")
        void aspectValuesAgreeWithTheSentence() throws Exception {
            try (var engine = engine(StandardScenarios.ONBOARDING)) {
                var settings = get(engine, "/api/v1/machine/settings");
                var roles = aspect(settings, "roles");
                var roleValues = JsonTree.object(roles, "values");
                assertNotNull(roleValues, "the roles aspect carries its figures");
                assertEquals(leadingNumber(JsonTree.string(roles, "summary")),
                        String.valueOf(JsonTree.integer(roleValues, "role_count")));
                var models = aspect(settings, "catalogue");
                var modelValues = JsonTree.object(models, "values");
                assertNotNull(modelValues, "the models aspect carries its figures");
                assertEquals(leadingNumber(JsonTree.string(models, "summary")),
                        String.valueOf(JsonTree.integer(modelValues, "model_count")));
            }
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
        @DisplayName("the roles of the settings record offer the steward, as the settings' own state offers its link")
        void theRecordOffersTheStewardTheSettingsStateOffers(String scenarioName) throws Exception {
            try (var engine = engine(scenarioName)) {
                var settings = get(engine, "/api/v1/machine/settings");
                var state = engine.currentScenario().state("settings.choose");
                assertNotNull(state, "settings.choose");
                var offering = new ArrayList<String>();
                for (var element : JsonTree.asArray(settings.get("aspects"))) {
                    var entry = JsonTree.asObject(element);
                    if (entry.get("acts") != null) {
                        offering.add(JsonTree.string(entry, "aspect") + "=" + entry.get("acts"));
                    }
                }

                assertTrue(state.links().containsKey("reconfigure:steward"), state.links().keySet().toString());
                // The record says it on the roles, and on no other aspect: the page reads the offer
                // there, since the state a set-up machine rests in offers the settings only.
                assertEquals(List.of("roles=[steward]"), offering);
            }
        }

        @Test
        @DisplayName("no onboarding state names a role count the machine settings do not")
        void everyStateNamesTheSettingsNumber() throws Exception {
            try (var engine = engine(StandardScenarios.ONBOARDING)) {
                var settings = get(engine, "/api/v1/machine/settings");
                var roles = aspect(settings, "roles");
                assertNotNull(roles);
                var expected = leadingNumber(JsonTree.string(roles, "summary"));
                var named = 0;
                for (var stateId : new TreeSet<>(engine.currentScenario().states().keySet())) {
                    engine.goToState(stateId);
                    var raw = body(engine, "/api/v1/onboarding/state");
                    var at = raw.indexOf(ROLE_COUNT_SUFFIX);
                    while (at > 0) {
                        var end = at;
                        var begin = end;
                        while (begin > 0 && Character.isDigit(raw.charAt(begin - 1))) {
                            begin--;
                        }
                        if (begin < end) {
                            named++;
                            assertEquals(expected, raw.substring(begin, end),
                                    stateId + " names a role count of its own");
                        }
                        at = raw.indexOf(ROLE_COUNT_SUFFIX, at + ROLE_COUNT_SUFFIX.length());
                    }
                }
                assertTrue(named > 0, "no onboarding state names a role count at all");
            }
        }
    }

    @Nested
    @DisplayName("The overview groupings")
    class Overview {

        @Test
        @DisplayName("a project's work counts are the rows its resource lists")
        void projectCountsAreTheRowsItLists() throws Exception {
            try (var engine = engine(StandardScenarios.RUNNING_WORK)) {
                var overview = get(engine, "/api/v1/overview");
                var project = JsonTree.asObject(JsonTree.asArray(overview.get("projects")).getFirst());
                assertNotNull(project);
                var detail = get(engine, "/api/v1/projects/" + JsonTree.string(project, "project_id"));
                assertEquals(size(detail, "plans"), JsonTree.integer(project, "active_plans_count"),
                        "active_plans_count");
                assertEquals(size(detail, "epics"), JsonTree.integer(project, "active_epics_count"),
                        "active_epics_count");
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {StandardScenarios.PROJECTS, StandardScenarios.PROJECTS_AND_START})
        @DisplayName("every project of the projects scenarios lists the rows its counts name")
        void everyListedProjectServesTheRowsItCounts(String scenario) throws Exception {
            try (var engine = engine(scenario)) {
                var projects = JsonTree.asArray(get(engine, "/api/v1/projects").get("projects"));
                assertNotNull(projects);
                var plansListed = 0;
                var epicsListed = 0;
                for (var element : projects) {
                    var project = JsonTree.asObject(element);
                    assertNotNull(project);
                    var id = JsonTree.string(project, "project_id");
                    var detail = ProjectDetailResponse.fromMap(get(engine, "/api/v1/projects/" + id));
                    assertEquals(JsonTree.integer(project, "active_plans_count"), detail.plans().size(),
                            "the plans of " + id);
                    assertEquals(JsonTree.integer(project, "active_epics_count"), detail.epics().size(),
                            "the epics of " + id);
                    plansListed += detail.plans().size();
                    epicsListed += detail.epics().size();
                }
                assertTrue(plansListed > 0, "the scenario lists a project with running plans");
                assertTrue(epicsListed > 0, "the scenario lists a project with a running epic");
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {StandardScenarios.PROJECTS, StandardScenarios.PROJECTS_AND_START})
        @DisplayName("a refused unenrolment leaves the rows it counts")
        void refusedUnenrolmentLeavesTheRowsItCounts(String scenario) throws Exception {
            try (var engine = engine(scenario)) {
                var id = projectWithRunningPlans(engine);

                var refusal = JsonTree.asObject(JsonTree.parse(
                        body(engine, "POST", "/api/v1/projects/" + id + "/unenrol")));
                var detail = get(engine, "/api/v1/projects/" + id);

                assertNotNull(refusal);
                assertEquals("scope_active", JsonTree.string(refusal, "error"));
                assertEquals(JsonTree.integer(refusal, "active_plans"), size(detail, "plans"), "plans of " + id);
                assertEquals(JsonTree.integer(refusal, "active_epics"), size(detail, "epics"), "epics of " + id);
            }
        }

        @Test
        @DisplayName("an unenrolled project is neither listed nor read any more")
        void unenrolledProjectIsGone() throws Exception {
            try (var engine = engine(StandardScenarios.PROJECTS_AND_START)) {
                var id = projectWithoutWork(engine);

                var answer = JsonTree.asObject(JsonTree.parse(
                        body(engine, "POST", "/api/v1/projects/" + id + "/unenrol")));
                var detail = get(engine, "/api/v1/projects/" + id);

                assertNotNull(answer);
                assertEquals("unenrolled", JsonTree.string(answer, "status"));
                assertEquals("project_not_enrolled", JsonTree.string(detail, "error"));
                assertNull(detail.get("plans"), "a project that is gone lists no rows");
                assertTrue(listedProjects(engine).stream()
                                .noneMatch(project -> id.equals(JsonTree.string(project, "project_id"))),
                        id + " is still listed");
            }
        }

        @Test
        @DisplayName("an epic started in the run under a title no fixture lists is one more row and one more count")
        void startedEpicIsCountedAndListed() throws Exception {
            try (var engine = engine(StandardScenarios.PROJECTS_AND_START)) {
                var id = projectWithRunningPlans(engine);
                var before = size(get(engine, "/api/v1/projects/" + id), "epics");
                var title = Generators.letterStrings(8, 16).next();

                body(engine, "POST", "/api/v1/projects/" + id + "/epics/start",
                        JsonTree.write(Map.of("title", title)).getBytes(StandardCharsets.UTF_8));

                var detail = get(engine, "/api/v1/projects/" + id);
                var listed = listedProjects(engine).stream()
                        .filter(project -> id.equals(JsonTree.string(project, "project_id")))
                        .findFirst().orElseThrow();
                var rows = JsonTree.asArray(detail.get("epics"));
                assertNotNull(rows);
                assertAll(
                        () -> assertEquals(before + 1, rows.size(), "the started epic is one more row"),
                        () -> assertTrue(rows.stream().map(JsonTree::asObject)
                                        .anyMatch(row -> row != null && title.equals(JsonTree.string(row, "title"))),
                                "the row carries the title the epic was started under"),
                        () -> assertEquals(rows.size(), JsonTree.integer(detail, "active_epics_count"),
                                "the count of the project's own resource"),
                        () -> assertEquals(rows.size(), JsonTree.integer(listed, "active_epics_count"),
                                "the count of the list"),
                        () -> assertEquals(JsonTree.integer(listed, "active_plans_count"), size(detail, "plans"),
                                "the plans are untouched"));
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {StandardScenarios.PROJECTS, StandardScenarios.PROJECTS_AND_START})
        @DisplayName("a project's rows stand in the one order: what needs the operator first, below an epic too")
        void projectRowsStandInTheOneOrder(String scenario) throws Exception {
            try (var engine = engine(scenario)) {
                var needing = 0;
                for (var project : listedProjects(engine)) {
                    var id = JsonTree.string(project, "project_id");
                    var detail = get(engine, "/api/v1/projects/" + id);
                    needing += assertNeedingRowsFirst(rows(detail, "plans"), "the plans of " + id);
                    assertNeedingRowsFirst(rows(detail, "epics"), "the epics of " + id);
                    for (var epic : rows(detail, "epics")) {
                        assertNeedingRowsFirst(rows(epic, "plans"), "the plans below an epic of " + id);
                    }
                }
                assertTrue(needing > 0, "the scenario lists a plan that needs the operator");
                assertEquals("drop-legacy-api", JsonTree.string(
                                rows(get(engine, "/api/v1/projects/pm-mcp-clients"), "plans").getFirst(), "plan_id"),
                        "the plan that waits for the operator stands before the running one");
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {StandardScenarios.PROJECTS, StandardScenarios.PROJECTS_AND_START})
        @DisplayName("every row a project lists resolves: a plan to its process, an epic to its resource and its process")
        void everyListedRowResolves(String scenario) throws Exception {
            try (var engine = engine(scenario)) {
                var plans = 0;
                var epics = 0;
                for (var project : listedProjects(engine)) {
                    var detail = get(engine, "/api/v1/projects/" + JsonTree.string(project, "project_id"));
                    var planRows = new ArrayList<>(rows(detail, "plans"));
                    for (var epic : rows(detail, "epics")) {
                        assertEpicResolves(engine, epic);
                        planRows.addAll(rows(epic, "plans"));
                        epics++;
                    }
                    for (var plan : planRows) {
                        assertPlanResolves(engine, plan);
                        plans++;
                    }
                }
                assertTrue(plans > 0, "the scenario lists plans");
                assertTrue(epics > 0, "the scenario lists an epic");
            }
        }

        @Test
        @DisplayName("a released project of the projects scenario lists no rows any more")
        void releasedProjectListsNoRows() throws Exception {
            try (var engine = engine(StandardScenarios.PROJECTS_AND_START)) {
                var reason = Generators.letterStrings(4, 12).next();
                body(engine, "POST", "/api/v1/projects/pm-mcp-clients/release",
                        JsonTree.write(Map.of("reason", reason)).getBytes(StandardCharsets.UTF_8));

                var detail = get(engine, "/api/v1/projects/pm-mcp-clients");

                assertEquals(0, size(detail, "plans"), "plans");
                assertEquals(0, size(detail, "epics"), "epics");
            }
        }
    }

    /** @return the rows a resource lists under a member, none where it lists none */
    private static List<Map<String, Object>> rows(Map<String, Object> resource, String member) {
        var listed = new ArrayList<Map<String, Object>>();
        var elements = JsonTree.asArray(resource.get(member));
        for (var element : elements != null ? elements : List.of()) {
            var row = JsonTree.asObject(element);
            assertNotNull(row, member);
            listed.add(row);
        }
        return listed;
    }

    /** @return how many of the rows need the operator, none of which stands below one that does not */
    private static int assertNeedingRowsFirst(List<Map<String, Object>> rows, String what) {
        var needing = 0;
        var passedOne = false;
        for (var row : rows) {
            var count = JsonTree.integer(row, "needs_operator_count");
            var needs = count != null && count > 0;
            assertTrue(!needs || !passedOne,
                    what + ": a row that needs the operator stands below one that does not");
            passedOne = passedOne || !needs;
            needing += needs ? 1 : 0;
        }
        return needing;
    }

    private void assertPlanResolves(MockRuntimeEngine engine, Map<String, Object> row) throws IOException {
        var id = JsonTree.string(row, "plan_id");
        var process = get(engine, "/api/v1/plans/" + id + "/process");
        assertAll("the plan " + id,
                () -> assertNull(process.get("error"), "the process of " + id),
                () -> assertEquals(id, JsonTree.string(process, "plan_id")),
                () -> assertEquals(JsonTree.string(row, "title"), JsonTree.string(process, "title")),
                () -> assertEquals(JsonTree.string(row, "phase_state"), JsonTree.string(process, "phase_state")));
    }

    private void assertEpicResolves(MockRuntimeEngine engine, Map<String, Object> row) throws IOException {
        var id = JsonTree.string(row, "epic_id");
        var resource = get(engine, "/api/v1/epics/" + id);
        var process = get(engine, "/api/v1/epics/" + id + "/process");
        assertAll("the epic " + id,
                () -> assertNull(resource.get("error"), "the resource of " + id),
                () -> assertEquals(id, JsonTree.string(resource, "epic_id")),
                () -> assertNull(process.get("error"), "the process of " + id),
                () -> assertEquals(id, JsonTree.string(process, "epic_id")),
                () -> assertEquals(JsonTree.string(row, "title"), JsonTree.string(process, "title")));
    }

    private List<Map<String, Object>> listedProjects(MockRuntimeEngine engine) throws IOException {
        var projects = JsonTree.asArray(get(engine, "/api/v1/projects").get("projects"));
        assertNotNull(projects);
        var listed = new ArrayList<Map<String, Object>>();
        for (var element : projects) {
            var project = JsonTree.asObject(element);
            assertNotNull(project);
            listed.add(project);
        }
        return listed;
    }

    private String projectWithRunningPlans(MockRuntimeEngine engine) throws IOException {
        return projectCounting(engine, true);
    }

    private String projectWithoutWork(MockRuntimeEngine engine) throws IOException {
        return projectCounting(engine, false);
    }

    /** The first enrolled project that runs plans, or the first that runs nothing and is not released. */
    private String projectCounting(MockRuntimeEngine engine, boolean running) throws IOException {
        for (var project : listedProjects(engine)) {
            var plans = JsonTree.integer(project, "active_plans_count");
            var epics = JsonTree.integer(project, "active_epics_count");
            var released = Boolean.TRUE.equals(project.get("is_released"));
            var runs = plans != null && plans > 0;
            var idle = plans != null && plans == 0 && epics != null && epics == 0 && !released;
            if (running ? runs : idle) {
                return Objects.requireNonNull(JsonTree.string(project, "project_id"));
            }
        }
        throw new AssertionError("the scenario lists no such project");
    }

    private void assertCleanupAgrees(MockRuntimeEngine engine, String path) throws IOException {
        var job = get(engine, path);
        var summary = JsonTree.object(job, "summary");
        assertNotNull(summary);
        var items = JsonTree.asArray(job.get("project_items"));
        assertNotNull(items);
        var plans = 0;
        var epics = 0;
        var logs = 0;
        var reports = 0;
        var bytes = 0L;
        for (var element : items) {
            var item = JsonTree.asObject(element);
            assertNotNull(item);
            plans += JsonTree.integer(item, "plans_count");
            epics += JsonTree.integer(item, "epics_count");
            logs += JsonTree.integer(item, "logs_count");
            reports += JsonTree.integer(item, "read_reports_count");
            bytes += JsonTree.number(item, "total_bytes").longValue();
        }
        assertEquals(JsonTree.integer(summary, "plans_count"), plans, "plans_count");
        assertEquals(JsonTree.integer(summary, "epics_count"), epics, "epics_count");
        assertEquals(JsonTree.integer(summary, "logs_count"), logs, "logs_count");
        assertEquals(JsonTree.integer(summary, "reports_count"), reports, "reports_count");
        assertEquals(JsonTree.number(summary, "freed_bytes").longValue(), bytes, "freed_bytes");
    }

    private EpicResource epic(MockRuntimeEngine engine) throws IOException {
        return EpicResource.fromJson(body(engine, "/api/v1/epics/relay-hardening"));
    }

    private Map<String, Object> epicListItem(MockRuntimeEngine engine, String epicId)
            throws IOException {
        var list = JsonTree.asArray(get(engine, "/api/v1/epics").get("epics"));
        assertNotNull(list);
        for (var element : list) {
            var item = JsonTree.asObject(element);
            if (item != null && epicId.equals(epicIdOf(item))) {
                return item;
            }
        }
        throw new AssertionError("The epic list names no " + epicId);
    }

    private static Map<String, Object> aspect(Map<String, Object> settings, String aspect) {
        var aspects = JsonTree.asArray(settings.get("aspects"));
        assertNotNull(aspects);
        for (var element : aspects) {
            var entry = JsonTree.asObject(element);
            if (entry != null && aspect.equals(JsonTree.string(entry, "aspect"))) {
                return entry;
            }
        }
        throw new AssertionError("The machine settings name no " + aspect + " aspect");
    }

    private static String epicIdOf(Map<String, Object> item) {
        var epicId = JsonTree.string(item, "epic_id");
        return epicId != null ? epicId : JsonTree.string(item, "id");
    }

    private static int rowsWithStatus(EpicResource epic, String status) {
        var count = 0;
        for (var workstream : epic.workstreams()) {
            for (var row : workstream.rows()) {
                if (status.equals(row.status())) {
                    count++;
                }
            }
        }
        return count;
    }

    private static int countOf(List<String> states, String state) {
        return (int) states.stream().filter(state::equals).count();
    }

    private static int size(Map<String, Object> map, String member) {
        var list = JsonTree.asArray(map.get(member));
        assertNotNull(list);
        return list.size();
    }

    private static String leadingNumber(String text) {
        assertNotNull(text);
        var end = 0;
        while (end < text.length() && Character.isDigit(text.charAt(end))) {
            end++;
        }
        assertTrue(end > 0, "no number in: " + text);
        return text.substring(0, end);
    }

    private MockRuntimeEngine engine(String scenarioName) {
        var registry = new ScenarioRegistry();
        return new MockRuntimeEngine(registry, registry.resolve(scenarioName), runtimeToken, deviceSecret);
    }

    private Map<String, Object> get(MockRuntimeEngine engine, String path) throws IOException {
        return JsonTree.asObject(JsonTree.parse(body(engine, path)));
    }

    private String body(MockRuntimeEngine engine, String path) throws IOException {
        return body(engine, "GET", path);
    }

    private String body(MockRuntimeEngine engine, String method, String path) throws IOException {
        return body(engine, method, path, new byte[0]);
    }

    private String body(MockRuntimeEngine engine, String method, String path, byte[] payload)
            throws IOException {
        var request = new MockHttpRequest(method, path, Map.of("Authorization", auth), payload,
                System.nanoTime());
        var out = new ByteArrayOutputStream();
        engine.dispatch(request, new MockHttpResponse(out), false);
        var raw = out.toString(StandardCharsets.UTF_8);
        var split = raw.indexOf("\r\n\r\n");
        assertTrue(split >= 0, "no response body for " + path);
        return raw.substring(split + 4);
    }

    private static List<Map<String, Object>> itemsOf(Map<String, Object> job) {
        var projectItems = JsonTree.asArray(job.get("project_items"));
        assertNotNull(projectItems);
        var out = new ArrayList<Map<String, Object>>();
        for (var element : projectItems) {
            var item = JsonTree.asObject(element);
            assertNotNull(item);
            out.addAll(items(item));
        }
        return out;
    }

    private static List<Map<String, Object>> items(Map<String, Object> projectItem) {
        var list = JsonTree.asArray(projectItem.get("items"));
        assertNotNull(list);
        var out = new ArrayList<Map<String, Object>>();
        for (var element : list) {
            var item = JsonTree.asObject(element);
            assertNotNull(item);
            out.add(item);
        }
        return out;
    }
}
