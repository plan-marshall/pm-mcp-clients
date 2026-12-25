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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;


import org.jspecify.annotations.Nullable;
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
import de.planmarshall.api.chat.ChatSubjectKind;
import de.planmarshall.api.chat.ChatTurnAccepted;
import de.planmarshall.api.chat.ChatTurnRequest;
import de.planmarshall.api.chat.ProposalAnswerRequest;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.interaction.OperatorLink;
import de.planmarshall.api.interaction.OperatorScopeKind;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.start.AdoptionFailureReason;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.RecipePlanId;
import de.planmarshall.api.start.ScreeningVerdict;
import de.planmarshall.api.start.SourceFailureCause;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.SourceTrust;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.ScenarioLoader;

@DisplayName("Start contract over the mock runtime")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class StartContractTest {

    private static final String SCENARIO = StandardScenarios.PROJECTS_AND_START;

    private static String state(String stateId) {
        return SCENARIO + "#" + stateId;
    }

    @Nested
    @DisplayName("The operator representation")
    class Representation {

        @Test
        @DisplayName("every start state decodes with the operator state codec of pm-api")
        void decodesWithTheOperatorCodec() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var response = client(runtime).send(HttpRequest.get("/api/v1/entries/ent-3f9a2c41")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, response.status());

                var decoded = StartStateResource.fromMap(JsonTree.asObject(JsonTree.parse(response.bodyText())));
                var state = decoded.operator();

                assertEquals(OperatorScopeKind.ENTRY, state.scope().kind());
                assertEquals("ent-3f9a2c41", state.scope().id());
                assertEquals("pm-mcp-clients", state.scope().projectId());
                assertEquals("start.sources", state.stateId());
                assertEquals("operator_wait", state.kind());
                assertNull(state.revision());
                for (OperatorLink link : state.links()) {
                    assertTrue(link.href().startsWith("/api/v1/entries/ent-3f9a2c41/links/"));
                }
            }
        }

        @Test
        @DisplayName("the entry's states are the closed list of the contract")
        void statesAreTheClosedList() {
            assertEquals(Set.of("start.choose", "start.sources", "start.ready", "start.recipe",
                            "start.recipe-create", "start.refused", "start.committed",
                            "start-epic.sources", "start-epic.ready", "start-epic.refused", "start-epic.adopt",
                            "start-epic.adopt-failed", "start-epic.committed", "recipe.choose", "recipe.parameters", "recipe.create"),
                    new TreeSet<>(StartState.wireValues()));
            assertEquals(StartState.SOURCES, StartState.fromWire("start.sources"));
            assertThrows(IllegalArgumentException.class, () -> StartState.fromWire("start.bogus"));
        }

        @Test
        @DisplayName("the source kinds offered at start.sources carry their message key and arguments")
        void refusedKindsCarryTheirReason() throws Exception {
            try (var runtime = MockRuntime.start(state("start.local-changes"))) {
                var state = fetch(runtime, "ent-3f9a2c41");
                var local = state.entry().kindOffers().stream()
                        .filter(offer -> offer.kind() == SourceKind.LOCAL_CHANGES).findFirst().orElseThrow();
                assertFalse(local.available());
                assertEquals("start.sources.local_changes_landing", local.reasonKey());
                assertEquals("landing.files", local.reasonArgs().get("landing"));
            }
        }
    }

    @Nested
    @DisplayName("Invariants")
    class Invariants {

        @Test
        @DisplayName("a rate-limited source is never retried by the runtime on its own")
        void rateLimitIsNeverRetried() throws Exception {
            try (var runtime = MockRuntime.start(state("start.rate-limited"))) {
                for (var attempt = 0; attempt < 3; attempt++) {
                    var source = fetch(runtime, "ent-3f9a2c41").entry().sources().stream()
                            .filter(candidate -> "src-issue-1".equals(candidate.sourceId()))
                            .findFirst().orElseThrow();
                    assertEquals(SourceState.FAILED, source.state(),
                            "attempt " + attempt + " leaves the rate limit in force");
                    assertEquals(SourceFailureCause.RATE_LIMITED,
                            source.failure().cause());
                    assertNotNull(source.failure().resetsAt());
                }
            }
        }

        @Test
        @DisplayName("a pull request's changed files are untrusted unless the operator authored them")
        void pullRequestFilesStayUntrusted() throws Exception {
            try (var runtime = MockRuntime.start(state("start.pull-request"))) {
                var added = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/add_pull_request", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, added.status());

                var raw = JsonTree.asObject(JsonTree.parse(added.bodyText()));
                var items = JsonTree.asArray(raw.get("items"));
                var pr = items.stream().map(JsonTree::asObject)
                        .filter(item -> "src-pr-1".equals(JsonTree.string(item, "id")))
                        .findFirst().orElseThrow();
                var facts = JsonTree.object(pr, "facts");
                assertEquals("untrusted", JsonTree.string(facts, "trust"));
                for (var file : JsonTree.asArray(facts.get("changed_files"))) {
                    var object = JsonTree.asObject(file);
                    assertTrue(Boolean.TRUE.equals(JsonTree.bool(object, "untrusted"))
                            || Boolean.TRUE.equals(JsonTree.bool(object, "operator_authored")),
                            "a changed file is untrusted unless the operator authored it");
                }
            }
        }

        @Test
        @DisplayName("an entry never expires: a second read returns it unchanged")
        void entryNeverExpires() throws Exception {
            try (var runtime = MockRuntime.start(state("start.entry-continue"))) {
                var first = fetch(runtime, "ent-3f9a2c41");
                var second = fetch(runtime, "ent-3f9a2c41");
                assertEquals(first.entry().sourceCount(), second.entry().sourceCount());
                assertEquals(StartState.SOURCES, second.state());
                assertTrue(second.entry().canContinue());
            }
        }

        @Test
        @DisplayName("the local changes are withheld under landing.files, and the act is refused")
        void localChangesUnderLandingFiles() throws Exception {
            try (var runtime = MockRuntime.start(state("start.local-changes"))) {
                var state = fetch(runtime, "ent-3f9a2c41");
                assertTrue(state.entry().kindOffers().stream()
                        .filter(offer -> offer.kind() == SourceKind.LOCAL_CHANGES)
                        .noneMatch(SourceKindOffer::available));
                assertTrue(state.entry().sources().isEmpty());

                var refused = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/add_local_changes", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(409, refused.status(), "the withheld kind is not added by its act");
                assertTrue(fetch(runtime, "ent-3f9a2c41").entry().sources().isEmpty());
            }
        }
    }

    @Nested
    @DisplayName("Chat and follow-up")
    class ChatAndFollowUp {

        @Test
        @DisplayName("chat is available once a source is stored and every external one is screened")
        void chatAvailability() throws Exception {
            try (var runtime = MockRuntime.start(state("start.chat"))) {
                var state = fetch(runtime, "ent-3f9a2c41");
                assertTrue(state.entry().chatAvailable());
                assertNull(state.entry().chatDisabledReason());
            }
        }

        @Test
        @DisplayName("chat is not offered for a recipe")
        void chatAbsentForRecipe() throws Exception {
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                var state = fetch(runtime, "ent-3f9a2c41");
                assertFalse(state.entry().chatAvailable(), "a recipe's start offers no chat");
            }
        }

        @Test
        @DisplayName("the chat about ended work is addressed like the running work, not under the project")
        void followUpChat() throws Exception {
            try (var runtime = MockRuntime.start(state("start.follow-up"))) {
                var auth = "Bearer " + runtime.token();
                var underProject = client(runtime).send(HttpRequest.get(
                        "/api/v1/projects/pm-mcp-clients/ended/codeberg-issues/chat")
                        .withHeader("Authorization", auth));
                assertEquals(404, underProject.status());

                var opened = client(runtime).send(HttpRequest.json("POST",
                        ChatRoutes.endedPlan("codeberg-issues").chat(), "")
                        .withHeader("Authorization", auth));
                assertEquals(201, opened.status(), opened.bodyText());
                assertEquals(ChatScopeKind.ARCHIVE, ChatResource.fromJson(opened.bodyText()).scope());
            }
        }

        @Test
        @DisplayName("the accepted follow-up plan opens at start.sources with the ended work named in its description")
        void followUpPlan() throws Exception {
            var routes = ChatRoutes.endedPlan("codeberg-issues");
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(state("start.follow-up"))
                         .timing(MockTiming.ORDERED).build())) {
                var auth = "Bearer " + runtime.token();
                assertEquals(201, client(runtime).send(HttpRequest.json("POST", routes.chat(), "")
                        .withHeader("Authorization", auth)).status());
                for (var message = 0; message < 2; message++) {
                    var turn = new ChatTurnRequest(Generators.letterStrings(4, 40).next(),
                            Generators.letterStrings(12, 16).next());
                    assertEquals(ChatTurnAccepted.HTTP_STATUS, client(runtime).send(HttpRequest.json("POST",
                            routes.turns(), turn.toJson()).withHeader("Authorization", auth)).status());
                }
                var chat = ChatResource.fromJson(client(runtime).send(HttpRequest.get(routes.chat())
                        .withHeader("Authorization", auth)).bodyText());
                var proposal = Objects.requireNonNull(chat.proposal(), "the second reply proposes a follow-up plan");

                var accepted = client(runtime).send(HttpRequest.json("POST", routes.accept(),
                        new ProposalAnswerRequest(proposal.turnId()).toJson()).withHeader("Authorization", auth));
                assertEquals(200, accepted.status(), accepted.bodyText());

                var state = fetch(runtime, "ent-3f9a2c42");
                assertEquals(StartState.SOURCES, state.state());
                assertEquals(EntryKind.PLAN, state.entry().kind());
                assertTrue(state.entry().sources().getFirst().reference().contains("codeberg-issues"));
            }
        }
    }

    @Nested
    @DisplayName("Codecs")
    class Codecs {

        @Test
        @DisplayName("the start state round-trips through its codec and the streaming reader")
        void startStateRoundTrip() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var response = client(runtime).send(HttpRequest.get("/api/v1/entries/ent-3f9a2c41")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                var state = StartStateResource.fromJson(response.bodyText());

                assertEquals(state.toJson(), StartStateResource.fromJson(state.toJson()).toJson());
                assertEquals(state.entryId(), StartStateResource.fromJson(state.toJson()).entryId());
            }
        }

        @Test
        @DisplayName("an unknown entry, an unknown act, and a missing chat turn are refused")
        void refusals() throws Exception {
            try (var runtime = MockRuntime.start(state("start.chat"))) {
                var auth = "Bearer " + runtime.token();

                var unknownEntryId = "ent-" + Generators.letterStrings(4, 10).next().toLowerCase();
                var unknownEntry = client(runtime).send(HttpRequest.get("/api/v1/entries/" + unknownEntryId)
                        .withHeader("Authorization", auth));
                assertEquals(404, unknownEntry.status());

                var unknownAct = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/unknown-"
                                + Generators.letterStrings(4, 10).next().toLowerCase(), "{}")
                        .withHeader("Authorization", auth));
                assertEquals(409, unknownAct.status());

                var emptyTurn = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/chat/turns", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(400, emptyTurn.status());
            }
        }
    }

    @Nested
    @DisplayName("The operator's acts")
    class Acts {

        @Test
        @DisplayName("a description is added, and the documents mode is asked with copy preselected")
        void descriptionAndDocumentsMode() throws Exception {
            try (var runtime = MockRuntime.start(state("start.local-changes"))) {
                var auth = "Bearer " + runtime.token();
                var added = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/add_description",
                        JsonTree.write(Map.of("text", Generators.letterStrings(4, 12).next())))
                        .withHeader("Authorization", auth));
                assertEquals(200, added.status());
                assertEquals(1, StartStateResource.fromJson(added.bodyText()).entry().sourceCount());

                var documents = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/pick", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, documents.status());
                var withDocuments = StartStateResource.fromJson(documents.bodyText());
                assertEquals(SourceState.CHECKING, withDocuments.entry().sources().getLast().state(),
                        "the machine's mode is ask, so the copy-or-move choice is the operator's");

                var copy = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/documents_mode:copy_always", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, copy.status());
                var afterCopy = StartStateResource.fromJson(copy.bodyText());
                assertEquals(SourceState.COPIED, afterCopy.entry().sources().getLast().state());
            }
        }

        @Test
        @DisplayName("a source that offers no retry is refused, and an acceptance needs a reason")
        void refusedActs() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var auth = "Bearer " + runtime.token();
                var unknownSource = "src-" + Generators.letterStrings(4, 8).next().toLowerCase();
                var noRetry = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/retry:" + unknownSource, "{}")
                        .withHeader("Authorization", auth));
                assertEquals(409, noRetry.status());

                addSource(runtime, "add_issue", "{}");
                var noReason = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/accept:src-1", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(409, noReason.status());
            }
        }

        @Test
        @DisplayName("a recipe's parameters are set and the recipe is chosen")
        void recipeParameters() throws Exception {
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                var auth = "Bearer " + runtime.token();
                var recipeState = fetch(runtime, "ent-3f9a2c41");
                assertEquals(StartState.RECIPE, recipeState.state());
                assertFalse(recipeState.recipes().isEmpty());
                assertNotNull(recipeState.link("back"), "Back at a recipe's choice steps out to start.choose");
                assertFalse(recipeState.operator().facts().containsKey("no_recipe_reason"),
                        "the project offers recipes, so the no-recipe reason is absent");

                var chosen = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/choose:code-review", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, chosen.status());
                assertEquals(StartState.RECIPE_PARAMETERS,
                        StartStateResource.fromJson(chosen.bodyText()).state());

                var set = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/set",
                        JsonTree.write(Map.of("parameters", Map.of("depth", "quick"))))
                        .withHeader("Authorization", auth));
                assertEquals(200, set.status());
                assertEquals(StartState.READY, StartStateResource.fromJson(set.bodyText()).state());
            }
        }

        @Test
        @DisplayName("Back at the recipe choice and parameters never lands on the sources")
        void recipeBackLandsOnChoose() throws Exception {
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                var chosen = linkState(runtime, "choose:code-review");
                assertEquals(StartState.RECIPE_PARAMETERS, chosen.state());
                var fromParameters = linkState(runtime, "back");
                assertEquals(StartState.CHOOSE, fromParameters.state());

                linkState(runtime, "recipe");
                var fromChoice = linkState(runtime, "back");
                assertEquals(StartState.CHOOSE, fromChoice.state());
                assertNull(fromChoice.entry().recipe());
            }
        }

        @Test
        @DisplayName("Back from start.ready follows the entry path: sources, follow-up and request recipe to sources, plain recipe to choose")
        void readyBackByEntryPath() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                addSource(runtime, "add_description", JsonTree.write(Map.of("text", "Add a provider")));
                assertEquals(StartState.READY, linkState(runtime, "start").state());
                assertEquals(StartState.SOURCES, linkState(runtime, "back").state());
            }
            try (var runtime = MockRuntime.start(state("start.follow-up"))) {
                assertEquals(StartState.READY, linkState(runtime, "start").state());
                assertEquals(StartState.SOURCES, linkState(runtime, "back").state());
            }
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                var chosen = linkState(runtime, "choose:audit");
                assertEquals(StartState.RECIPE_PARAMETERS, chosen.state());
                var ready = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/set",
                        JsonTree.write(Map.of("parameters", Map.of("modules", "all 9"))))
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, ready.status(), ready.bodyText());
                var sources = linkState(runtime, "back");
                assertEquals(StartState.SOURCES, sources.state());
                var choose = linkState(runtime, "back");
                assertEquals(StartState.CHOOSE, choose.state());
                assertNull(choose.entry().recipe(), "Back at the sources drops the recipe binding");
            }
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                linkState(runtime, "choose:code-review");
                var ready = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/set",
                        JsonTree.write(Map.of("parameters", Map.of("depth", "quick"))))
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, ready.status(), ready.bodyText());
                var back = linkState(runtime, "back");
                assertEquals(StartState.CHOOSE, back.state());
                assertNull(back.entry().recipe());
            }
        }

        @Test
        @DisplayName("choosing another recipe derives its plan id anew")
        void recipeSwitchClearsTheId() throws Exception {
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                var first = linkState(runtime, "choose:code-review");
                var firstId = first.entry().planId();
                assertNotNull(firstId);
                assertTrue(RecipePlanId.isRecipePlanId(firstId));

                var back = linkState(runtime, "back");
                assertEquals(StartState.CHOOSE, back.state());
                assertNull(back.entry().recipe(), "leaving the recipe workflow unbinds the recipe");

                var sources = linkState(runtime, "sources");
                assertEquals(StartState.SOURCES, sources.state());
                var recipe = linkState(runtime, "recipe");
                assertEquals(StartState.RECIPE, recipe.state());
                var second = linkState(runtime, "choose:no-modules");
                assertNotNull(second.entry().planId());
                assertTrue(RecipePlanId.isRecipePlanId(second.entry().planId()));
                assertFalse(second.entry().planId().startsWith("recipe-code-review-"),
                        "the id derives from the recipe now chosen");
            }
        }

        @Test
        @DisplayName("an epic's adoptable ledger is adopted, and a new epic is asked for otherwise")
        void epicActs() throws Exception {
            try (var runtime = MockRuntime.start(state("start.epic-adopt"))) {
                var auth = "Bearer " + runtime.token();
                var notAdopted = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-7a2e4f01/links/adopt:storage-migration", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, notAdopted.status(),
                        "a ledger that cannot be adopted is the start's state, not a refused act");
                assertEquals(StartState.EPIC_ADOPT_FAILED, StartStateResource.fromJson(notAdopted.bodyText()).state(),
                        "the ledger cannot be adopted");
                var failed = fetch(runtime, "ent-7a2e4f01");
                assertEquals(StartState.EPIC_ADOPT_FAILED, failed.state());
                assertEquals(AdoptionFailureReason.LEDGER_UNREADABLE, failed.adoptionFailure().reason());
                assertNotNull(failed.link("retry"));

                var retried = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-7a2e4f01/links/retry", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, retried.status());
                assertEquals(StartState.EPIC_ADOPT, StartStateResource.fromJson(retried.bodyText()).state());

                var adopted = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-7a2e4f01/links/adopt:relay-hardening", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, adopted.status());
                assertEquals("relay-hardening",
                        StartStateResource.fromJson(adopted.bodyText()).entry().planId());
            }
        }

        @Test
        @DisplayName("an unreadable opening request and a refused act answer the catalogue's codes")
        void refusalsInTheCataloguesCodes() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var auth = "Bearer " + runtime.token();
                var unreadable = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/projects/pm-mcp-clients/entries",
                        JsonTree.write(Map.of("kind", "kind-" + Generators.letterStrings(4, 10).next())))
                        .withHeader("Authorization", auth));
                var unknownMode = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/documents_mode:unknown-"
                                + Generators.letterStrings(4, 10).next().toLowerCase(), "{}")
                        .withHeader("Authorization", auth));
                var notOffered = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-3f9a2c41/links/unknown-" + Generators.letterStrings(4, 10).next(),
                        "{}")
                        .withHeader("Authorization", auth));

                assertAll(
                        () -> assertEquals(ApiErrorCode.INVALID_ARGUMENTS.status(), unreadable.status()),
                        () -> assertEquals(ApiErrorCode.INVALID_ARGUMENTS, errorOf(unreadable)),
                        () -> assertEquals(ApiErrorCode.INVALID_ARGUMENTS.status(), unknownMode.status()),
                        () -> assertEquals(ApiErrorCode.INVALID_ARGUMENTS, errorOf(unknownMode)),
                        () -> assertEquals(ApiErrorCode.ACT_NOT_AVAILABLE.status(), notOffered.status()),
                        () -> assertEquals(ApiErrorCode.ACT_NOT_AVAILABLE, errorOf(notOffered)));
            }
        }

        private static @Nullable ApiErrorCode errorOf(HttpResponse response) throws IOException {
            return ApiErrorCode.fromWireOrNull(
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "error"));
        }

        @Test
        @DisplayName("a new epic is started instead of adopting a ledger")
        void newEpicInsteadOfAdopting() throws Exception {
            try (var runtime = MockRuntime.start(state("start.epic-adopt"))) {
                var newEpic = client(runtime).send(HttpRequest.json("POST",
                        "/api/v1/entries/ent-7a2e4f01/links/new", "{}")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, newEpic.status());
                var state = StartStateResource.fromJson(newEpic.bodyText());
                assertEquals(StartState.EPIC_SOURCES, state.state());
                assertTrue(state.entry().adoptableEpics().isEmpty());
            }
        }

        @Test
        @DisplayName("a refused gate leaves nothing behind and a recipe start offers no chat")
        void refusalAndRecipe() throws Exception {
            try (var runtime = MockRuntime.start(state("start.refused"))) {
                var state = fetch(runtime, "ent-3f9a2c41");
                assertNotNull(state.refusal());
                assertTrue(state.entry().sources().isEmpty());
            }
            try (var runtime = MockRuntime.start(state("start.recipe"))) {
                assertFalse(fetch(runtime, "ent-3f9a2c41").entry().chatAvailable(),
                        "a recipe's start offers no chat");
            }
        }

        @Test
        @DisplayName("the picker serves the home root and refuses an unknown root and project")
        void pickerRefusals() throws Exception {
            try (var runtime = MockRuntime.start(state("start.sources"))) {
                var auth = "Bearer " + runtime.token();
                var unknownRoot = "unknown-" + Generators.letterStrings(4, 10).next().toLowerCase();
                var unknownRootRes = client(runtime).send(HttpRequest.get(
                        "/api/v1/projects/pm-mcp-clients/files?root=" + unknownRoot)
                        .withHeader("Authorization", auth));
                assertEquals(400, unknownRootRes.status());

                var unknownProject = Generators.letterStrings(4, 10).next().toLowerCase();
                var unknownProjectRes = client(runtime).send(HttpRequest.get(
                        "/api/v1/projects/" + unknownProject + "/files?root=checkout")
                        .withHeader("Authorization", auth));
                assertEquals(404, unknownProjectRes.status());
            }
        }
    }

    private static StartStateResource linkState(MockRuntime runtime, String link) throws Exception {
        var response = client(runtime).send(HttpRequest.json("POST",
                "/api/v1/entries/ent-3f9a2c41/links/" + link, "{}")
                .withHeader("Authorization", "Bearer " + runtime.token()));
        assertEquals(200, response.status(), response.bodyText());
        return StartStateResource.fromJson(response.bodyText());
    }

    private static void addSource(MockRuntime runtime, String link, String body) throws Exception {
        var response = client(runtime).send(HttpRequest.json("POST",
                "/api/v1/entries/ent-3f9a2c41/links/" + link, body)
                .withHeader("Authorization", "Bearer " + runtime.token()));
        assertEquals(200, response.status(), response.bodyText());
    }

    private static UnixSocketHttpClient client(MockRuntime runtime) {
        return new UnixSocketHttpClient(runtime.socketPath());
    }

    private static StartStateResource fetch(MockRuntime runtime, String entryId) throws Exception {
        var response = client(runtime).send(HttpRequest.get("/api/v1/entries/" + entryId)
                .withHeader("Authorization", "Bearer " + runtime.token()));
        assertEquals(200, response.status(), response.bodyText());
        return StartStateResource.fromJson(response.bodyText());
    }

    @Test
    @DisplayName("the entry's chat carries the routed role and round-trips through its codec")
    void chatResource() throws Exception {
        try (var runtime = MockRuntime.start(state("start.chat"))) {
            var response = client(runtime).send(HttpRequest.get(ChatRoutes.entry("ent-3f9a2c41").chat())
                    .withHeader("Authorization", "Bearer " + runtime.token()));
            assertEquals(200, response.status(), response.bodyText());
            var chat = ChatResource.fromJson(response.bodyText());
            assertAll(
                    () -> assertEquals(ChatSubjectKind.ENTRY, chat.subject().kind()),
                    () -> assertEquals("ent-3f9a2c41", chat.subject().id()),
                    () -> assertEquals("refine", chat.role().name()),
                    () -> assertEquals(ChatScopeKind.ENTRY, chat.scope()));
            assertEquals(chat, ChatResource.fromJson(chat.toJson()));
        }
    }

    @Test
    @DisplayName("every start state's fixture names only members of the closed contract catalogues")
    void fixturesUseTheContract() {
        var scenario = ScenarioLoader.load(SCENARIO);
        var startStates = scenario.states().keySet().stream()
                .filter(stateId -> stateId.startsWith("start."))
                .sorted()
                .toList();
        assertEquals(19, startStates.size(), "every start case is a state");
        for (var stateId : startStates) {
            var startCase = startFixture(scenario, stateId);
            assertNotNull(StartState.fromWire((String) startCase.get("state")), stateId);
            assertNotNull(EntryKind.fromWire((String) startCase.get("kind")), stateId);
            for (var source : (List<?>) startCase.getOrDefault("sources", List.of())) {
                var map = (Map<?, ?>) source;
                SourceKind.fromWire((String) map.get("kind"));
                SourceState.fromWire((String) map.get("state"));
                var verdict = (String) map.get("verdict");
                if (verdict != null) {
                    ScreeningVerdict.fromWire(verdict);
                }
                var trust = (String) map.get("trust");
                if (trust != null) {
                    SourceTrust.fromWire(trust);
                }
                var failure = (Map<?, ?>) map.get("failure");
                if (failure != null) {
                    SourceFailureCause.fromWire((String) failure.get("cause"));
                }
            }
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
}
