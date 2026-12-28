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
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.LockSupport;


import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.function.ThrowingConsumer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.decision.DecisionAnswerRequest;
import de.planmarshall.api.decision.DecisionEnvelope;
import de.planmarshall.api.decision.DecisionInterpretation;
import de.planmarshall.api.decision.DecisionScope;
import de.planmarshall.api.decision.InterpretationType;
import de.planmarshall.api.decision.QuorumBand;
import de.planmarshall.api.decision.Reversibility;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.mock.runtime.MockRuntimeEngine;
import de.planmarshall.mock.scenario.EventDefinition;
import de.planmarshall.mock.scenario.ScenarioLoader;

@DisplayName("DecisionsScenario (UC-PLN-2)")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class DecisionsScenarioTest {

    private static final String AUTH_HEADER = "Authorization";
    private static final String STATE = StandardScenarios.RUNNING_WORK + "#decisions.open";
    /** How long an answer's {@code decision.answered} is waited for on the stream. */
    private static final Duration ANSWERED_WAIT = Duration.ofSeconds(10);

    @Nested
    @DisplayName("The open decisions")
    class OpenDecisions {

        @Test
        @DisplayName("lists the open decisions and filters them by plan and project")
        void listsAndFilters() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                assertEquals(StandardScenarios.RUNNING_WORK, runtime.currentScenarioName());

                var list = (List<?>) JsonTree.parse(get(runtime, "/api/v1/decisions").body());
                assertNotNull(list);
                assertEquals(8, list.size());

                var byPlan = (List<?>) JsonTree.parse(
                        get(runtime, "/api/v1/decisions?plan=fix-relay").body());
                assertFalse(byPlan.isEmpty(), "the plan filter names the plan's decisions");
                for (var item : byPlan) {
                    assertEquals("fix-relay", ((Map<?, ?>) item).get("plan"));
                }

                var byProject = (List<?>) JsonTree.parse(
                        get(runtime, "/api/v1/decisions?project=pm-mcp-core").body());
                assertEquals(1, byProject.size());
                assertEquals("WR-3", ((Map<?, ?>) byProject.getFirst()).get("id"));

                var noDecisions = Generators.letterStrings(4, 12).next().toLowerCase();
                var none = (List<?>) JsonTree.parse(
                        get(runtime, "/api/v1/decisions?project=" + noDecisions).body());
                assertTrue(none.isEmpty());
            }
        }

        @Test
        @DisplayName("serves a blocking decision with its quorum support and reversibility")
        void detail() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var response = get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007");
                assertEquals(200, response.status());
                var decision = DecisionEnvelope.fromJson(response.bodyText());

                assertAll(
                        () -> assertEquals("Q-007", decision.id()),
                        () -> assertEquals("Resolve rebase conflict", decision.title()),
                        () -> assertEquals("plan fix-relay", decision.subject()),
                        () -> assertEquals("execute", decision.askingPhase()),
                        () -> assertEquals("implement", decision.askingRole()),
                        () -> assertEquals("plan", decision.blocks()),
                        () -> assertEquals(Reversibility.REVERSIBLE, decision.reversibility()),
                        () -> assertEquals(1, decision.parts().size()));

                var part = decision.parts().getFirst();
                assertEquals("2", part.recommendation());
                var option = part.options().stream().filter(o -> "2".equals(o.key()))
                        .findFirst().orElseThrow();
                assertNotNull(option.quorumSupport());
                assertEquals(QuorumBand.CLEAR_MAJORITY, option.quorumSupport().band());
                assertEquals(2, option.quorumSupport().votesCount());
                assertEquals(3, option.quorumSupport().totalVotes());
            }
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"/api/v1/plans/fix-relay/decisions/, Q-007, fix-relay/Q-007",
                "/api/v1/epics/relay-hardening/decisions/, Q-015, relay-hardening/Q-015",
                "/api/v1/entries/ent-41/decisions/, Q-041, ent-41/Q-041",
                "/api/v1/projects/pm-mcp-clients/workspace/decisions/, Q-031, pm-mcp-clients/Q-031",
                "/api/v1/machine/decisions/, Q-016, machine/Q-016"})
        @DisplayName("reads, interprets and answers a decision below the scope that asked it, with its address")
        void belowItsScope(String path, String id, String address) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                runtime.engine().addDecisionAndBroadcast(ofAnEntry("ent-41", "Q-041"));
                var listed = get(runtime, "/api/v1/decisions");
                var read = get(runtime, path + id);
                var interpreted = post(runtime, path + id + "/interpret", "{\"words\":\"rebase\"}");
                var answered = post(runtime, path + id + "/answer", "{\"revision\":1,\"option\":\"1\"}");
                var afterwards = get(runtime, "/api/v1/decisions");

                assertAll(
                        () -> assertTrue(listed.bodyText().contains("\"address\":\"" + address + "\""),
                                listed.bodyText()),
                        () -> assertEquals(address, DecisionEnvelope.fromJson(read.bodyText()).address()),
                        () -> assertEquals(200, interpreted.status(), interpreted.bodyText()),
                        () -> assertEquals(200, answered.status(), answered.bodyText()),
                        () -> assertFalse(afterwards.bodyText().contains("\"" + id + "\""), afterwards.bodyText()));
            }
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"/api/v1/decisions/Q-007", "/api/v1/questions/Q-007", "/api/v1/questions",
                "/api/v1/plans/storage-v2/decisions/Q-007", "/api/v1/epics/fix-relay/decisions/Q-007",
                "/api/v1/machine/decisions/Q-007"})
        @DisplayName("serves no decision without its scope or below another one")
        void onlyBelowItsScope(String path) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var answer = "{\"revision\":1,\"option\":\"1\"}";

                assertAll(
                        () -> assertEquals(404, get(runtime, path).status()),
                        () -> assertEquals(404, post(runtime, path + "/answer", answer).status()),
                        () -> assertEquals(404, post(runtime, path + "/withdraw", answer).status()),
                        () -> assertEquals(200, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status()));
            }
        }

        @Test
        @DisplayName("covers every reversibility, subject scope, and a multi-part question")
        void coversTheClosedLists() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                assertEquals(Reversibility.IRREVERSIBLE,
                        DecisionEnvelope.fromJson(get(runtime, "/api/v1/plans/drop-legacy-api/decisions/Q-009").bodyText())
                                .reversibility());
                assertEquals(Reversibility.COSTLY,
                        DecisionEnvelope.fromJson(get(runtime, "/api/v1/plans/fix-relay/decisions/WR-2").bodyText())
                                .reversibility());
                assertEquals(DecisionScope.PROJECT_SETUP,
                        DecisionEnvelope.fromJson(get(runtime, "/api/v1/projects/pm-mcp-clients/workspace/decisions/Q-031").bodyText())
                                .scope());
                assertEquals(DecisionScope.EPIC,
                        DecisionEnvelope.fromJson(get(runtime, "/api/v1/epics/relay-hardening/decisions/Q-015").bodyText())
                                .scope());
                assertEquals(DecisionScope.MACHINE,
                        DecisionEnvelope.fromJson(get(runtime, "/api/v1/machine/decisions/Q-016").bodyText())
                                .scope());
                assertEquals("setup",
                        DecisionEnvelope.fromJson(get(runtime, "/api/v1/projects/pm-mcp-clients/workspace/decisions/Q-031").bodyText())
                                .blocks());

                // A non-blocking question names no scope it holds.
                assertEquals("nothing",
                        DecisionEnvelope.fromJson(get(runtime, "/api/v1/machine/decisions/Q-016").bodyText())
                                .blocks());
                assertNull(DecisionEnvelope.fromJson(get(runtime, "/api/v1/machine/decisions/Q-016").bodyText())
                        .parts().getFirst().recommendation());
                assertEquals("epic",
                        DecisionEnvelope.fromJson(get(runtime, "/api/v1/epics/relay-hardening/decisions/Q-015").bodyText())
                                .blocks());

                var multi = DecisionEnvelope.fromJson(get(runtime, "/api/v1/plans/storage-v2/decisions/Q-012").bodyText());
                assertEquals(3, multi.parts().size());
                assertEquals("1", multi.parts().getFirst().recommendation());
                assertNotNull(multi.parts().get(1).dependency());
            }
        }

        @Test
        @DisplayName("a waiver requires its reason and records the waiver")
        void waiver() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var noReason = new DecisionAnswerRequest(1, Map.of(), null, null, null, "waive", "",
                        "cli", null, null);
                assertEquals(400, post(runtime, "/api/v1/plans/fix-relay/decisions/WR-2/answer", noReason.toJson()).status());

                var withReason = new DecisionAnswerRequest(1, Map.of(), null, null, null, "waive",
                        Generators.letterStrings(4, 12).next(), "cli", null, null);
                var response = post(runtime, "/api/v1/plans/fix-relay/decisions/WR-2/answer", withReason.toJson());
                assertEquals(200, response.status());
                assertEquals("waived", JsonTree.string(JsonTree.asObject(JsonTree.parse(response.body())),
                        "status"));
            }
        }
    }

    @Nested
    @DisplayName("Answers in the operator's own words")
    class OwnWords {

        @Test
        @DisplayName("reads an option with a condition")
        void optionWithCondition() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var interpretation = interpret(runtime, "rebase, but leave release/0.9 alone, it is frozen");
                assertEquals(InterpretationType.OPTION_WITH_CONDITION, interpretation.interpretationType());
                assertEquals("2", interpretation.mappedOptionKey());
                assertNotNull(interpretation.condition());
            }
        }

        @Test
        @DisplayName("reads a plain option and an own option")
        void optionAndOwnOption() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                assertEquals(InterpretationType.OPTION,
                        interpret(runtime, "rebase onto main").interpretationType());
                assertEquals(InterpretationType.OWN_OPTION,
                        interpret(runtime, "neither, please squash").interpretationType());
            }
        }

        @Test
        @DisplayName("leaves an unclear reading open with its clarification question")
        void unclear() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var interpretation = interpret(runtime, "do whatever the reviewer would do");
                assertEquals(InterpretationType.UNCLEAR, interpretation.interpretationType());
                assertNotNull(interpretation.clarificationQuestion());
            }
        }

        @Test
        @DisplayName("reads a delegation")
        void delegation() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                assertEquals(InterpretationType.DELEGATION,
                        interpret(runtime, "leave it to the team").interpretationType());
            }
        }
    }

    @Nested
    @DisplayName("Answering, later, and withdrawal")
    class Answers {

        @Test
        @DisplayName("answers a decision and removes it from the open list")
        void answers() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var request = new DecisionAnswerRequest(1, Map.of("1", "2"), "2", null,
                        Generators.letterStrings(4, 12).next(), "answer", null, "cli",
                        "terminal-" + Generators.integers(1, 99).next(), null);
                assertEquals(200, post(runtime, "/api/v1/plans/fix-relay/decisions/Q-007/answer", request.toJson()).status());
                assertEquals(404, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status());
            }
        }

        @Test
        @DisplayName("later leaves the decision open")
        void later() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                assertEquals(200, post(runtime, "/api/v1/plans/storage-v2/decisions/Q-012/answer",
                        "{\"revision\":1,\"action\":\"later\"}").status());
                assertEquals(200, get(runtime, "/api/v1/plans/storage-v2/decisions/Q-012").status());
            }
        }

        @Test
        @DisplayName("withdraws a decision and asks it anew naming the one it replaces")
        void withdraws() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                assertEquals(200, post(runtime, "/api/v1/plans/fix-relay/decisions/Q-007/withdraw", "{\"revision\":1}").status());
                assertEquals(404, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status());
                assertEquals(200, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-009").status(),
                        "it is asked anew where it was asked before");
            }
        }

        @Test
        @DisplayName("answers parts, own words, and refuses an unknown decision")
        void partsAndUnknown() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var unknownDecision = "Q-" + Generators.integers(500, 999).next();
                assertEquals(200, post(runtime, "/api/v1/plans/storage-v2/decisions/Q-012/answer",
                        "{\"revision\":1,\"words\":\"" + Generators.letterStrings(4, 12).next() + "\"}").status());
                assertEquals(200, post(runtime, "/api/v1/projects/pm-mcp-clients/workspace/decisions/Q-031/answer",
                        "{\"revision\":1,\"part_answers\":{\"1\":\"2\"}}").status());
                assertEquals(404, post(runtime, "/api/v1/plans/fix-relay/decisions/" + unknownDecision + "/answer", "{}").status());
                assertEquals(404, post(runtime, "/api/v1/plans/fix-relay/decisions/" + unknownDecision + "/withdraw", "{\"revision\":1}").status());
                assertEquals(400, post(runtime, "/api/v1/plans/session-log/decisions/WR-3/answer", "{invalid").status());
            }
        }
    }

    @Nested
    @DisplayName("A decision answered in the other client")
    class AnsweredElsewhere {

        @Test
        @DisplayName("leaves the decision out of the open list")
        void answeredElsewhere() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK
                         + "#decisions.answered-elsewhere")) {
                assertEquals(404, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status());
                var list = (List<?>) JsonTree.parse(get(runtime, "/api/v1/decisions").body());
                assertEquals(7, list.size());
            }
        }

        @Test
        @DisplayName("announces decision.answered and decision.closed")
        void announcesTheEvents() {
            var state = ScenarioLoader.load(StandardScenarios.RUNNING_WORK)
                    .state("decisions.answered-elsewhere");
            var names = state.events().stream().map(EventDefinition::event).toList();
            assertEquals(List.of("decision.answered", "decision.closed"), names);
        }
    }

    @Nested
    @DisplayName("The place of a decision")
    class Place {

        @ParameterizedTest(name = "{0}")
        @CsvSource({"/api/v1/epics/relay-hardening/decisions/Q-015, epic, relay-hardening, pm-mcp-clients",
                "/api/v1/projects/pm-mcp-clients/workspace/decisions/Q-031, workspace, , pm-mcp-clients",
                "/api/v1/machine/decisions/Q-016, machine, , "})
        @DisplayName("every event of a decision names the scope that asked it")
        void eventsNameTheScope(String path, String kind, @Nullable String id, @Nullable String project)
                throws Exception {
            for (var name : List.of("decision.answered", "decision.closed")) {
                var data = eventData(name, path, "{\"revision\":1,\"option\":\"1\"}");
                var scope = JsonTree.asObject(data.get("scope"));

                assertAll(name + " " + scope,
                        () -> assertEquals(kind, scope.get("kind")),
                        () -> assertEquals(id, scope.get("id")),
                        () -> assertEquals(project, scope.get("project_id")),
                        () -> assertTrue(String.valueOf(data.get("address"))
                                .endsWith(path.substring(path.lastIndexOf('/'))), data.toString()));
            }
        }

        @Test
        @DisplayName("two scopes ask a question of the same id, and each is answered at its own path")
        void sameIdInTwoScopes() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var entryId = Generators.letterStrings(4, 10).next();
                runtime.engine().addDecisionAndBroadcast(ofAnEntry(entryId, "Q-007"));
                var ofThePlan = "/api/v1/plans/fix-relay/decisions/Q-007";
                var ofTheEntry = "/api/v1/entries/" + entryId + "/decisions/Q-007";

                assertAll(
                        () -> assertEquals(200, get(runtime, ofThePlan).status()),
                        () -> assertEquals(200, get(runtime, ofTheEntry).status()));
                assertEquals(200, post(runtime, ofTheEntry + "/answer", "{\"revision\":1,\"option\":\"1\"}").status());
                assertAll(
                        () -> assertEquals(200, get(runtime, ofThePlan).status(), "the plan's stays open"),
                        () -> assertEquals(404, get(runtime, ofTheEntry).status()));
            }
        }

        @Test
        @DisplayName("an answer ends the chat of its own decision, not that of another scope with the same id")
        void endsItsOwnChat() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var entryId = Generators.letterStrings(4, 10).next();
                runtime.engine().addDecisionAndBroadcast(ofAnEntry(entryId, "Q-007"));
                var ofThePlan = "/api/v1/plans/fix-relay/decisions/Q-007";
                var ofTheEntry = "/api/v1/entries/" + entryId + "/decisions/Q-007";
                post(runtime, ofThePlan + "/chat", "");
                post(runtime, ofTheEntry + "/chat", "");

                assertEquals(200, post(runtime, ofTheEntry + "/answer", "{\"revision\":1,\"option\":\"1\"}").status());

                assertAll(
                        () -> assertFalse(chatAt(runtime, ofThePlan).state().isEnded(), "the plan's chat goes on"),
                        () -> assertTrue(chatAt(runtime, ofTheEntry).state().isEnded(), "the entry's has ended"));
            }
        }

        @ParameterizedTest(name = "{0} {1}")
        @CsvSource({"plan, storage-v2, , true, true", "plan, fix-relay, , false, true", "entry, ent-41, , true, false",
                "workspace, , pm-mcp-clients, true, true", "machine, , , true, true"})
        @DisplayName("an answer in a scope ends the chat of that scope alone, also where the decision is not open")
        void endsTheChatOfItsScope(String kind, @Nullable String id, @Nullable String project, boolean planGoesOn,
                boolean entryGoesOn) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var ofThePlan = "/api/v1/plans/fix-relay/decisions/Q-907";
                var ofTheEntry = "/api/v1/entries/ent-41/decisions/Q-907";
                post(runtime, ofThePlan + "/chat", "");
                post(runtime, ofTheEntry + "/chat", "");
                var scope = new LinkedHashMap<String, Object>();
                scope.put("kind", kind);
                scope.put("id", id);
                scope.put("project_id", project);

                var answer = post(runtime, "/mock/broadcast", Broadcasts.sorted(JsonTree.write(Map.of("event", "decision.answered",
                        "data", Map.of("id", "Q-907", "scope", scope)))));

                assertAll(
                        () -> assertEquals(200, answer.status(), answer.bodyText()),
                        () -> assertEquals(planGoesOn, !chatAt(runtime, ofThePlan).state().isEnded(), "the plan's"),
                        () -> assertEquals(entryGoesOn, !chatAt(runtime, ofTheEntry).state().isEnded(), "the entry's"));
            }
        }

        private static ChatResource chatAt(MockRuntime runtime, String decision) throws Exception {
            return ChatResource.fromJson(get(runtime, decision + "/chat").bodyText());
        }

        @Test
        @DisplayName("a decision is served with the project it names, whatever its subject reads like")
        void namedProject() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var project = Generators.letterStrings(4, 10).next();
                runtime.engine().addDecisionAndBroadcast(DecisionEnvelope.fromMap(Map.of("id", "Q-907", "scope", "epic",
                        "title", Generators.letterStrings(4, 10).next(), "subject", "epic relay-hardening",
                        "project", project)));

                var read = get(runtime, "/api/v1/epics/relay-hardening/decisions/Q-907");

                assertEquals(project, DecisionEnvelope.fromJson(read.bodyText()).project());
            }
        }

        @Test
        @DisplayName("a decision that does not say which entry asked it is refused")
        void entryWithoutItsId() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var nameless = DecisionEnvelope.fromMap(Map.of("id", "Q-041", "scope", "entry",
                        "title", Generators.letterStrings(4, 10).next(), "subject", "start in pm-mcp-clients"));
                var engine = runtime.engine();

                assertThrows(IllegalArgumentException.class, () -> engine.addDecisionAndBroadcast(nameless));
            }
        }

        @Test
        @DisplayName("a simulated opening that says only its subject is announced as the runtime announces it")
        void simulatedOpening() throws Exception {
            var opened = eventData("decision.opened", runtime -> post(runtime, "/mock/broadcast", Broadcasts.sorted("""
                    {"event":"decision.opened","data":{"id":"Q-907","revision":1,"subject":"plan storage-v2"}}""")));

            assertAll(opened.toString(),
                    () -> assertEquals("storage-v2/Q-907", opened.get("address")),
                    () -> assertEquals(1, JsonTree.integer(opened, "revision")),
                    () -> assertEquals("plan", JsonTree.asObject(opened.get("scope")).get("kind")),
                    () -> assertNull(opened.get("decision"), "a client reads the decision at its address"));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"{\"channel\":\"web\"}", "{\"id\":\"Q-907\",\"channel\":\"web\"}",
                "{\"id\":\"Q-907\",\"scope\":\"setup\",\"channel\":\"web\"}"})
        @DisplayName("a simulated opening that names no decision is announced as it was written and opens nothing")
        void simulatedNothing(String data) throws Exception {
            var opened = eventData("decision.opened", runtime -> {
                var answer = post(runtime, "/mock/broadcast", Broadcasts.sorted("{\"event\":\"decision.opened\",\"data\":" + data + "}"));
                assertEquals(200, answer.status(), answer.bodyText());
                assertFalse(get(runtime, "/api/v1/decisions").bodyText().contains("Q-907"));
            });

            assertAll(opened.toString(),
                    () -> assertNull(opened.get("channel"), "the catalogue gives decision.opened no channel"),
                    () -> assertNull(opened.get("address")));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"decision.answered", "decision.closed"})
        @DisplayName("a simulated end that says only the id is announced with the scope of the open decision, and closes it")
        void simulatedEnd(String name) throws Exception {
            var ended = eventData(name, runtime -> {
                post(runtime, "/mock/broadcast",
                        Broadcasts.sorted("{\"event\":\"" + name + "\",\"data\":{\"id\":\"Q-015\",\"channel\":\"web\"}}"));
                assertEquals(404, get(runtime, "/api/v1/epics/relay-hardening/decisions/Q-015").status());
            });

            assertAll(ended.toString(),
                    () -> assertEquals("relay-hardening/Q-015", ended.get("address")),
                    () -> assertEquals("epic", JsonTree.asObject(ended.get("scope")).get("kind")),
                    () -> assertEquals("decision.answered".equals(name) ? "web" : null, ended.get("channel"),
                            "only an answer names a channel"));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"\"scope\":{\"kind\":\"plan\",\"id\":\"fix-relay\"}", "\"address\":\"fix-relay/Q-007\""})
        @DisplayName("a simulated end closes the decision of the scope it names, of two with one id")
        void simulatedEndOfOneOfTwo(String named) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var entryId = Generators.letterStrings(4, 10).next();
                runtime.engine().addDecisionAndBroadcast(ofAnEntry(entryId, "Q-007"));

                var answer = post(runtime, "/mock/broadcast",
                        Broadcasts.sorted("{\"event\":\"decision.closed\",\"data\":{\"id\":\"Q-007\"," + named + "}}"));

                assertAll(
                        () -> assertEquals(200, answer.status(), answer.bodyText()),
                        () -> assertEquals(404, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status()),
                        () -> assertEquals(200,
                                get(runtime, "/api/v1/entries/" + entryId + "/decisions/Q-007").status()));
            }
        }

        @Test
        @DisplayName("a simulated end that two open decisions fit is refused and closes neither")
        void simulatedEndOfNoneOfTwo() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var entryId = Generators.letterStrings(4, 10).next();
                runtime.engine().addDecisionAndBroadcast(ofAnEntry(entryId, "Q-007"));

                var answer = post(runtime, "/mock/broadcast",
                        Broadcasts.sorted("{\"event\":\"decision.closed\",\"data\":{\"id\":\"Q-007\"}}"));

                assertAll(
                        () -> assertEquals(400, answer.status(), answer.bodyText()),
                        () -> assertTrue(answer.bodyText().contains("fix-relay/Q-007"), answer.bodyText()),
                        () -> assertTrue(answer.bodyText().contains(entryId + "/Q-007"), answer.bodyText()),
                        () -> assertEquals(200, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status()),
                        () -> assertEquals(200,
                                get(runtime, "/api/v1/entries/" + entryId + "/decisions/Q-007").status()));
            }
        }

        @ParameterizedTest(name = "revision {0} is served as {1}")
        @CsvSource({"2, 2", "1, 1"})
        @DisplayName("a simulated opening of a newer revision is served as it was announced")
        void simulatedRevision(int announced, int served) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var title = Generators.letterStrings(4, 10).next();

                post(runtime, "/mock/broadcast", Broadcasts.sorted("""
                        {"event":"decision.opened","data":{"id":"Q-007","revision":%d,"subject":"plan fix-relay",
                         "title":"%s"}}""".formatted(announced, title)));

                var read = DecisionEnvelope.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").bodyText());
                assertAll(
                        () -> assertEquals(served, read.revision()),
                        () -> assertEquals(announced > 1, title.equals(read.title()), read.title()));
            }
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"Q-007, plan, fix-relay", "Q-015, epic, relay-hardening", "Q-031, project, pm-mcp-clients"})
        @DisplayName("a search names what asked it, never its subject as a plan")
        void foundWhereItIsAsked(String id, String member, String place) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var matches = JsonTree.asArray(
                        JsonTree.asObject(JsonTree.parse(get(runtime, "/api/v1/find?q=" + id).body())).get("matches"));
                var match = matches.stream().map(JsonTree::asObject)
                        .filter(found -> id.equals(found.get("id"))).findFirst().orElseThrow();

                assertAll(match.toString(),
                        () -> assertEquals(place, JsonTree.asObject(match.get(member)).get("id")),
                        () -> assertEquals("plan".equals(member), match.get("plan") != null));
            }
        }
    }

    @Nested
    @DisplayName("The decision.answered payload")
    class AnsweredPayload {

        @Test
        @DisplayName("an answer on the Unix socket is the terminal's, and names no device whatever the body says")
        void answerWithoutDevice() throws Exception {
            var data = answeredData("{\"revision\":1,\"option\":\"2\",\"channel\":\"web\"}");

            assertAll(
                    () -> assertEquals("fix-relay/Q-007", data.get("address")),
                    () -> assertEquals("cli", data.get("channel"), "the channel is the listener's"),
                    () -> assertFalse(data.containsKey("device"), data.toString()));
        }

        @Test
        @DisplayName("an answer carries no device on the socket, even one the body names")
        void answerWithDevice() throws Exception {
            var device = Generators.letterStrings(3, 12).next();

            var data = answeredData("{\"revision\":1,\"option\":\"2\",\"channel\":\"web\",\"device\":\"" + device + "\"}");

            assertAll(
                    () -> assertEquals("cli", data.get("channel"), "the channel is the listener's"),
                    () -> assertFalse(data.containsKey("device"), data.toString()));
        }

        private static Map<String, Object> answeredData(String answer) throws Exception {
            return eventData("decision.answered", "/api/v1/plans/fix-relay/decisions/Q-007", answer);
        }
    }

    @Nested
    @DisplayName("A withdrawn decision")
    class Withdrawn {

        @Test
        @DisplayName("leaves the decision out and keeps the replacement")
        void withdrawn() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK + "#decisions.withdrawn")) {
                assertEquals(404, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status());
                assertEquals(200, get(runtime, "/api/v1/plans/drop-legacy-api/decisions/Q-009").status());
            }
        }

        @Test
        @DisplayName("announces decision.changed with the replacement")
        void announcesTheChange() {
            var state = ScenarioLoader.load(StandardScenarios.RUNNING_WORK).state("decisions.withdrawn");
            assertEquals(1, state.events().size());
            assertEquals("decision.changed", state.events().getFirst().event());
            var data = JsonTree.asObject(state.events().getFirst().data());
            assertEquals("fix-relay/Q-007", JsonTree.string(data, "address"));
            assertEquals("Q-009", JsonTree.string(JsonTree.object(data, EventDefinition.OWN_MEMBER), "replaced_by"),
                    "the replacement is the mock's own fact, which no client is sent");
        }
    }

    @Nested
    @DisplayName("Refusals in the catalogue's codes")
    class Refusals {

        @Test
        @DisplayName("an unknown decision is scope_not_found when read, answered, withdrawn, or interpreted")
        void unknownDecision() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var unknown = "/api/v1/plans/fix-relay/decisions/Q-" + Generators.integers(500, 999).next();
                var refusals = List.of(
                        get(runtime, unknown),
                        post(runtime, unknown + "/answer", JsonTree.write(Map.of("revision", 1, "option", "1"))),
                        post(runtime, unknown + "/withdraw", "{\"revision\":1}"),
                        post(runtime, unknown + "/interpret", JsonTree.write(Map.of("words", "rebase"))));
                for (var refusal : refusals) {
                    assertEquals(404, refusal.status());
                    assertEquals(ApiErrorCode.SCOPE_NOT_FOUND, ApiErrorCode.fromWireOrNull(errorOf(refusal)),
                            refusal.bodyText());
                }
            }
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"Q-007/answer, option, 1", "Q-007/answer, action, later", "Q-007/withdraw, note, n",
                "WR-2/answer, action, waive"})
        @DisplayName("an act against an older revision is refused conflict with the current one and records nothing")
        void olderRevision(String act, String member, String value) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var id = act.substring(0, act.indexOf('/'));
                var path = "/api/v1/plans/fix-relay/decisions/";
                var shown = JsonTree.asObject(JsonTree.parse(get(runtime, path + id).body()));
                var changed = new LinkedHashMap<>(Objects.requireNonNull(shown));
                changed.put("revision", 2);
                runtime.engine().addDecisionAndBroadcast(DecisionEnvelope.fromMap(changed));

                var refused = post(runtime, path + act, JsonTree.write(Map.of("revision", 1, member, value,
                        "reason", Generators.letterStrings(4, 12).next())));

                var body = JsonTree.asObject(JsonTree.parse(refused.body()));
                assertAll(
                        () -> assertEquals(409, refused.status()),
                        () -> assertEquals("conflict", JsonTree.string(body, "error")),
                        () -> assertEquals(2, JsonTree.integer(body, "revision")),
                        () -> assertEquals(200, get(runtime, path + id).status(), "it stays open"));
            }
        }

        @ParameterizedTest(name = "{0} {1}")
        @CsvSource({"answer, 1.5", "answer, 4294967297", "withdraw, 1.5", "withdraw, 4294967297"})
        @DisplayName("an act that names a revision that is no whole number of the range is refused and records nothing")
        void noWholeRevision(String act, String revision) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var path = "/api/v1/plans/fix-relay/decisions/Q-007";

                var refused = post(runtime, path + "/" + act, "{\"revision\":" + revision + ",\"option\":\"1\"}");

                assertAll(
                        () -> assertEquals(400, refused.status()),
                        () -> assertEquals(ApiErrorCode.INVALID_ARGUMENTS,
                                ApiErrorCode.fromWireOrNull(errorOf(refused))),
                        () -> assertEquals(200, get(runtime, path).status(), "it stays open"));
            }
        }

        @Test
        @DisplayName("an answer never takes a revision that was published while it was read")
        void revisionPublishedMeanwhile() throws Exception {
            try (var runtime = MockRuntime.start(STATE); var other = Executors.newSingleThreadExecutor()) {
                var path = "/api/v1/plans/fix-relay/decisions/Q-007";
                var first = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(get(runtime, path).body())));
                var changed = new LinkedHashMap<>(first);
                changed.put("revision", 2);
                var next = DecisionEnvelope.fromMap(changed);
                for (var i = 0; i < 150; i++) {
                    runtime.engine().addDecisionAndBroadcast(DecisionEnvelope.fromMap(first));
                    var together = new CyclicBarrier(2);
                    var published = other.submit(() -> {
                        together.await();
                        LockSupport.parkNanos(Generators.integers(0, 600_000).next());
                        runtime.engine().addDecisionAndBroadcast(next);
                        return true;
                    });
                    together.await();
                    post(runtime, path + "/answer", "{\"revision\":1,\"option\":\"1\"}");
                    assertTrue(published.get());
                    assertEquals(200, get(runtime, path).status(), "revision 2 stays open, in round " + i);
                }
            }
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"answer", "withdraw"})
        @DisplayName("an act that names no revision is refused and records nothing")
        void withoutRevision(String act) throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var path = "/api/v1/plans/fix-relay/decisions/Q-007";

                var refused = post(runtime, path + "/" + act, JsonTree.write(Map.of("option", "1")));

                assertAll(
                        () -> assertEquals(400, refused.status()),
                        () -> assertEquals(ApiErrorCode.INVALID_ARGUMENTS,
                                ApiErrorCode.fromWireOrNull(errorOf(refused))),
                        () -> assertEquals(200, get(runtime, path).status(), "it stays open"));
            }
        }

        @Test
        @DisplayName("a body that is no answer object is refused and chooses nothing for the operator")
        void unreadableAnswer() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var unreadable = post(runtime, "/api/v1/plans/fix-relay/decisions/Q-007/answer",
                        "{" + Generators.letterStrings(4, 12).next());
                assertEquals(400, unreadable.status());
                assertEquals(ApiErrorCode.INVALID_ARGUMENTS, ApiErrorCode.fromWireOrNull(errorOf(unreadable)));
                assertEquals(200, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status(),
                        "the decision stays open");
            }
        }

        @Test
        @DisplayName("an answer that names no choice is refused and the decision stays open")
        void answerWithoutChoice() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var noChoice = post(runtime, "/api/v1/plans/fix-relay/decisions/Q-007/answer",
                        JsonTree.write(Map.of("revision", 1, "channel", "cli",
                                "note", Generators.letterStrings(4, 12).next())));

                assertEquals(400, noChoice.status());
                assertEquals(ApiErrorCode.INVALID_ARGUMENTS, ApiErrorCode.fromWireOrNull(errorOf(noChoice)));
                assertEquals(200, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status(),
                        "an answer that chooses nothing leaves the decision open");
            }
        }

        @Test
        @DisplayName("words that are no object are refused, words under own_words are read")
        void interpretBody() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var unreadable = post(runtime, "/api/v1/plans/fix-relay/decisions/Q-007/interpret",
                        "[\"" + Generators.letterStrings(4, 12).next() + "\"]");
                assertEquals(400, unreadable.status());
                assertEquals(ApiErrorCode.INVALID_ARGUMENTS, ApiErrorCode.fromWireOrNull(errorOf(unreadable)));

                var ownWords = post(runtime, "/api/v1/plans/fix-relay/decisions/Q-007/interpret",
                        JsonTree.write(Map.of("own_words", "neither, squash it")));
                assertEquals(200, ownWords.status());
                assertEquals(InterpretationType.OWN_OPTION,
                        DecisionInterpretation.fromJson(ownWords.bodyText()).interpretationType());
            }
        }
    }

    @Nested
    @DisplayName("The plan form of a decision, and a waiver put off")
    class OtherForms {

        @Test
        @DisplayName("serves a plan's decisions at the plan's path and answers one there in own words")
        void planPath() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var listed = (List<?>) JsonTree.parse(get(runtime, "/api/v1/plans/fix-relay/decisions").body());
                assertFalse(listed.isEmpty());
                for (var item : listed) {
                    assertEquals("fix-relay", ((Map<?, ?>) item).get("plan"));
                }

                assertEquals("Q-007", DecisionEnvelope.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").bodyText()).id());
                var words = "words " + Generators.letterStrings(4, 12).next();
                var answered = post(runtime, "/api/v1/plans/fix-relay/decisions/Q-007/answer",
                        JsonTree.write(Map.of("revision", 1, "words", words, "channel", "cli")));
                assertEquals(200, answered.status());
                assertEquals(words, JsonTree.string(JsonTree.asObject(JsonTree.parse(answered.body())), "answer"));
                assertEquals(404, get(runtime, "/api/v1/plans/fix-relay/decisions/Q-007").status());
            }
        }

        @Test
        @DisplayName("a waiver put off for later stays open and is then declined with its reason")
        void waiverLaterThenDeclined() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var later = post(runtime, "/api/v1/plans/fix-relay/decisions/WR-2/answer",
                        JsonTree.write(Map.of("revision", 1, "option", "later")));
                assertEquals(200, later.status());
                assertEquals("open", JsonTree.string(JsonTree.asObject(JsonTree.parse(later.body())), "status"));
                assertEquals(200, get(runtime, "/api/v1/plans/fix-relay/decisions/WR-2").status());

                var reason = Generators.letterStrings(4, 12).next();
                var declined = post(runtime, "/api/v1/plans/fix-relay/decisions/WR-2/answer",
                        JsonTree.write(Map.of("revision", 1, "action", "decline", "reason", reason)));
                assertEquals(200, declined.status());
                var body = JsonTree.asObject(JsonTree.parse(declined.body()));
                assertEquals("declined", JsonTree.string(body, "status"));
                assertEquals(reason, JsonTree.string(body, "reason"));
                assertEquals(404, get(runtime, "/api/v1/plans/fix-relay/decisions/WR-2").status());
            }
        }
    }

    @Test
    @DisplayName("refuses a waiver action that is neither waive, decline nor later, and grants nothing")
    void waiverWithAnUnknownActionIsRefused() throws Exception {
        try (var runtime = MockRuntime.start(STATE)) {
            var unknown = Generators.letterStrings(1, 8).next().toLowerCase();
            var action = MockRuntimeEngine.WAIVER_ACTIONS.contains(unknown) ? unknown + "x" : unknown;

            var refused = post(runtime, "/api/v1/plans/fix-relay/decisions/WR-2/answer",
                    JsonTree.write(Map.of("revision", 1, "action", action, "reason", Generators.letterStrings(4, 12).next())));

            assertEquals(400, refused.status());
            assertEquals("invalid_arguments",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(refused.body())), "error"));
            assertEquals(200, get(runtime, "/api/v1/plans/fix-relay/decisions/WR-2").status(), "the request stays open");
        }
    }

    @Test
    @DisplayName("refuses a waiver answer that names no action, and grants nothing")
    void waiverWithoutAnActionIsRefused() throws Exception {
        try (var runtime = MockRuntime.start(STATE)) {
            var refused = post(runtime, "/api/v1/plans/fix-relay/decisions/WR-2/answer",
                    JsonTree.write(Map.of("revision", 1, "reason", Generators.letterStrings(4, 12).next())));

            assertEquals(400, refused.status());
            assertEquals("invalid_arguments",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(refused.body())), "error"));
            assertEquals(200, get(runtime, "/api/v1/plans/fix-relay/decisions/WR-2").status(), "the request stays open");
        }
    }

    @Test
    @DisplayName("keeps a decision added at runtime")
    void addedDecision() throws Exception {
        try (var runtime = MockRuntime.start(STATE)) {
            var decisionId = "Q-" + Generators.integers(500, 999).next();
            var plan = Generators.letterStrings(4, 10).next();
            var custom = new DecisionEnvelope(decisionId, 1, Generators.letterStrings(4, 10).next(), null,
                    "plan " + plan,
                    DecisionScope.PLAN, "refine", "planner", "plan", Reversibility.REVERSIBLE,
                    null, null, List.of(), Instant.now(), false, null, null, null, null, null, null, null);
            runtime.engine().addDecisionAndBroadcast(custom);
            assertEquals(200, get(runtime, "/api/v1/plans/" + plan + "/decisions/" + decisionId).status());
        }
    }

    /** A decision of a start's entry; no scenario state holds one. */
    private static DecisionEnvelope ofAnEntry(String entryId, String id) throws Exception {
        return DecisionEnvelope.fromMap(Map.of("id", id, "title", Generators.letterStrings(4, 10).next(),
                "scope", "entry", "subject", "start in pm-mcp-clients", "address", entryId + "/" + id));
    }

    private static DecisionInterpretation interpret(MockRuntime runtime, String words) throws Exception {
        var response = post(runtime, "/api/v1/plans/fix-relay/decisions/Q-007/interpret",
                JsonTree.write(Map.of("words", words)));
        assertEquals(200, response.status());
        return DecisionInterpretation.fromJson(response.bodyText());
    }

    private static String errorOf(HttpResponse response) throws Exception {
        return JsonTree.string(JsonTree.asObject(JsonTree.parse(response.body())), "error");
    }

    private static HttpResponse get(MockRuntime runtime, String path) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.get(path).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }

    private static HttpResponse post(MockRuntime runtime, String path, String body) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.json("POST", path, body).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }

    /** @return the data of the first event of that name after the decision at the path was answered */
    private static Map<String, Object> eventData(String name, String path, String answer) throws Exception {
        return eventData(name, runtime -> assertEquals(200, post(runtime, path + "/answer", answer).status()));
    }

    /** @return the data of the first event of that name after the act */
    private static Map<String, Object> eventData(String name, ThrowingConsumer<MockRuntime> act) throws Exception {
        try (var runtime = MockRuntime.start(STATE)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader(AUTH_HEADER, auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                assertDoesNotThrow(() -> act.accept(runtime));

                // The stream stays open, so a missing event would block the read: the wait is bounded, and
                // leaving the try closes the exchange, which ends a read still waiting.
                return assertTimeoutPreemptively(ANSWERED_WAIT, () -> {
                    for (var i = 0; i < 20; i++) {
                        var event = sse.next();
                        assertNotNull(event, "the stream ended before " + name);
                        if (name.equals(event.event())) {
                            return JsonTree.asObject(JsonTree.parse(event.data()));
                        }
                    }
                    return fail("no " + name + " among the first 20 events");
                }, () -> "no " + name + " within " + ANSWERED_WAIT.toSeconds() + " s of the answer");
            }
        }
    }
}
