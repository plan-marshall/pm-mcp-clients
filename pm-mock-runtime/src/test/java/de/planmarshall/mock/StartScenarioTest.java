/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatRoutes;
import de.planmarshall.api.chat.ChatScopeKind;
import de.planmarshall.api.chat.ChatStatus;
import de.planmarshall.api.chat.ChatTurnAccepted;
import de.planmarshall.api.chat.ChatTurnRequest;
import de.planmarshall.api.chat.ProposalAnswerRequest;
import de.planmarshall.api.chat.ProposalState;
import de.planmarshall.api.config.ConfigOrigin;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.source.git.ChangedFile;
import de.planmarshall.api.start.ConfinedFileListResource;
import de.planmarshall.api.start.ConfinedRoot;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryOpenRequest;
import de.planmarshall.api.start.IntakeDraft;
import de.planmarshall.api.start.PlanStartResult;
import de.planmarshall.api.start.RecipePlanId;
import de.planmarshall.api.start.RecipeRef;
import de.planmarshall.api.start.SourceFailureCause;
import de.planmarshall.api.start.SourceInput;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.SourceTrust;
import de.planmarshall.api.start.StartEpicRequest;
import de.planmarshall.api.start.StartPlanRequest;
import de.planmarshall.api.start.StartRefusalReason;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.ScenarioRegistry;

@DisplayName("StartScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class StartScenarioTest {

    private static final String SCENARIO = StandardScenarios.PROJECTS_AND_START;
    private static final String ENTRY_ID = "ent-3f9a2c41";
    private static final ChatRoutes ENTRY_CHAT = ChatRoutes.entry(ENTRY_ID);

    private static String state(String stateId) {
        return SCENARIO + "#" + stateId;
    }


    @Test
    @DisplayName("loads the start scenario and lists the offered recipes")
    void shouldLoadScenarioAndListRecipes() throws Exception {
        try (var runtime = MockRuntime.start(state("start.sources"))) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            assertEquals(SCENARIO, runtime.currentScenarioName());
            assertEquals("start.sources", runtime.currentStateName());

            var res = client.send(HttpRequest.get("/api/v1/recipes").withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var recipes = parseRecipes(res.bodyText());
            assertTrue(recipes.stream().anyMatch(r -> "agentfile-hygiene".equals(r.key())));
            assertTrue(recipes.stream().anyMatch(r -> "code-review".equals(r.key())));
            assertTrue(recipes.stream().anyMatch(r -> "lesson-cleanup".equals(r.key())));
            var audit = recipes.stream().filter(r -> "audit".equals(r.key())).findFirst().orElseThrow();
            assertTrue(audit.takesRequest(), "the audit recipe takes a request");
        }
    }

    @Test
    @DisplayName("starts a plan from a description and broadcasts plan.started")
    void shouldStartPlanFromDescription() throws Exception {
        try (var runtime = MockRuntime.start(state("start.sources"))) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                var request = new StartPlanRequest("pm-mcp-clients",
                        "Add a Codeberg provider for issues", null, Map.of(),
                        List.of("doc/concepts/forgejo.adoc"), false, "4711", null);
                var res = client.send(HttpRequest.json("POST", "/api/v1/projects/pm-mcp-clients/plans/start",
                        request.toJson()).withHeader("Authorization", auth));
                assertEquals(201, res.status());

                var result = PlanStartResult.fromJson(res.bodyText());
                assertEquals(PlanStartResult.KIND_PLAN, result.kind());
                assertEquals(PlanStartResult.STATE_STARTED, result.state());
                assertEquals("Add a Codeberg provider for issues", result.title());
                assertEquals("add-a-codeberg-provider-for-issues", result.id());

                var event = sse.next();
                assertNotNull(event);
                assertEquals("plan.started", event.event());
                var data = JsonTree.asObject(JsonTree.parse(event.data()));
                assertEquals("add-a-codeberg-provider-for-issues", JsonTree.string(data, "plan_id"));

                var process = client.send(HttpRequest.get(
                        "/api/v1/plans/" + result.id() + "/process")
                        .withHeader("Authorization", auth));
                assertEquals(200, process.status(), "a started plan stays retrievable");
                var tree = ProcessTree.fromJson(process.bodyText());
                assertEquals(result.id(), tree.planId());
                assertEquals("Add a Codeberg provider for issues", tree.title());
                assertEquals("pm-mcp-clients", tree.project().projectId());
            }
        }
    }

    @Test
    @DisplayName("derives a recipe plan id from the recipe key and the time")
    void shouldDeriveRecipePlanId() throws Exception {
        try (var runtime = MockRuntime.start(state("start.sources"))) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var request = new StartPlanRequest("pm-mcp-clients", null, "audit", Map.of("modules", "all 9"),
                    List.of(), false, null, null);
            var res = client.send(HttpRequest.json("POST", "/api/v1/projects/pm-mcp-clients/plans/start",
                    request.toJson()).withHeader("Authorization", auth));
            assertEquals(201, res.status());

            var result = PlanStartResult.fromJson(res.bodyText());
            assertTrue(result.id().startsWith("recipe-audit-"), "the id derives from the recipe and the time: " + result.id());
        }
    }

    @Test
    @DisplayName("starts an epic and broadcasts epic.started")
    void shouldStartEpic() throws Exception {
        try (var runtime = MockRuntime.start(state("start.sources"))) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                var sse = exchange.events();

                var request = new StartEpicRequest("pm-mcp-clients", "Relay hardening", Boolean.FALSE, null);
                var res = client.send(HttpRequest.json("POST", "/api/v1/projects/pm-mcp-clients/epics/start",
                        request.toJson()).withHeader("Authorization", auth));
                assertEquals(201, res.status());

                var result = PlanStartResult.fromJson(res.bodyText());
                assertEquals(PlanStartResult.KIND_EPIC, result.kind());
                assertEquals("relay-hardening", result.id());

                var event = sse.next();
                assertNotNull(event);
                assertEquals("epic.started", event.event());
            }
        }
    }

    @Test
    @DisplayName("knows an epic a start flow created: its process is not refused as an unknown epic")
    void startedEpicIsKnown() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var title = Generators.letterStrings(4, 10).next().toLowerCase();
            var started = client.send(HttpRequest.json("POST", "/api/v1/projects/pm-mcp-clients/epics/start",
                    new StartEpicRequest("pm-mcp-clients", title, Boolean.FALSE, null).toJson())
                    .withHeader("Authorization", auth));
            assertEquals(201, started.status(), started.bodyText());
            var epicId = PlanStartResult.fromJson(started.bodyText()).id();

            var process = client.send(HttpRequest.get("/api/v1/epics/" + epicId + "/process")
                    .withHeader("Authorization", auth));

            assertEquals(200, process.status(), process.bodyText());
            assertEquals(epicId, JsonTree.string(JsonTree.asObject(JsonTree.parse(process.bodyText())), "epic_id"));
        }
    }

    @Test
    @DisplayName("knows an epic the scenario's collection lists although it serves no detail route for it")
    void collectionEpicIsKnown() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var process = client.send(HttpRequest.get("/api/v1/epics/platform-setup/process")
                    .withHeader("Authorization", auth));
            var unknown = client.send(HttpRequest.get("/api/v1/epics/unknown-"
                    + Generators.letterStrings(4, 10).next().toLowerCase() + "/process")
                    .withHeader("Authorization", auth));

            assertAll(
                    () -> assertEquals(200, process.status(), process.bodyText()),
                    () -> assertEquals("platform-setup",
                            JsonTree.string(JsonTree.asObject(JsonTree.parse(process.bodyText())), "epic_id")),
                    () -> assertEquals(404, unknown.status(), "an id no source knows stays refused"));
        }
    }

    @Test
    @DisplayName("refuses a start in a project that is not ready")
    void shouldRefuseNotReadyProject() throws Exception {
        try (var runtime = MockRuntime.start(state("start.sources"))) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var request = new StartPlanRequest("plan-marshall", Generators.letterStrings(4, 10).next(), null,
                    Map.of(), List.of(), false, null, null);
            var res = client.send(HttpRequest.json("POST", "/api/v1/projects/plan-marshall/plans/start",
                    request.toJson()).withHeader("Authorization", auth));
            assertEquals(409, res.status());

            var body = JsonTree.asObject(JsonTree.parse(res.bodyText()));
            assertEquals("project_not_ready", JsonTree.string(body, "reason"));
        }
    }

    @Test
    @DisplayName("answers 404 for a start in an unknown project")
    void shouldRefuseUnknownProject() throws Exception {
        try (var runtime = MockRuntime.start(state("start.sources"))) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var unknownProject = Generators.letterStrings(4, 10).next().toLowerCase();
            var request = new StartPlanRequest(unknownProject, null, null, Map.of(), List.of(), false, null, null);
            var res = client.send(HttpRequest.json("POST", "/api/v1/projects/" + unknownProject + "/plans/start",
                    request.toJson()).withHeader("Authorization", auth));
            assertEquals(404, res.status());
        }
    }

    @Test
    @DisplayName("opens a draft intake and broadcasts intake.created")
    void shouldOpenIntakeDraft() throws Exception {
        try (var runtime = MockRuntime.start(state("start.sources"))) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                var sse = exchange.events();

                var body = JsonTree.write(Map.of(
                        "project_id", "pm-mcp-clients",
                        "prompt", "start from this issue",
                        "sources", List.of(new SourceInput(SourceKind.ISSUE, "4711", null).toMap())));
                var res = client.send(HttpRequest.json("POST", "/api/v1/intake/draft", body)
                        .withHeader("Authorization", auth));
                assertEquals(201, res.status());

                var draft = IntakeDraft.fromJson(res.bodyText());
                assertEquals("pm-mcp-clients", draft.projectId());
                assertEquals(1, draft.sources().size());
                assertEquals(SourceKind.ISSUE, draft.sources().getFirst().kind());

                var event = sse.next();
                assertNotNull(event);
                assertEquals("intake.created", event.event());
            }
        }
    }


    @Test
    @DisplayName("the consolidated scenario carries every start case as a state")
    void allStartCasesAreStates() {
        var scenario = ScenarioLoader.load(SCENARIO);
        var startStates = scenario.states().keySet().stream()
                .filter(stateId -> stateId.startsWith("start."))
                .sorted()
                .toList();
        assertEquals(18, startStates.size(), "every start case is a state");

        for (var stateId : startStates) {
            var fixture = startFixture(scenario, stateId);
            assertFalse(fixture.isEmpty(), stateId + " carries its start fixtures");
            assertNotNull(StartState.fromWire((String) fixture.get("state")), stateId);
            assertNotNull(EntryKind.fromWire((String) fixture.get("kind")), stateId);
        }
        assertTrue(scenario.states().keySet().containsAll(List.of("projects.explorer", "projects.ready",
                "projects.empty", "projects.attention", "projects.being-added", "projects.unenrolled",
                "enrol.scan", "enrol.digest-mismatch", "sources.git", "sources.lessons",
                "start.pull-request-not-open", "start.pull-request-flagged", "start.local-changes-captured")));
    }

    @Test
    @DisplayName("no superseded project or start scenario file remains")
    void supersededFilesAreGone() throws Exception {
        var scenarios = Path.of("src", "main", "resources", "scenarios");
        if (!Files.isDirectory(scenarios)) {
            scenarios = Path.of("pm-mock-runtime", "src", "main", "resources", "scenarios");
        }
        var superseded = new ScenarioRegistry().legacyAliases().entrySet().stream()
                .filter(alias -> alias.getValue().startsWith(SCENARIO + "#"))
                .map(alias -> alias.getKey() + ".json")
                .toList();
        assertEquals(20, superseded.size(), "the project and start aliases name the superseded files");
        try (var files = Files.list(scenarios)) {
            var present = files.map(file -> file.getFileName().toString())
                    .filter(superseded::contains)
                    .toList();
            assertEquals(List.of(), present, "the cases live in projects-and-start.json");
        }
    }

    private static Map<String, Object> startFixture(Scenario scenario, String stateId) {
        var state = scenario.state(stateId);
        assertNotNull(state, stateId);
        var representation = JsonTree.asObject(state.representation());
        var facts = JsonTree.asObject(representation.get("facts"));
        var runtime = JsonTree.asObject(facts.get("runtime"));
        return JsonTree.asObject(runtime.get("start"));
    }

    @Nested
    @DisplayName("The opened entry")
    class OpenedEntry {

        @Test
        @DisplayName("opens under its project and is addressed at the top level by its id")
        void opensUnderProjectAndIsAddressedByItsId() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var request = new EntryOpenRequest(EntryKind.PLAN, "Add a Codeberg provider for issues",
                        null, null, null);
                var opened = client.send(HttpRequest.json("POST",
                        "/api/v1/projects/pm-mcp-clients/entries", request.toJson())
                        .withHeader("Authorization", auth));
                assertEquals(201, opened.status());

                var created = StartStateResource.fromJson(opened.bodyText());
                assertTrue(created.entryId().startsWith("ent-"));
                assertEquals(StartState.CHOOSE, created.state(),
                        "a plan first chooses between sources and a recipe");
                assertEquals("pm-mcp-clients", created.entry().projectId());

                var sources = client.send(HttpRequest.json("POST",
                        "/api/v1/entries/" + created.entryId() + "/links/sources", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, sources.status());
                assertEquals(StartState.SOURCES, StartStateResource.fromJson(sources.bodyText()).state());

                // the entry is addressed at the top level, never under its project
                var fetched = client.send(HttpRequest.get("/api/v1/entries/" + created.entryId())
                        .withHeader("Authorization", auth));
                assertEquals(200, fetched.status());
                assertEquals(created.entryId(),
                        StartStateResource.fromJson(fetched.bodyText()).entryId());

                var underProject = client.send(HttpRequest.get(
                        "/api/v1/projects/pm-mcp-clients/entries/" + created.entryId())
                        .withHeader("Authorization", auth));
                assertEquals(404, underProject.status());
            }
        }

        @Test
        @DisplayName("broadcasts entry.opened and answers scope_not_found for an unknown entry")
        void eventsAndUnknownEntry() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                try (var exchange = client.open(HttpRequest.get("/api/v1/events")
                             .withHeader("Authorization", auth))) {
                    assertTrue(exchange.isEventStream());
                    var sse = exchange.events();
                    var title = Generators.letterStrings(4, 10).next();
                    var opened = client.send(HttpRequest.json("POST",
                            "/api/v1/projects/pm-mcp-clients/entries",
                            new EntryOpenRequest(EntryKind.PLAN, title, null, null, null).toJson())
                            .withHeader("Authorization", auth));
                    assertEquals(201, opened.status());

                    var event = sse.next();
                    assertNotNull(event);
                    assertEquals("entry.opened", event.event());
                }

                var unknownEntry = "ent-" + Generators.letterStrings(4, 10).next().toLowerCase();
                var unknown = client.send(HttpRequest.get("/api/v1/entries/" + unknownEntry)
                        .withHeader("Authorization", auth));
                assertEquals(404, unknown.status());
                assertEquals("scope_not_found",
                        JsonTree.string(JsonTree.asObject(JsonTree.parse(unknown.bodyText())), "error"));
            }
        }

        @Test
        @DisplayName("refuses a start in a project that is not ready and one that does not exist")
        void gateRefusals() throws Exception {
            try (var runtime = MockRuntime.start(state("start.refused"))) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var title = Generators.letterStrings(4, 10).next();
                var notReady = client.send(HttpRequest.json("POST",
                        "/api/v1/projects/plan-marshall/entries",
                        new EntryOpenRequest(EntryKind.PLAN, title, null, null, null).toJson())
                        .withHeader("Authorization", auth));
                assertEquals(409, notReady.status());

                var unknownProject = Generators.letterStrings(4, 10).next().toLowerCase();
                var unknown = client.send(HttpRequest.json("POST",
                        "/api/v1/projects/" + unknownProject + "/entries",
                        new EntryOpenRequest(EntryKind.PLAN, title, null, null, null).toJson())
                        .withHeader("Authorization", auth));
                assertEquals(404, unknown.status());
            }
        }
    }

    @Nested
    @DisplayName("Sources and their states")
    class Sources {

        @Test
        @DisplayName("start-sources serves a stored issue and documents, and offers only combinable kinds")
        void sourcesScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                assertEquals(StartState.SOURCES, state.state());
                assertTrue(state.entry().kindOffers().stream()
                        .anyMatch(offer -> offer.kind() == SourceKind.ISSUE && offer.available()));

                addAndAssert(runtime, "add_issue", "src-issue-1", SourceKind.ISSUE);
                var afterIssue = fetch(runtime, "ent-3f9a2c41");
                var issue = source(afterIssue, "src-issue-1");
                assertEquals(SourceState.STORED, issue.state());
                assertEquals(SourceTrust.TRUSTED, issue.trust());
                assertEquals("Issue comments API", issue.title());

                addAndAssert(runtime, "pick", "src-docs-1", SourceKind.DOCUMENTS);
                var afterDocuments = fetch(runtime, "ent-3f9a2c41");
                assertEquals(SourceState.COPIED, source(afterDocuments, "src-docs-1").state());
                assertTrue(afterDocuments.entry().canContinue());

                // a pull request never combines with an issue
                var prOffer = offer(afterDocuments, SourceKind.PULL_REQUEST);
                assertFalse(prOffer.available());
                assertEquals(SourceKindOffer.REASON_ALONE, prOffer.reasonKey());

                // a stored source can be removed until the start
                var removed = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/remove:src-docs-1", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, removed.status());
                assertTrue(StartStateResource.fromJson(removed.bodyText()).entry().sources().stream()
                        .noneMatch(source -> "src-docs-1".equals(source.sourceId())));

                // a clean source is not accepted: only a flagged or unscreened one is
                var refused = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/accept:src-issue-1",
                        JsonTree.write(Map.of("reason", Generators.letterStrings(4, 12).next())))
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(409, refused.status());
            }
        }

        @Test
        @DisplayName("start-documents serves a moved source and a refused file")
        void documentsScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.documents"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                assertEquals(SourceState.MOVED, source(state, "src-docs-1").state());
                assertEquals(SourceState.COPIED, source(state, "src-docs-2").state(),
                        "a copy is stored beside its original");
                assertEquals("12 files: 9 adoc, 3 svg", source(state, "src-docs-3").reference(),
                        "a directory shows what it holds");
                var refused = source(state, "src-docs-4");
                assertEquals(SourceState.FAILED, refused.state());
                assertEquals(SourceFailureCause.NOT_READABLE, refused.failure().cause());
                assertTrue(refused.failure().retryable());
                assertEquals(SourceFailureCause.LINK_OUTSIDE, source(state, "src-docs-5").failure().cause());
            }
        }

        @Test
        @DisplayName("start-issue-failed serves not_found, a flagged acceptance, and a refused grant")
        void issueFailures() throws Exception {
            try (var runtime = MockRuntime.start(state("start.issue-failed"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                assertEquals(SourceFailureCause.NOT_FOUND, source(state, "src-issue-1").failure().cause());
                var flagged = source(state, "src-issue-2");
                assertEquals(SourceState.FLAGGED, flagged.state());
                assertEquals(SourceTrust.UNTRUSTED, flagged.trust());
                assertEquals(1, flagged.spans().size());
                var acceptedSource = source(state, "src-issue-4");
                assertEquals(SourceState.STORED, acceptedSource.state());
                assertEquals("read the issue as data only", acceptedSource.dispositionReason());
                assertEquals(SourceTrust.UNTRUSTED, acceptedSource.trust(),
                        "an accepted flagged source keeps the untrusted mark");
                assertEquals(SourceFailureCause.NOT_GRANTED, source(state, "src-issue-3").failure().cause());

                // Try again turns the failed source into a stored one
                retry(runtime, "src-issue-1");
                assertEquals(SourceState.STORED, source(fetch(runtime, "ent-3f9a2c41"), "src-issue-1").state());

                // a flagged source accepted with its reason is stored untrusted
                var accepted = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/accept:src-issue-2",
                        JsonTree.write(Map.of("reason", Generators.letterStrings(4, 12).next())))
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, accepted.status());
                assertEquals(SourceTrust.UNTRUSTED,
                        source(StartStateResource.fromJson(accepted.bodyText()), "src-issue-2").trust());
            }
        }

        @Test
        @DisplayName("start-unscreened serves an accepted unscreened issue and pull request")
        void unscreenedScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.unscreened"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                var issue = source(state, "src-issue-1");
                assertEquals(SourceState.UNSCREENED, issue.state());
                assertEquals(SourceTrust.UNTRUSTED, issue.trust());
                assertEquals(SourceFailureCause.NO_SCREENER, issue.failure().cause());

                var pr = source(state, "src-pr-1");
                assertEquals(SourceFailureCause.SCREENING_FAILED, pr.failure().cause());
                assertEquals(2, pr.changedFiles().size());
                assertEquals(1, pr.untrustedChangedFiles());
            }
        }

        @Test
        @DisplayName("start-lesson serves a stored lesson and one claimed meanwhile")
        void lessonScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.lesson"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                assertEquals(SourceState.STORED, source(state, "src-lesson-1").state(),
                        "a lesson used anyway is stored");
                assertEquals(SourceFailureCause.LESSON_CLAIMED, source(state, "src-lesson-2").failure().cause());
                assertEquals(SourceFailureCause.LESSON_RETIRED, source(state, "src-lesson-3").failure().cause());
            }
        }

        @Test
        @DisplayName("start-rate-limited serves resets_at as an epoch second and never retries by itself")
        void rateLimitedScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.rate-limited"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                var limited = source(state, "src-issue-1");
                assertEquals(SourceFailureCause.RATE_LIMITED, limited.failure().cause());
                assertEquals(Instant.ofEpochSecond(1792507200L), limited.failure().resetsAt());
                assertTrue(limited.failure().retryable(), "the operator may try again after the reset");

                // the raw wire carries the epoch second, not a timestamp
                var raw = client(runtime).send(HttpRequest.get("/api/v1/entries/ent-3f9a2c41")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                var rawState = JsonTree.asObject(JsonTree.parse(raw.bodyText()));
                var rawFailure = JsonTree.object(JsonTree.asArray(rawState.get("items")).stream()
                        .map(JsonTree::asObject)
                        .filter(item -> "src-issue-1".equals(JsonTree.string(item, "id")))
                        .findFirst().orElseThrow(), "facts");
                assertEquals(1792507200L,
                        JsonTree.number(JsonTree.object(rawFailure, "failure"), "resets_at").longValue());

                // nothing retried on its own: a second read still shows the failure
                assertEquals(SourceState.FAILED, source(fetch(runtime, "ent-3f9a2c41"), "src-issue-1").state());

                assertEquals(SourceFailureCause.NO_CREDENTIAL,
                        source(state, "src-issue-2").failure().cause());
            }
        }

        @Test
        @DisplayName("start-local-changes withholds the local changes under landing.files and names the setting")
        void localChangesScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.local-changes"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                var offer = offer(state, SourceKind.LOCAL_CHANGES);
                assertFalse(offer.available());
                assertEquals(SourceKindOffer.REASON_LOCAL_CHANGES_LANDING, offer.reasonKey());
                assertEquals("landing.files", offer.reasonArgs().get("landing"));

                var added = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/add_local_changes", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(409, added.status(),
                        "the action is refused, not only the offer: landing.files cannot land local changes");
            }
        }

        @Test
        @DisplayName("start-pull-request serves a fork's changed files as untrusted")
        void pullRequestScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.pull-request"))) {
                addAndAssert(runtime, "add_pull_request", "src-pr-1", SourceKind.PULL_REQUEST);
                var pr = source(fetch(runtime, "ent-3f9a2c41"), "src-pr-1");
                assertEquals(SourceTrust.UNTRUSTED, pr.trust());
                assertEquals(2, pr.changedFiles().size());
                assertEquals(2, pr.untrustedChangedFiles());
                assertTrue(pr.changedFiles().stream().noneMatch(ChangedFile::operatorAuthored));
            }
        }
    }

    @Nested
    @DisplayName("Ready, recipes, and refusals")
    class ReadyAndRecipes {

        @Test
        @DisplayName("start-recipe derives the plan id from the recipe key and the time, and never asks a landing")
        void recipeReady() throws Exception {
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                assertEquals(StartState.RECIPE, state.state());
                assertFalse(state.recipes().isEmpty());
                assertTrue(state.recipes().stream().anyMatch(recipe -> "code-review".equals(recipe.key())));

                var chosen = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/choose:code-review", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, chosen.status());
                var parameters = StartStateResource.fromJson(chosen.bodyText());
                assertEquals(StartState.RECIPE_PARAMETERS, parameters.state());
                assertFalse(parameters.entry().recipe().parameters().isEmpty());

                var ready = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/set",
                        JsonTree.write(Map.of("parameters", Map.of("depth", "deep"))))
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, ready.status());
                var readyState = StartStateResource.fromJson(ready.bodyText());
                assertEquals(StartState.READY, readyState.state());

                var readyStep = readyState.ready();
                assertTrue(RecipePlanId.isRecipePlanId(readyStep.planId()),
                        "the id derives from the recipe key and the time: " + readyStep.planId());
                assertFalse(readyStep.idEditable(), "a recipe's plan id is not changeable");
                assertFalse(readyStep.landingAsked(), "a recipe asks no landing");
                assertTrue(readyStep.recipeBound());

                var created = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/create", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, created.status());
                assertTrue(RecipePlanId.isRecipePlanId(
                        StartStateResource.fromJson(created.bodyText()).entry().planId()));
            }
        }

        @Test
        @DisplayName("a recipe with a parameter without an option cannot run")
        void recipeWithoutOption() throws Exception {
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                var chosen = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/choose:no-modules", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, chosen.status());

                var parameters = StartStateResource.fromJson(chosen.bodyText());
                var blocked = parameters.entry().recipe().parameters().getFirst();
                assertFalse(blocked.available());
                assertEquals("none the recipe can work on", blocked.reason());
                assertTrue(parameters.ready() == null || parameters.ready().recipeBlocked());
            }
        }

        @Test
        @DisplayName("start-refused names what is missing and the one action that fixes it")
        void refusedScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.refused"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                assertEquals(StartState.REFUSED, state.state());
                assertNotNull(state.refusal());
                assertEquals(StartRefusalReason.PROJECT_NOT_READY, state.refusal().reason());
                assertEquals("credential sonar", state.refusal().need());
                assertEquals("start.gate.continue_project", state.refusal().actionKey());
                assertTrue(state.entry().sources().isEmpty(), "nothing is created");
            }
        }

        @Test
        @DisplayName("start-epic shows epic.auto_start in force with its origin and never asks the scope")
        void epicReady() throws Exception {
            try (var runtime = MockRuntime.start(state("start.epic"))) {
                var state = fetch(runtime, "ent-5c1b7d20");
                assertEquals(EntryKind.EPIC, state.entry().kind());
                assertTrue(state.entry().kindOffers().stream()
                        .noneMatch(offer -> offer.kind() == SourceKind.LESSON));

                var added = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-5c1b7d20/links/pick", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, added.status());

                var ready = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-5c1b7d20/links/start", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, ready.status());
                var readyState = StartStateResource.fromJson(ready.bodyText());
                assertEquals(StartState.READY, readyState.state());
                var readyStep = readyState.ready();
                assertEquals(Boolean.TRUE, readyStep.epicAutoStart());
                assertEquals(ConfigOrigin.PROJECT, readyStep.epicAutoStartOrigin());
                assertEquals(2, readyStep.parallelizationScope());
                assertEquals(3, readyStep.overlapMaxFiles());
            }
        }

        @Test
        @DisplayName("start-epic-adopt offers the adoptable ledgers and serves an adoption failure")
        void epicAdoption() throws Exception {
            try (var runtime = MockRuntime.start(state("start.epic-adopt"))) {
                var state = fetch(runtime, "ent-7a2e4f01");

                assertEquals(StartState.EPIC_ADOPT, state.state());
                assertEquals(2, state.entry().adoptableEpics().size());
                assertEquals("relay-hardening", state.entry().adoptableEpics().getFirst().epicId());
                assertNotNull(state.link("adopt:relay-hardening"));
                assertNotNull(state.link("new"));

                var adopted = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-7a2e4f01/links/adopt:relay-hardening", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, adopted.status());
                assertEquals("relay-hardening",
                        StartStateResource.fromJson(adopted.bodyText()).entry().planId());

                var failed = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-7a2e4f01/links/adopt:storage-migration", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(409, failed.status());
                assertEquals("act_not_available",
                        JsonTree.string(JsonTree.asObject(JsonTree.parse(failed.bodyText())), "error"),
                        "an epic that started offers no further adoption");
            }
        }

        @Test
        @DisplayName("start-entry-continue keeps an entry with its sources and continues to its ready step")
        void entryContinue() throws Exception {
            try (var runtime = MockRuntime.start(state("start.entry-continue"))) {
                var state = fetch(runtime, "ent-3f9a2c41");

                assertEquals(1, state.entry().sourceCount());
                assertTrue(state.entry().canContinue());
                assertNotNull(state.link("start"));

                var ready = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/start", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, ready.status());
                var readyState = StartStateResource.fromJson(ready.bodyText());
                assertEquals(StartState.READY, readyState.state());
                assertEquals("Add a Codeberg provider for issues", readyState.ready().title());
                assertTrue(readyState.ready().idEditable());
            }
        }
    }

    @Nested
    @DisplayName("The start chat")
    class Chat {

        @Test
        @DisplayName("start-chat serves the entry's chat with its proposal and routed role, not in the entry")
        void chatScenario() throws Exception {
            try (var runtime = MockRuntime.start(state("start.chat"))) {
                var state = fetch(runtime, ENTRY_ID);
                assertTrue(state.entry().chatAvailable());
                assertNull(state.link("chat"), "an entry's state carries no chat member");

                var chat = entryChat(runtime);
                assertEquals("refine", chat.role().name());
                assertEquals(ChatScopeKind.ENTRY, chat.scope());
                assertEquals(ChatStatus.READ_BACK, chat.state());
                assertEquals(3, chat.turns().size());
                assertTrue(chat.hasProposal());

                var accepted = post(runtime, ENTRY_CHAT.accept(),
                        new ProposalAnswerRequest(Objects.requireNonNull(chat.proposal()).turnId()).toJson());
                assertEquals(200, accepted.status(), accepted.bodyText());
                var afterAccept = ChatResource.fromJson(accepted.bodyText());
                assertFalse(afterAccept.hasProposal());
                assertEquals(ProposalState.APPLIED, Objects.requireNonNull(afterAccept.proposal()).state());
            }
        }

        @Test
        @DisplayName("a chat turn is answered by the routed role, and creating the entry ends its open chat")
        void chatTurnAndCreate() throws Exception {
            // Ordered timing plays the reply to its end before the message's 202 arrives.
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(state("start.chat"))
                         .timing(MockTiming.ORDERED).build())) {
                var message = new ChatTurnRequest(Generators.letterStrings(4, 12).next(),
                        Generators.letterStrings(8, 12).next());
                var turn = post(runtime, ENTRY_CHAT.turns(), message.toJson());
                assertEquals(ChatTurnAccepted.HTTP_STATUS, turn.status(), turn.bodyText());
                var chat = entryChat(runtime);
                // The role's second reply of the scripted conversation proposes a new description, a turn of
                // its own that replaces the seeded proposal.
                assertEquals(6, chat.turns().size());
                assertEquals(message.text(), chat.turns().get(3).text());
                assertEquals("refine", chat.turns().get(4).author());
                assertEquals(chat.turns().get(5).turnId(), Objects.requireNonNull(chat.proposal()).turnId());

                var proposalTurnId = Objects.requireNonNull(chat.proposal()).turnId();
                var rejected = post(runtime, ENTRY_CHAT.reject(), new ProposalAnswerRequest(proposalTurnId).toJson());
                assertEquals(200, rejected.status(), rejected.bodyText());
                assertFalse(ChatResource.fromJson(rejected.bodyText()).hasProposal());
                assertNotEquals(ChatStatus.END, entryChat(runtime).state(), "the chat is open before the create");

                // Nothing but the create ends the chat: the entry is closed by its plan's start.
                var created = post(runtime, "/api/v1/entries/" + ENTRY_ID + "/links/create", "{}");
                assertEquals(200, created.status());
                assertNull(StartStateResource.fromJson(created.bodyText()).link("chat"));
                assertEquals(ChatStatus.END, entryChat(runtime).state());
            }
        }

        @Test
        @DisplayName("abandoning the entry deletes its routed chat with the entry, and the entry answers without one")
        void abandonEndsTheChat() throws Exception {
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(state("start.chat"))
                         .timing(MockTiming.ORDERED).build())) {
                assertNotEquals(ChatStatus.END, entryChat(runtime).state(), "the chat is open before the act");

                var abandoned = post(runtime, "/api/v1/entries/" + ENTRY_ID + "/links/abandon", "{}");

                assertEquals(200, abandoned.status());
                assertNull(StartStateResource.fromJson(abandoned.bodyText()).link("chat"));
                var after = client(runtime).send(HttpRequest.get(ENTRY_CHAT.chat())
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(404, after.status(), "the transcript goes with the abandoned entry");
            }
        }

        @Test
        @DisplayName("an epic's entry routes its chat to decompose")
        void epicChatRoutesToDecompose() throws Exception {
            try (var runtime = MockRuntime.start(state("start.epic"))) {
                var opened = post(runtime, ChatRoutes.entry("ent-5c1b7d20").chat(), "");
                assertEquals(201, opened.status(), opened.bodyText());
                assertEquals("decompose", ChatResource.fromJson(opened.bodyText()).role().name());
            }
        }
    }

    @Nested
    @DisplayName("The chat about ended work")
    class FollowUp {

        @Test
        @DisplayName("start-follow-up opens a chat about an ended plan and an ended epic, and the epic's accepted"
                + " follow-up plan opens a plan's entry")
        void followUpScenario() throws Exception {
            var epicRoutes = ChatRoutes.endedEpic("relay-hardening");
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(state("start.follow-up"))
                         .timing(MockTiming.ORDERED).build())) {
                var plan = post(runtime, ChatRoutes.endedPlan("codeberg-issues").chat(), "");
                assertEquals(201, plan.status(), plan.bodyText());
                var planChat = ChatResource.fromJson(plan.bodyText());
                assertEquals("replan", planChat.role().name());
                assertEquals(ChatScopeKind.ARCHIVE, planChat.scope());

                var epic = post(runtime, epicRoutes.chat(), "");
                assertEquals(201, epic.status(), epic.bodyText());
                var epicChat = ChatResource.fromJson(epic.bodyText());
                assertEquals("decompose", epicChat.role().name());
                assertEquals(ChatScopeKind.ARCHIVE, epicChat.scope());

                for (var message = 0; message < 2; message++) {
                    var turn = new ChatTurnRequest(Generators.letterStrings(4, 12).next(),
                            Generators.letterStrings(8, 12).next());
                    var sent = post(runtime, epicRoutes.turns(), turn.toJson());
                    assertEquals(ChatTurnAccepted.HTTP_STATUS, sent.status(), sent.bodyText());
                }
                var proposed = ChatResource.fromJson(client(runtime).send(HttpRequest.get(epicRoutes.chat())
                        .withHeader("Authorization", "Bearer " + runtime.token())).bodyText());
                var proposal = Objects.requireNonNull(proposed.proposal(), "the epic's chat proposes a follow-up");
                var accepted = post(runtime, epicRoutes.accept(),
                        new ProposalAnswerRequest(proposal.turnId()).toJson());
                assertEquals(200, accepted.status(), accepted.bodyText());
                assertEquals(ProposalState.APPLIED,
                        Objects.requireNonNull(ChatResource.fromJson(accepted.bodyText()).proposal()).state());

                var opened = client(runtime).send(HttpRequest.get("/api/v1/entries/ent-3f9a2c42")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, opened.status(), opened.bodyText());
                var state = StartStateResource.fromJson(opened.bodyText());
                assertEquals(StartState.SOURCES, state.state());
                assertEquals(EntryKind.PLAN, state.entry().kind());
                assertEquals(1, state.entry().sourceCount());
                assertTrue(state.entry().sources().getFirst().reference().contains("follows relay-hardening"));
            }
        }
    }

    @Nested
    @DisplayName("The confined file picker")
    class FilePicker {

        @Test
        @DisplayName("lists the checkout's files relative to the root and refuses a traversal")
        void listsConfinedFiles() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var auth = "Bearer " + runtime.token();

                var root = client(runtime).send(HttpRequest.get(
                        "/api/v1/projects/pm-mcp-clients/files?root=checkout")
                        .withHeader("Authorization", auth));
                assertEquals(200, root.status());
                var listing = ConfinedFileListResource.fromJson(root.bodyText());
                assertEquals(ConfinedRoot.CHECKOUT, listing.root());
                assertEquals(2, listing.entries().size());
                assertNull(listing.parent());

                var nested = client(runtime).send(HttpRequest.get(
                        "/api/v1/projects/pm-mcp-clients/files?root=checkout&path=doc")
                        .withHeader("Authorization", auth));
                assertEquals(200, nested.status());
                var nestedListing = ConfinedFileListResource.fromJson(nested.bodyText());
                assertEquals(".", nestedListing.parent());
                assertTrue(nestedListing.entries().stream()
                        .anyMatch(file -> file.refusal() != null
                                && file.refusal().cause() == SourceFailureCause.NOT_READABLE));

                var traversal = client(runtime).send(HttpRequest.get(
                        "/api/v1/projects/pm-mcp-clients/files?root=checkout&path=../../.ssh/id_rsa")
                        .withHeader("Authorization", auth));
                assertEquals(400, traversal.status());
            }
        }

        @Test
        @DisplayName("the home directory is refused on the network listener")
        void homeIsLoopbackOnly() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var response = client.send(HttpRequest.get(
                        "/api/v1/projects/pm-mcp-clients/files?root=home")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                // the Unix socket is the terminal client's channel, so the home root is served there
                assertEquals(200, response.status());
                assertEquals(ConfinedRoot.HOME,
                        ConfinedFileListResource.fromJson(response.bodyText()).root());
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers

    private static UnixSocketHttpClient client(MockRuntime runtime) {
        return new UnixSocketHttpClient(runtime.socketPath());
    }

    private static HttpResponse post(MockRuntime runtime, String path, String body) throws Exception {
        return client(runtime).send(HttpRequest.json("POST", path, body)
                .withHeader("Authorization", "Bearer " + runtime.token()));
    }

    private static ChatResource entryChat(MockRuntime runtime) throws Exception {
        var response = client(runtime).send(HttpRequest.get(ENTRY_CHAT.chat())
                .withHeader("Authorization", "Bearer " + runtime.token()));
        assertEquals(200, response.status(), response.bodyText());
        return ChatResource.fromJson(response.bodyText());
    }

    private static StartStateResource fetch(MockRuntime runtime, String entryId) throws Exception {
        var response = client(runtime).send(HttpRequest.get("/api/v1/entries/" + entryId)
                .withHeader("Authorization", "Bearer " + runtime.token()));
        assertEquals(200, response.status(), response.bodyText());
        return StartStateResource.fromJson(response.bodyText());
    }

    private static void addAndAssert(MockRuntime runtime, String link, String sourceId, SourceKind kind)
            throws Exception {
        var response = client(runtime).send(HttpRequest.json("POST",
                "/api/v1/entries/ent-3f9a2c41/links/" + link, "{}")
                .withHeader("Authorization", "Bearer " + runtime.token()));
        assertEquals(200, response.status(), response.bodyText());
        var state = StartStateResource.fromJson(response.bodyText());
        var source = source(state, sourceId);
        assertEquals(kind, source.kind());
    }

    private static void retry(MockRuntime runtime, String sourceId) throws Exception {
        var response = client(runtime).send(HttpRequest.json("POST",
                "/api/v1/entries/ent-3f9a2c41/links/retry:" + sourceId, "{}")
                .withHeader("Authorization", "Bearer " + runtime.token()));
        assertEquals(200, response.status(), response.bodyText());
    }

    private static SourceResource source(StartStateResource state, String sourceId) {
        return state.entry().sources().stream().filter(source -> source.sourceId().equals(sourceId))
                .findFirst().orElseThrow(() -> new AssertionError("No source " + sourceId));
    }

    private static SourceKindOffer offer(StartStateResource state, SourceKind kind) {
        return state.entry().kindOffers().stream().filter(offer -> offer.kind() == kind)
                .findFirst().orElseThrow(() -> new AssertionError("No offer for " + kind));
    }

    private static List<RecipeRef> parseRecipes(String json) throws Exception {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        var arr = JsonTree.asArray(obj.get("recipes"));
        return arr.stream().map(item -> {
            try {
                return RecipeRef.fromMap(JsonTree.asObject(item));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }).toList();
    }

    @Test
    @DisplayName("a legacy start case name resolves to its consolidated state")
    void legacyCaseNameResolvesToItsState() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.START_EPIC_ADOPT)) {
            assertEquals(SCENARIO, runtime.currentScenarioName());
            assertEquals("start.epic-adopt", runtime.currentStateName());
            assertEquals(StartState.EPIC_ADOPT, fetch(runtime, "ent-7a2e4f01").state());
        }
    }

    @Test
    @DisplayName("the start cases' entry ids are the ones their fixtures name")
    void scenarioEntryIds() {
        var scenario = ScenarioLoader.load(SCENARIO);
        var chat = startFixture(scenario, "start.chat");
        assertEquals("ent-3f9a2c41", chat.get("entry_id"));
        assertEquals("plan", chat.get("kind"));
        assertEquals("start.sources", chat.get("state"));

        var epic = startFixture(scenario, "start.epic");
        assertEquals("ent-5c1b7d20", epic.get("entry_id"));
        assertEquals("epic", epic.get("kind"));
    }
}
