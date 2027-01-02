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

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.interaction.OperatorLink;
import de.planmarshall.api.interaction.OperatorScopeKind;
import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.AutoResultItem;
import de.planmarshall.api.onboarding.AutoResultReason;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.DocumentsMode;
import de.planmarshall.api.onboarding.HarnessScanResult;
import de.planmarshall.api.onboarding.HarnessVerification;
import de.planmarshall.api.onboarding.HarnessVerificationStage;
import de.planmarshall.api.onboarding.MachineOnboardingState;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.api.onboarding.MachineSettingsUpdateResult;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.onboarding.TokenUsageCoverage;
import de.planmarshall.api.speech.SpeechProvider;
import de.planmarshall.mock.runtime.MockRuntimeEngine;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.ScenarioRegistry;
import de.planmarshall.mock.scenario.StateDefinition;

@DisplayName("OnboardingScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class OnboardingScenarioTest {

    private static final String STATE_VERIFY_PROVIDERS = "settings.verify-providers";
    private static final String STATE_PROVIDERS_VERIFIED = "providers.verified";
    private static final String LINK_SETTINGS = "settings";

    @Test
    @DisplayName("carries the value, toggle and secret link params and the speech and steward states")
    void shouldCarryTheNewOnboardingStatesAndParams() {
        var scenario = ScenarioLoader.load(StandardScenarios.ONBOARDING);
        assertAll(
                () -> assertNotNull(scenario.states().get("roles.propose")),
                () -> assertNotNull(scenario.states().get("roles.speech-consent")));
        assertTrue(paramTypes(scenario, "language.choose", "set").containsKey("language_interface"),
                "the language state carries the value field");
        assertTrue(paramTypes(scenario, "catalogue.select", "set").containsKey("models"),
                "the catalogue state carries the toggle");
        assertTrue(linkIds(scenario, "providers.credentials").stream().anyMatch(id -> id.startsWith("set:")),
                "the credential state carries the set:<key> link");
        assertEquals("job", stateKind(scenario, "roles.propose"),
                "roles.propose is the job the catalogue names");
    }

    private static List<String> linkIds(Scenario scenario, String state) {
        var representation = JsonTree.asObject(scenario.states().get(state).representation());
        var links = JsonTree.asArray(representation.get("links"));
        return links.stream()
                .map(JsonTree::asObject)
                .map(link -> JsonTree.string(link, "id"))
                .toList();
    }

    private static List<Map<String, Object>> factRows(Scenario scenario, String state, String member) {
        var representation = JsonTree.asObject(scenario.states().get(state).representation());
        var rows = JsonTree.asArray(JsonTree.asObject(representation.get("facts")).get(member));
        return rows.stream().map(JsonTree::asObject).toList();
    }

    private static String stateKind(Scenario scenario, String state) {
        var representation = JsonTree.asObject(scenario.states().get(state).representation());
        var stateMap = JsonTree.asObject(representation.get("state"));
        return JsonTree.string(stateMap, "kind");
    }

    private static String linkNext(Scenario scenario, String state, String linkId) {
        var links = scenario.states().get(state).links();
        return links.containsKey(linkId) ? links.get(linkId).next() : null;
    }

    private static Map<String, Object> paramTypes(Scenario scenario, String state, String link) {
        var representation = JsonTree.asObject(scenario.states().get(state).representation());
        var links = JsonTree.asArray(representation.get("links"));
        for (var element : links) {
            var map = JsonTree.asObject(element);
            if (link.equals(JsonTree.string(map, "id"))) {
                var params = JsonTree.asObject(map.get("params"));
                return params != null ? params : Map.of();
            }
        }
        return Map.of();
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("the choice of the speech methods takes the members of a provider the contract names")
    void shouldOfferTheMembersOfASpeechProvider(String name) {
        var expected = new HashSet<>(Set.of("methods", "model_path"));
        Stream.of(SpeechProvider.Field.values()).map(SpeechProvider.Field::wireValue).forEach(expected::add);

        assertEquals(expected, paramTypes(ScenarioLoader.load(name), "roles.speech", "allow").keySet());
    }

    @Test
    @DisplayName("loads the onboarding scenario and registers it among the standard scenarios")
    void shouldLoadOnboardingScenario() throws Exception {
        assertTrue(StandardScenarios.ALL.contains(StandardScenarios.ONBOARDING));
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            assertEquals(StandardScenarios.ONBOARDING, runtime.currentScenarioName());
            assertEquals("onboard.mode", runtime.currentStateName());
        }
    }

    @Test
    @DisplayName("every state carries an OperatorStateResource whose links the scenario links serve")
    void shouldDecodeEveryStateAsAnOperatorState() throws Exception {
        var scenario = ScenarioLoader.load(StandardScenarios.ONBOARDING);
        // The consolidation of the guided, entry, device, and shared-interaction cases.
        assertTrue(scenario.states().size() >= 60, "states: " + scenario.states().size());

        for (var entry : scenario.states().entrySet()) {
            var representation = JsonTree.asObject(entry.getValue().representation());
            assertNotNull(representation, entry.getKey());
            var state = OperatorStateResource.fromMap(representation);

            assertEquals(MockRuntimeEngine.servedStateId(entry.getKey()), state.stateId(), "state id of " + entry.getKey());
            assertEquals(OperatorScopeKind.MACHINE, state.scope().kind());
            assertEquals(entry.getValue().links().keySet(),
                    state.links().stream().map(OperatorLink::id).collect(Collectors.toSet()),
                    "operator links of " + entry.getKey());
        }
    }

    @Nested
    @DisplayName("Guided run")
    class GuidedRun {

        @Test
        @DisplayName("steps the aspects, holds on a declined consent, and broadcasts progress.changed")
        void shouldStepThroughTheAspects() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth.get("Authorization")))) {
                    assertTrue(exchange.isEventStream());
                    var sse = exchange.events();

                    assertEquals("language.choose", step(client, auth, "begin").get("state"));

                    // language.choose -> harness.consent crosses the language aspect
                    var next = step(client, auth, "set");
                    assertEquals("harness.consent", next.get("state"));

                    var event = sse.next();
                    assertNotNull(event);
                    assertEquals("progress.changed", event.event());
                    var data = JsonTree.asObject(JsonTree.parse(event.data()));
                    // The language, step 1 of the design's 8, is the last step done: step 2, the
                    // ecosystems, has no state here and was asked of nobody.
                    assertEquals(1, JsonTree.integer(data, "done"));
                    assertEquals(8, JsonTree.integer(data, "of"));

                    // a declined required consent stays
                    assertEquals("harness.consent", step(client, auth, "no").get("state"));
                    // accepting it moves on
                    var chosen = step(client, auth, "yes");
                    assertEquals("harness.choose", chosen.get("state"));
                    assertEquals(1, JsonTree.integer(chosen, "completed_steps"));
                    assertNotEquals(Boolean.TRUE, chosen.get("auto"));
                }
            }
        }

        @Test
        @DisplayName("serves the current state over GET /api/v1/onboarding/state")
        void shouldServeCurrentState() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var res = client.send(HttpRequest.get("/api/v1/onboarding/state")
                        .withHeader("Authorization", auth.get("Authorization")));
                assertEquals(200, res.status());
                var map = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
                var state = MachineOnboardingState.fromMap(map);
                assertEquals("onboard.mode", state.state());
                assertFalse(state.auto());
                assertEquals(0, state.completedSteps());
            }
        }

        @Test
        @DisplayName("starts the automatic run at its consent")
        void shouldStartAutomaticRun() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var res = client.send(HttpRequest.json("POST", "/api/v1/onboarding/auto", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, res.status());
                var map = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
                assertEquals("auto.consent", JsonTree.string(map, "state"));
                assertEquals(Boolean.TRUE, JsonTree.bool(map, "auto"));
            }
        }

        @Test
        @DisplayName("serves the recorded summary of each done step")
        void shouldServeStepSummaries() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("harness.choose");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var res = client.send(HttpRequest.get("/api/v1/onboarding/state")
                        .withHeader("Authorization", auth));
                assertEquals(200, res.status());
                var map = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
                var summaries = JsonTree.asObject(map.get("step_summaries"));

                // Only the step the run has passed reports a summary; the current one does not.
                assertEquals(1, summaries.size());
                assertEquals("English, models English", JsonTree.string(summaries, "1"));
                assertFalse(summaries.containsKey("2"));
                assertFalse(summaries.containsKey("3"));
            }
        }

        @Test
        @DisplayName("serves the automatic run's result items with their closed reasons")
        void shouldServeAutoResultItems() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var res = client.send(HttpRequest.get("/api/v1/onboarding/state")
                        .withHeader("Authorization", auth));
                assertEquals(200, res.status());
                var state = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
                var items = AutoResultItem.listFromJson(JsonTree.write(state.get("results")));

                assertEquals(OnboardingAspect.values().length, items.size());
                var harness = items.stream()
                        .filter(item -> item.aspect() == OnboardingAspect.HARNESSES).findFirst().orElseThrow();
                assertEquals(AutoResultReason.ALL_SUPPORTED, harness.reason());
            }
        }

        @Test
        @DisplayName("runs a Change from auto.result through the aspect and back to auto.result")
        void shouldRunAChangeThroughTheAspect() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                // The catalogue routes a change as a later run of that aspect: `onboard.next` calls
                // the aspect and its return leads back to the result (14-machine-onboarding.adoc:61-62).
                assertEquals("language.choose", step(client, auth, "change:language").get("state"));
                assertEquals("auto.result", step(client, auth, "set").get("state"));
            }
        }

        @Test
        @DisplayName("returns a Change taken by its published href to the automatic result")
        void shouldReturnAChangeTakenByHref() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                // The state's own href, as a client that follows the published link sends it.
                var changed = client.send(HttpRequest.json("POST",
                        "/api/v1/onboarding/settings/reconfigure/language", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, changed.status());
                assertEquals("language.choose", currentState(client, auth));

                var done = client.send(HttpRequest.json("POST", "/api/v1/onboarding/language/set", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, done.status());
                assertEquals("auto.result", currentState(client, auth));
            }
        }

        @Test
        @DisplayName("forgets the result a harness Change came from once its consent is left for the settings")
        void shouldForgetTheResultOnceTheConsentIsLeftForTheSettings() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                assertEquals("harness.consent", step(client, auth, "change:harness").get("state"));
                assertEquals("settings.choose", step(client, auth, "step_out").get("state"));
                assertEquals("language.choose", step(client, auth, "reconfigure:language").get("state"));

                // The run from the result ended with the way to the settings: this one is the settings'.
                assertEquals("settings.choose", step(client, auth, "set").get("state"));
            }
        }

        @Test
        @DisplayName("keeps a harness Change from auto.result open through Look again, and returns to auto.result after it")
        void shouldKeepTheRunFromTheResultThroughLookAgain() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());
                runtime.goToState("auto.result");

                step(client, auth, "change:harness");
                step(client, auth, "yes");
                // Look again reads the harnesses once more: the run is not over.
                assertEquals("harness.choose", step(client, auth, "recheck").get("state"));

                assertEquals("auto.result", step(client, auth, "set").get("state"));
            }
        }

        @Test
        @DisplayName("runs a harness Change from auto.result through its consent and back to auto.result")
        void shouldRunAHarnessChangeThroughItsConsent() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                assertEquals("harness.consent", step(client, auth, "change:harness").get("state"));
                assertEquals("harness.choose", step(client, auth, "yes").get("state"));
                assertEquals("auto.result", step(client, auth, "set").get("state"));
            }
        }

        @Test
        @DisplayName("keeps the harness consent when the Change's consent is declined, as the catalogue keeps the scope")
        void shouldReturnADeclinedHarnessChangeToItsReconfigureState() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var consent = step(client, auth, "change:harness");
                assertEquals("harness.consent", consent.get("state"));
                // The state serves the two answers the test takes: a client posts the served href.
                var links = JsonTree.asObject(consent.get("links"));
                assertEquals("/api/v1/onboarding/harness/decline",
                        JsonTree.string(JsonTree.asObject(links.get("no")), "href"));
                assertEquals("/api/v1/onboarding/harness/scan",
                        JsonTree.string(JsonTree.asObject(links.get("yes")), "href"));

                assertEquals("harness.consent", step(client, auth, "no").get("state"));
            }
        }

        @Test
        @DisplayName("records the harness choice a Change's set posts, and serves it back in the config")
        void shouldRecordTheHarnessChoiceOfASet() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                assertEquals("harness.consent", step(client, auth, "change:harness").get("state"));
                assertEquals("harness.choose", step(client, auth, "yes").get("state"));

                var chosen = Map.<String, Object>of(
                        "harnesses", List.of("opencode"),
                        "default", "opencode");
                var set = client.send(HttpRequest.json("POST", "/api/v1/onboarding/harness/set",
                        JsonTree.write(chosen))
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, set.status());

                var config = client.send(HttpRequest.get("/api/v1/config")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, config.status());
                var values = JsonTree.asArray(JsonTree.parse(config.body()));
                assertNotNull(values);
                assertEquals("opencode", configValue(values, "harness.default"),
                        "the default the set recorded is served back");
                assertEquals("opencode", configValue(values, "harness.enrolled"),
                        "the harnesses the set recorded are served back");
            }
        }

        @Test
        @DisplayName("records the harness choice a client posts at the onboarding step route")
        void shouldRecordTheHarnessChoiceAtTheStepRoute() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                assertEquals("harness.consent", step(client, auth, "change:harness").get("state"));
                assertEquals("harness.choose", step(client, auth, "yes").get("state"));

                var body = JsonTree.write(Map.of("link", "set", "harnesses", List.of("opencode"),
                        "default", "opencode"));
                assertEquals(200, stepStatus(client, auth.get("Authorization"), body));

                var config = client.send(HttpRequest.get("/api/v1/config")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, config.status());
                var values = JsonTree.asArray(JsonTree.parse(config.body()));
                assertNotNull(values);
                assertEquals("opencode", configValue(values, "harness.default"),
                        "the default the web client's step path recorded is served back");
            }
        }

        @Test
        @DisplayName("leaves a harness Change by step_out to the settings state the scenario names")
        void shouldLeaveAHarnessChangeByBack() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                assertEquals("harness.consent", step(client, auth, "change:harness").get("state"));
                assertEquals("harness.choose", step(client, auth, "yes").get("state"));
                // `step_out` is the later run's way out, so the scenario's settings return stands.
                assertEquals("settings.choose", step(client, auth, "step_out").get("state"));
            }
        }

        @Test
        @DisplayName("runs a store Change from auto.result through its set and back to auto.result")
        void shouldRunAStoreChangeThroughItsSet() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                assertEquals("store.choose", step(client, auth, "change:store").get("state"));
                // The scenario names store.confirm-move for this set. The engine returns a
                // Change opened from the result to the result instead, skipping the move: the
                // scenario's settings return is the settings-opened run's, not the result's.
                assertEquals("auto.result", step(client, auth, "set").get("state"));
            }
        }

        @Test
        @DisplayName("asks for the move of the tokens before another store is recorded, naming both stores")
        void shouldAskForTheMoveOfTheStore() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("settings.choose");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                step(client, auth, "reconfigure:credentials");
                var kept = step(client, auth, "set");
                runtime.goToState("settings.choose");
                step(client, auth, "reconfigure:credentials");
                var asked = stepBody(client, auth, Map.of("link", "set", "current", "file"));
                var moving = step(client, auth, "move");

                assertAll(
                        () -> assertEquals("store.record", kept.get("state"), "the same store moves nothing"),
                        () -> assertEquals("store.confirm-move", asked.get("state")),
                        () -> assertEquals("os", asked.get("from")),
                        () -> assertEquals("file", asked.get("to")),
                        () -> assertEquals(2, JsonTree.integer(asked, "count")),
                        () -> assertEquals("store.move", moving.get("state")));
            }
        }

        @Test
        @DisplayName("moves the tokens through the links' own addresses as through the step route")
        void shouldMoveTheStoreThroughItsOwnLinks() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("store.choose@later");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var asked = facts(client, auth, "store/set", Map.of("current", "file"));
                var before = storeOf(client, auth);
                facts(client, auth, "store/move", Map.of());

                assertAll(
                        () -> assertEquals("os", asked.get("from")),
                        () -> assertEquals("file", asked.get("to")),
                        () -> assertEquals(2, JsonTree.integer(asked, "count")),
                        () -> assertEquals("keychain", before, "nothing is recorded before the move is confirmed"),
                        () -> assertEquals("file", storeOf(client, auth)));
            }
        }

        @Test
        @DisplayName("a run that starts at the move holds the stores its state declares")
        void shouldStartAtTheMoveWithTheDeclaredStores() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("store.confirm-move@later");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var moving = facts(client, auth, "store/move", Map.of());

                assertAll(
                        () -> assertEquals("os", moving.get("from")),
                        () -> assertEquals("file", moving.get("to")),
                        () -> assertEquals("file", storeOf(client, auth)));
            }
        }

        @Test
        @DisplayName("a run that starts while the tokens are moved records the store they are moved to")
        void shouldStartWithinTheMove() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("store.move@later");
                var client = new UnixSocketHttpClient(runtime.socketPath());

                assertEquals("file", storeOf(client, Map.of("Authorization", "Bearer " + runtime.token())));
            }
        }

        @Test
        @DisplayName("the store in use, chosen at the link's own address, is recorded and moves nothing")
        void shouldKeepTheStoreThroughItsOwnLink() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("store.choose@later");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var recorded = facts(client, auth, "store/set", Map.of("current", "os"));

                assertAll(
                        () -> assertTrue(recorded.containsKey("recorded"), recorded.toString()),
                        () -> assertFalse(recorded.containsKey("from"), recorded.toString()));
            }
        }

        @Test
        @DisplayName("checks the named credential through the link's own address too")
        void shouldCheckOneCredentialThroughItsOwnLink() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("settings.choose");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                assertEquals("sonar", facts(client, auth, "settings/verify-providers/start", Map.of("key", "sonar")).get("key"));
            }
        }

        private static Map<String, Object> facts(UnixSocketHttpClient client, Map<String, String> auth, String path,
                Map<String, Object> body) throws Exception {
            var res = client.send(HttpRequest.json("POST", "/api/v1/onboarding/" + path, JsonTree.write(body))
                    .withHeader("Authorization", auth.get("Authorization")));
            assertEquals(200, res.status(), path + " must be accepted");
            return JsonTree.object(JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8))), "facts");
        }

        private static Object storeOf(UnixSocketHttpClient client, Map<String, String> auth) throws Exception {
            var res = client.send(HttpRequest.get("/api/v1/credentials/github")
                    .withHeader("Authorization", auth.get("Authorization")));
            return JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8))).get("store");
        }

        @Test
        @DisplayName("checks the providers of the credential the settings name, as the catalogue's own link")
        void shouldCheckTheProvidersOfOneCredential() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("settings.choose");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var asked = stepBody(client, auth, Map.of("link", "verify_providers", "key", "sonar"));

                assertAll(
                        () -> assertEquals("settings.verify-providers", asked.get("state")),
                        () -> assertEquals("sonar", asked.get("key")));
            }
        }

        @Test
        @DisplayName("leaves a store Change by step_out to the settings state the scenario names")
        void shouldLeaveAStoreChangeByBack() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.result");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                assertEquals("store.choose", step(client, auth, "change:store").get("state"));
                assertEquals("settings.choose", step(client, auth, "step_out").get("state"));
            }
        }

        @Test
        @DisplayName("keeps the settings return of a later run after a Change has settled")
        void shouldKeepTheSettingsReturnAfterAChange() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                runtime.goToState("auto.result");
                assertEquals("language.choose", step(client, auth, "change:language").get("state"));
                assertEquals("auto.result", step(client, auth, "set").get("state"));

                // A later run opened from the settings returns to the settings.
                runtime.goToState("settings.choose");
                assertEquals("language.choose", step(client, auth, "reconfigure:language").get("state"));
                assertEquals("settings.choose", step(client, auth, "set").get("state"));
            }
        }

        @Test
        @DisplayName("serves the build environment its own run captured, and none for another")
        void shouldServeEachEntrysOwnBuildEnvironment() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var started = client.send(HttpRequest.json("POST", "/api/v1/project-onboardings",
                        "{\"path\":\"~/git/with-env\",\"build_environment\":{\"PATH\":\"/jdk-a/bin\"}}")
                        .withHeader("Authorization", auth.get("Authorization")));
                assertEquals(201, started.status());
                var startedMap = JsonTree.asObject(JsonTree.parse(
                        new String(started.body(), StandardCharsets.UTF_8)));
                var entryId = entryIdOf(JsonTree.string(startedMap, "continue_link"));

                var entry = client.send(HttpRequest.get("/api/v1/entries/" + entryId)
                        .withHeader("Authorization", auth.get("Authorization")));
                assertEquals(200, entry.status());
                var entryMap = JsonTree.asObject(JsonTree.parse(
                        new String(entry.body(), StandardCharsets.UTF_8)));
                var environment = JsonTree.asObject(entryMap.get("build_environment"));
                assertNotNull(environment);
                assertEquals("terminal", JsonTree.string(environment, "source"));
                assertEquals("/jdk-a/bin",
                        JsonTree.string(JsonTree.asObject(environment.get("variables")), "PATH"));
            }
        }

        @Test
        @DisplayName("reports the seven done aspects at the review step without completing the machine")
        void shouldReportTheReviewStep() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("onboard.summary");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var stateRes = client.send(HttpRequest.get("/api/v1/onboarding/state")
                        .withHeader("Authorization", auth));
                var state = JsonTree.asObject(JsonTree.parse(new String(stateRes.body(), StandardCharsets.UTF_8)));
                assertEquals(8, JsonTree.integer(state, "completed_steps"));
                assertEquals(7, JsonTree.asObject(state.get("step_summaries")).size());

                var statusRes = client.send(HttpRequest.get("/api/v1/status")
                        .withHeader("Authorization", auth));
                var status = JsonTree.asObject(JsonTree.parse(new String(statusRes.body(), StandardCharsets.UTF_8)));
                var onboard = JsonTree.asObject(status.get("onboard"));
                assertEquals("onboard.summary", JsonTree.string(onboard, "state"));
                assertEquals(8, JsonTree.integer(onboard, "step"));
                assertEquals(Boolean.FALSE, onboard.get("completed"));
                assertEquals(Boolean.FALSE, status.get("onboarded"));
            }
        }

        @Test
        @DisplayName("keeps the route's onboarding progress for a state without an aspect")
        void shouldKeepTheRouteProgressWithoutAnAspect() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState("auto.consent");
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var statusRes = client.send(HttpRequest.get("/api/v1/status")
                        .withHeader("Authorization", auth));
                var status = JsonTree.asObject(JsonTree.parse(new String(statusRes.body(), StandardCharsets.UTF_8)));
                assertEquals("onboard.mode", JsonTree.string(JsonTree.asObject(status.get("onboard")), "state"));
                assertEquals(Boolean.FALSE, status.get("onboarded"));
            }
        }
    }

    @Nested
    @DisplayName("Machine settings")
    class MachineSettings {

        @Test
        @DisplayName("serves the settings record and refuses a change against an older revision with conflict")
        void shouldGuardTheRevision() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var get = client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth));
                assertEquals(200, get.status());
                var settings = MachineSettingsRecord.fromJson(new String(get.body(), StandardCharsets.UTF_8));
                assertEquals(7, settings.aspects().size());
                assertEquals(4, settings.revision());

                try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                    var sse = exchange.events();

                    var applied = client.send(HttpRequest.json("PUT", "/api/v1/machine/settings",
                            "{\"key\":\"documents_mode\",\"value\":\"copy\",\"revision\":4}")
                            .withHeader("Authorization", auth));
                    assertEquals(200, applied.status());
                    var appliedResult = MachineSettingsUpdateResult.fromJson(
                            new String(applied.body(), StandardCharsets.UTF_8));
                    assertTrue(appliedResult.applied());
                    assertEquals(5, appliedResult.revision());

                    var changed = sse.next();
                    assertNotNull(changed);
                    assertEquals("settings.changed", changed.event());

                    var stale = client.send(HttpRequest.json("PUT", "/api/v1/machine/settings",
                            "{\"key\":\"documents_mode\",\"value\":\"move\",\"revision\":4}")
                            .withHeader("Authorization", auth));
                    assertEquals(409, stale.status());
                    var conflict = MachineSettingsUpdateResult.fromJson(
                            new String(stale.body(), StandardCharsets.UTF_8));
                    assertTrue(conflict.conflict());
                    assertEquals("copy", conflict.currentValue());
                }

                var reread = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                assertEquals(5, reread.revision());
                assertTrue(reread.toJson().contains("copy"));
            }
        }

        @Test
        @DisplayName("withdraws a remembered consent by its id and keeps the other one")
        void shouldWithdrawConsent() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                var before = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                var harnesses = before.consents().stream()
                        .filter(consent -> consent.knownKind() == ConsentKind.SCAN_HARNESSES).findFirst().orElseThrow();

                var res = client.send(HttpRequest.delete(
                        MachineApiPaths.consent(Objects.requireNonNull(harnesses.consentId())))
                        .withHeader("Authorization", auth));
                assertEquals(200, res.status());

                var reread = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                assertEquals(1, reread.consents().size());
                assertFalse(reread.toJson().contains("scan_harnesses"));
            }
        }

        @Test
        @DisplayName("records the interface language chosen at the language step and its later change")
        void shouldRecordTheInterfaceLanguage() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                // The operator walks from the mode choice into the language step, as a client does.
                var begin = client.send(HttpRequest.json("POST", "/api/v1/onboarding/step",
                        "{\"link\":\"begin\"}").withHeader("Authorization", auth));
                assertEquals(200, begin.status());
                assertEquals("language.choose", JsonTree.string(
                        JsonTree.asObject(JsonTree.parse(new String(begin.body(), StandardCharsets.UTF_8))),
                        "state"));

                var stepRes = client.send(HttpRequest.json("POST", "/api/v1/onboarding/step",
                        "{\"link\":\"set\",\"language_interface\":\"de\",\"language_model\":\"de\"}")
                        .withHeader("Authorization", auth));
                assertEquals(200, stepRes.status());

                var recorded = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth))
                                .body(),
                        StandardCharsets.UTF_8));
                assertEquals("de", recorded.languageInterface());
                assertEquals("de", recorded.languageModel());

                // The completed card reads the same recorded choice as the settings view.
                var stateMap = JsonTree.asObject(JsonTree.parse(new String(
                        client.send(HttpRequest.get("/api/v1/onboarding/state").withHeader("Authorization", auth))
                                .body(),
                        StandardCharsets.UTF_8)));
                var summaries = JsonTree.asObject(stateMap.get("step_summaries"));
                assertEquals("Deutsch, models Deutsch", JsonTree.string(summaries, "1"));

                // The language step moved the settings revision: the revision read before it is stale.
                assertEquals(409, put(client, auth,
                        "{\"key\":\"language_interface\",\"value\":\"en\",\"revision\":4}"));
                assertEquals(200, put(client, auth,
                        "{\"key\":\"language_interface\",\"value\":\"en\",\"revision\":5}"));
                // Models write in any language, the interface only in those of its catalogue; what names no
                // language changes nothing.
                assertEquals(200, put(client, auth,
                        "{\"key\":\"language_model\",\"value\":\"es-419\",\"revision\":6}"));
                assertEquals(200, put(client, auth,
                        "{\"key\":\"language_model\",\"value\":\"no language\",\"revision\":7}"));
                assertEquals(200, put(client, auth,
                        "{\"key\":\"language_interface\",\"value\":\"fr\",\"revision\":8}"));

                var changed = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth))
                                .body(),
                        StandardCharsets.UTF_8));
                assertEquals("en", changed.languageInterface());
                assertEquals("es-419", changed.languageModel());
            }
        }

        @Test
        @DisplayName("records the reminder interval a client sends beside the durations")
        void shouldApplyCleanupDurationsAsARecord() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                var durationsJson = "{\\\"plans_after_days\\\":45,\\\"epics_after_days\\\":46,"
                        + "\\\"logs_after_days\\\":47,\\\"reports_after_days\\\":48,"
                        + "\\\"unenrolled_after_days\\\":49,\\\"remind_after_days\\\":7}";

                assertEquals(200, put(client, auth,
                        "{\"key\":\"cleanup_durations\",\"value\":\"" + durationsJson + "\",\"revision\":4}"));

                var settings = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                assertEquals(45, settings.cleanupDurations().plansAfterDays());
                assertEquals(46, settings.cleanupDurations().epicsAfterDays());
                assertEquals(47, settings.cleanupDurations().logsAfterDays());
                assertEquals(48, settings.cleanupDurations().reportsAfterDays());
                assertEquals(49, settings.cleanupDurations().unenrolledAfterDays());
                assertEquals(7, settings.cleanupDurations().remindAfterDays());
            }
        }

        @Test
        @DisplayName("refuses a cleanup duration below the contract minimum")
        void shouldRefuseACleanupDurationBelowTheMinimum() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                var durationsJson = "{\\\"plans_after_days\\\":3,\\\"epics_after_days\\\":45,"
                        + "\\\"logs_after_days\\\":45,\\\"reports_after_days\\\":45,"
                        + "\\\"unenrolled_after_days\\\":45,\\\"remind_after_days\\\":7}";

                var refused = put(client, auth,
                        "{\"key\":\"cleanup_durations\",\"value\":\"" + durationsJson + "\",\"revision\":4}");

                assertEquals(400, refused);
            }
        }

        @Test
        @DisplayName("refuses a cleanup record it cannot read and keeps the revision")
        void shouldRefuseAnUnreadableCleanupRecord() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                var before = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));

                var refused = put(client, auth,
                        "{\"key\":\"cleanup_durations\",\"value\":\"{\\\"plans_after_days\\\":\",\"revision\":"
                                + before.revision() + "}");

                assertEquals(400, refused);
                var after = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                assertEquals(before.revision(), after.revision());
                assertEquals(before.cleanupDurations().plansAfterDays(), after.cleanupDurations().plansAfterDays());
            }
        }

        @Test
        @DisplayName("applies plan defaults, cleanup durations, rejects an unknown mode, and is idempotent on an unknown consent")
        void shouldApplyTheSettingsKeys() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                assertEquals(200, put(client, auth,
                        "{\"key\":\"plan_defaults\",\"value\":\"landing.main\",\"revision\":4}"));
                assertEquals(200, put(client, auth,
                        "{\"key\":\"plan_defaults\",\"value\":\"method.tests-after\",\"revision\":5}"));
                assertEquals(200, put(client, auth,
                        "{\"key\":\"plan_defaults\",\"value\":\"ask.every-phase\",\"revision\":6}"));
                assertEquals(200, put(client, auth,
                        "{\"key\":\"cleanup_durations\",\"value\":\"7\",\"revision\":7}"));
                var unknownMode = "unknown-" + Generators.letterStrings(4, 8).next();
                // An unknown documents mode is accepted but changes nothing
                assertEquals(200, put(client, auth,
                        "{\"key\":\"documents_mode\",\"value\":\"" + unknownMode + "\",\"revision\":8}"));
                // A consent is no setting of this route: a key that names one changes nothing
                assertEquals(200, put(client, auth,
                        "{\"key\":\"consent:" + Generators.letterStrings(4, 8).next()
                                + "\",\"value\":\"" + Generators.letterStrings(4, 8).next() + "\",\"revision\":9}"));

                var settings = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                assertEquals(10, settings.revision());
                assertTrue(settings.toJson().contains("landing.main"));
                assertTrue(settings.toJson().contains("tests-after"));
                assertEquals("ask", settings.documentsMode().wireValue());
                assertEquals(2, settings.consents().size());
            }
        }

        @Test
        @DisplayName("records the optional posture of a later run")
        void shouldRecordPosture() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                assertEquals(200, put(client, auth,
                        "{\"key\":\"plan_defaults\",\"value\":\"posture.full\",\"revision\":4}"));

                var settings = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                assertEquals("full", settings.planDefaults().posture());
            }
        }

        @Test
        @DisplayName("records the later run's posture through the step and clears it when Not set is chosen")
        void shouldRecordAndClearThePostureOfALaterRun() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                runtime.goToState("defaults.review@later");
                assertEquals(200, stepStatus(client, auth, "{\"link\":\"set\",\"posture\":\"full\"}"));

                var filled = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                assertEquals("full", filled.planDefaults().posture());

                // *Not set* sends null, and the stored posture goes with it.
                runtime.goToState("defaults.review@later");
                assertEquals(200, stepStatus(client, auth, "{\"link\":\"set\",\"posture\":null}"));

                var cleared = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth)).body(),
                        StandardCharsets.UTF_8));
                assertNull(cleared.planDefaults().posture());
            }
        }

        @Test
        @DisplayName("rotates a credential, dropping its old expiry")
        void shouldRotateCredential() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var credentialKind = Generators.letterStrings(4, 12).next();
                assertEquals(200, put(client, auth,
                        "{\"key\":\"credential:github\",\"value\":\"" + credentialKind + "\",\"revision\":4}"));

                var settings = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings")
                                .withHeader("Authorization", auth)).body(), StandardCharsets.UTF_8));
                var github = settings.credentials().stream()
                        .filter(credential -> "github".equals(credential.key())).findFirst().orElseThrow();
                assertEquals(credentialKind, github.kind());
                assertNull(github.expiresInDays());
                assertFalse(github.expired());
            }
        }
    }

    @Nested
    @DisplayName("State view and stepping")
    class StateView {

        @Test
        @DisplayName("steps to the first link when no name is given and reports completed steps through the settings")
        void shouldStepByDefaultAndReportSettingsSteps() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                // No link name: some offered link is followed (the map order is unspecified)
                var res = client.send(HttpRequest.json("POST", "/api/v1/onboarding/step", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, res.status());
                var map = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
                var chosen = JsonTree.string(map, "state");
                assertTrue("auto.consent".equals(chosen) || "language.choose".equals(chosen),
                        "unexpected state: " + chosen);

                // The settings states count as the seven completed steps
                runtime.goToState("settings.choose");
                var state = client.send(HttpRequest.get("/api/v1/onboarding/state").withHeader("Authorization", auth));
                var stateMap = JsonTree.asObject(JsonTree.parse(new String(state.body(), StandardCharsets.UTF_8)));
                assertEquals(8, JsonTree.integer(stateMap, "completed_steps"));
            }
        }

        @Test
        @DisplayName("an automatic start on a scenario without an automatic run stays where it is")
        void shouldStayWithoutAutoRun() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var res = client.send(HttpRequest.json("POST", "/api/v1/onboarding/auto", "{}")
                        .withHeader("Authorization", auth));
                assertEquals(200, res.status());
                var map = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
                assertEquals(Boolean.TRUE, JsonTree.bool(map, "auto"));
            }
        }
    }

    @Nested
    @DisplayName("Case scenarios")
    class CaseScenarios {

        @Test
        @DisplayName("serves a complete, a partial, and a not-reported harness token report")
        void shouldServeHarnessTokenReports() throws Exception {
            assertTokenReport(StandardScenarios.ONBOARDING_HARNESS_TOKENS_COMPLETE, "claude",
                    TokenUsageCoverage.COMPLETE, List.of());
            assertTokenReport(StandardScenarios.ONBOARDING_HARNESS_TOKENS_PARTIAL, "opencode",
                    TokenUsageCoverage.PARTIAL, List.of("cache_read", "cache_write"));
            assertTokenReport(StandardScenarios.ONBOARDING_HARNESS_TOKENS_NOT_REPORTED, "codex",
                    TokenUsageCoverage.NOT_REPORTED, List.of("input"));
        }

        @Test
        @DisplayName("comes to the none-found step when every chosen harness fails its check")
        void shouldFallBackWhenEveryHarnessFails() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_HARNESS_ALL_FAILED)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var probe = step(client, auth, "check");
                assertEquals("harness.probe-failed", probe.get("state"));
                var checks = JsonTree.asArray(probe.get("checks"));
                assertEquals(2, checks.size());
                for (var element : checks) {
                    assertEquals("fail", JsonTree.string(JsonTree.asObject(element), "result"));
                }

                var none = step(client, auth, "continue");
                assertEquals("harness.none", none.get("state"));
                // The step names how to install each known harness and offers recheck and add only
                // (14-machine-onboarding.adoc:277-283); the failed checks are not its facts.
                var known = JsonTree.asArray(none.get("known"));
                assertEquals(2, known.size());
                assertFalse(none.containsKey("checks"));
                assertFalse(JsonTree.asObject(none.get("links")).containsKey("later"));
                // `recheck` runs the scan again, as the catalogue's row names it.
                assertEquals("harness.scan", step(client, auth, "recheck").get("state"));
            }
        }

        @Test
        @DisplayName("holds a required harness, catalogue or store consent answered no until it is given")
        void shouldRefuseEachSetupConsent() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_REFUSALS)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                runtime.goToState("harness.consent");
                assertEquals("harness.consent", step(client, auth, "no").get("state"));
                assertEquals("harness.choose", step(client, auth, "yes").get("state"));

                runtime.goToState("catalogue.consent");
                assertEquals("catalogue.consent", step(client, auth, "no").get("state"));
                assertEquals("catalogue.select", step(client, auth, "no_advice").get("state"));

                runtime.goToState("store.consent");
                assertEquals("store.consent", step(client, auth, "no").get("state"));
                assertEquals("store.check", step(client, auth, "yes").get("state"));
            }
        }

        @Test
        @DisplayName("holds a required provider consent answered no and goes on without an optional one")
        void shouldRefuseEachConsent() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_REFUSALS)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                runtime.goToState("providers.consent");
                assertEquals("providers.consent", step(client, auth, "no").get("state"));
                assertEquals("providers.select", step(client, auth, "yes").get("state"));

                runtime.goToState("roles.consent");
                assertEquals("roles.review", step(client, auth, "no").get("state"));
                runtime.goToState("roles.consent");
                assertEquals("roles.propose", step(client, auth, "yes").get("state"));
                // The job's outcome is stepped on a held state, not raced against its automatic move.
                runtime.goToStateHeld("roles.propose");
                assertEquals("roles.review", step(client, auth, "submitted").get("state"));

                runtime.goToState("providers.verify-consent");
                assertEquals("providers.verify-consent", step(client, auth, "no").get("state"));
                assertEquals("providers.verify", step(client, auth, "yes").get("state"));

                runtime.goToState("defaults.review");
                assertEquals("defaults.validate", step(client, auth, "accept").get("state"));
            }
        }

        @Test
        @DisplayName("carries the path from roles.review to roles.propose and roles.speech")
        void shouldReachTheSpeechAndStewardStates() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());
                runtime.goToState("roles.review");
                assertEquals("roles.consent", step(client, auth, "ask_steward").get("state"));
                assertEquals("roles.propose", step(client, auth, "yes").get("state"));
                // The job's outcome is stepped on a held state, not raced against its automatic move.
                runtime.goToStateHeld("roles.propose");
                assertEquals("roles.review", step(client, auth, "submitted").get("state"));
                runtime.goToState("roles.review");
                assertEquals("roles.speech", step(client, auth, "speech").get("state"));
                assertEquals("roles.review", step(client, auth, "back").get("state"));
            }
        }

        @Test
        @DisplayName("roles.review marks every departure roles.propose names as the steward's")
        void shouldMarkEveryDepartureTheProposalNames() {
            var scenario = ScenarioLoader.load(StandardScenarios.ONBOARDING);
            var proposed = factRows(scenario, "roles.propose", "departures").stream()
                    .map(row -> JsonTree.string(row, "role"))
                    .toList();

            var marked = factRows(scenario, "roles.review", "roles").stream()
                    .filter(row -> row.get("departure") != null && "steward".equals(JsonTree.string(row, "origin")))
                    .map(row -> JsonTree.string(row, "role"))
                    .toList();

            assertAll(
                    () -> assertEquals(List.of("qgate", "refine"), proposed),
                    () -> assertEquals(proposed, marked));
        }

        @Test
        @DisplayName("serves only the catalogue states for the speech link, credentials and consents")
        void shouldServeTheCatalogueStatesForTheFlows() {
            var scenario = ScenarioLoader.load(StandardScenarios.ONBOARDING);
            assertAll(
                    () -> assertEquals("roles.speech", linkNext(scenario, "roles.review", "speech")),
                    // A token is missing in this state: its one act stores it, and none goes on without
                    // it. The way round is back to the choice, where the provider is unticked.
                    () -> assertEquals(List.of("back", "set:sonar"), linkIds(scenario, "providers.credentials")),
                    () -> assertEquals("providers.select",
                            linkNext(scenario, "providers.credentials", "back")),
                    () -> assertEquals("providers.verify-consent",
                            linkNext(scenario, "providers.credentials", "set:sonar")),
                    // The fix comes first where a provider's check failed: it is the preselected link.
                    () -> assertEquals(List.of("fix_credential", "check_again", "continue_without"),
                            linkIds(scenario, "providers.failed")),
                    () -> assertEquals("providers.credentials",
                            linkNext(scenario, "providers.failed", "fix_credential")),
                    () -> assertEquals(List.of("yes", "yes_remember", "no"),
                            linkIds(scenario, "providers.verify-consent")),
                    () -> assertEquals(List.of("yes", "yes_remember", "no"),
                            linkIds(scenario, "roles.consent")),
                    () -> assertEquals(List.of("yes", "yes_remember", "no", "step_out"),
                            linkIds(scenario, "roles.speech-consent")),
                    () -> assertEquals(List.of("yes", "yes_remember", "no"),
                            linkIds(scenario, "harness.consent")),
                    () -> assertEquals(List.of("yes", "yes_remember", "no"),
                            linkIds(scenario, "harness.probe-consent")),
                    () -> assertEquals(List.of("yes", "yes_remember", "no"),
                            linkIds(scenario, "store.consent")),
                    () -> assertEquals(List.of("yes", "yes_remember", "no"),
                            linkIds(scenario, "providers.consent")),
                    // The choice has one act: no provider has a check or a token state of its own beside
                    // the catalogue's path (providers.credentials, providers.verify-consent).
                    () -> assertEquals(List.of("set"), linkIds(scenario, "providers.select")),
                    () -> assertEquals(List.of("yes", "yes_remember", "no", "step_out"),
                            linkIds(scenario, "harness.consent@later")),
                    // The later run's consent has one shape in both scenarios.
                    () -> assertEquals(List.of("yes", "yes_remember", "no", "step_out"),
                            linkIds(ScenarioLoader.load(StandardScenarios.FULLY_ONBOARDED),
                                    "harness.consent@later")),
                    () -> assertEquals(List.of("yes", "no"), linkIds(scenario, "auto.consent")),
                    () -> assertEquals(List.of("yes", "no"), linkIds(scenario, "harness.add-consent")));
        }

        @ParameterizedTest
        @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
        @DisplayName("names the aspect on every state a later run has of its own, and on no state of the first run")
        void shouldNameTheAspectOnTheStatesOfALaterRunOnly(String name) {
            var states = ScenarioLoader.load(name).states();

            var wrong = states.entrySet().stream()
                    .filter(entry -> {
                        var facts = JsonTree.asObject(
                                JsonTree.asObject(entry.getValue().representation()).get("facts"));
                        var own = entry.getKey().contains("@later")
                                ? entry.getKey().substring(0, entry.getKey().indexOf('.')) : null;
                        return !Objects.equals(own, facts == null ? null : facts.get("aspect"));
                    })
                    .map(Map.Entry::getKey)
                    .toList();

            assertEquals(List.of(), wrong);
        }

        @ParameterizedTest
        @ValueSource(strings = {"providers.credentials", "providers.verify-consent"})
        @DisplayName("counts the steps before the providers as done while a provider is checked")
        void shouldCountTheStepsBeforeAProviderCheck(String stateId) throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                runtime.goToState(stateId);
                var client = new UnixSocketHttpClient(runtime.socketPath());

                var res = client.send(HttpRequest.get("/api/v1/onboarding/state")
                        .withHeader("Authorization", "Bearer " + runtime.token()));

                assertEquals(200, res.status());
                var state = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
                var summaries = JsonTree.asObject(state.get("step_summaries"));
                // The credentials, step 6, are the last step done before the providers, step 7.
                assertAll(
                        () -> assertEquals(6, JsonTree.integer(state, "completed_steps")),
                        () -> assertEquals(Set.of("1", "3", "4", "5", "6"), summaries.keySet()));
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {"settings.store-credential", STATE_VERIFY_PROVIDERS, "providers.verified",
                "settings.withdraw"})
        @DisplayName("offers the way to the settings, preselected nowhere, on every state of a set-up machine that waits")
        void shouldOfferTheWayToTheSettingsFromAWaitingState(String stateId) throws Exception {
            for (var name : List.of(StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED)) {
                var scenario = ScenarioLoader.load(name);
                if (!scenario.states().containsKey(stateId)) {
                    continue;
                }
                var preselected = JsonTree.asArray(
                        JsonTree.asObject(scenario.states().get(stateId).representation()).get("links")).stream()
                        .map(JsonTree::asObject)
                        .filter(link -> Boolean.TRUE.equals(link.get("preselected")))
                        .map(link -> JsonTree.string(link, "id"))
                        .toList();
                assertAll(name + " " + stateId,
                        () -> assertTrue(linkIds(scenario, stateId).contains(LINK_SETTINGS)),
                        () -> assertEquals("settings.choose", linkNext(scenario, stateId, LINK_SETTINGS)),
                        () -> assertFalse(preselected.contains(LINK_SETTINGS)));
            }
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                runtime.goToState(stateId);

                var answered = step(client, Map.of("Authorization", "Bearer " + runtime.token()), LINK_SETTINGS);

                assertEquals("settings.choose", answered.get("state"));
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {"harness.consent@later", "roles.consent@later"})
        @DisplayName("offers step_out, preselected nowhere, on the consent of a later run, and it returns to the settings")
        void shouldOfferStepOutFromALaterRunConsent(String stateId) throws Exception {
            for (var name : List.of(StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED)) {
                var scenario = ScenarioLoader.load(name);
                if (!scenario.states().containsKey(stateId)) {
                    continue;
                }
                var links = linkIds(scenario, stateId);
                var preselected = JsonTree.asArray(
                        JsonTree.asObject(scenario.states().get(stateId).representation()).get("links")).stream()
                        .map(JsonTree::asObject)
                        .filter(link -> Boolean.TRUE.equals(link.get("preselected")))
                        .map(link -> JsonTree.string(link, "id"))
                        .toList();
                assertAll(name + " " + stateId,
                        () -> assertTrue(links.contains("step_out"), links.toString()),
                        () -> assertFalse(links.contains("settings"), links.toString()),
                        () -> assertFalse(preselected.contains("step_out"), preselected.toString()),
                        () -> assertEquals("settings.choose", linkNext(scenario, stateId, "step_out")));
            }
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                runtime.goToState(stateId);

                var answered = step(client, Map.of("Authorization", "Bearer " + runtime.token()), "step_out");

                assertEquals("settings.choose", answered.get("state"));
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {"github", "sonar"})
        @DisplayName("refuses the check of one provider from the choice: the catalogue has no such state")
        void shouldRefuseTheCheckOfOneProviderFromTheChoice(String link) throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                runtime.goToState("providers.select");

                var status = stepStatus(client, "Bearer " + runtime.token(), "{\"link\":\"" + link + "\"}");

                assertEquals(409, status);
            }
        }

        @Test
        @DisplayName("records the language values of the first run's link params")
        void shouldRecordTheFirstRunLanguageParams() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                var headers = Map.of("Authorization", auth);
                runtime.goToState("language.choose");
                assertEquals(200, stepStatus(client, headers.get("Authorization"),
                        "{\"link\":\"set\",\"language_interface\":\"de\",\"language_model\":\"en\"}"));
                var set = client.send(HttpRequest.get("/api/v1/onboarding/state").withHeader("Authorization", auth));
                assertEquals(200, set.status());
                var recorded = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth))
                                .body(), StandardCharsets.UTF_8));
                assertAll(
                        () -> assertEquals("de", recorded.languageInterface()),
                        () -> assertEquals("en", recorded.languageModel()));
            }
        }

        @Test
        @DisplayName("records the model language as same and proposes it in a later run")
        void shouldRecordSameAndProposeItInALaterRun() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                // Both runs are reached by their links: a jump seeds the machine again.
                runtime.goToState("settings.choose");
                assertEquals(200, stepStatus(client, auth, "{\"link\":\"reconfigure:language\"}"));
                assertEquals(200, stepStatus(client, auth,
                        "{\"link\":\"set\",\"interface\":\"de\",\"model\":\"same\"}"));
                var recorded = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth))
                                .body(), StandardCharsets.UTF_8));

                assertEquals(200, stepStatus(client, auth, "{\"link\":\"reconfigure:language\"}"));
                var later = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(new String(
                        client.send(HttpRequest.get("/api/v1/onboarding/state").withHeader("Authorization", auth))
                                .body(), StandardCharsets.UTF_8))));

                assertAll(
                        () -> assertEquals("de", recorded.languageInterface()),
                        () -> assertEquals("same", recorded.languageModel(),
                                "same is recorded as chosen, not as the language it stands for today"),
                        () -> assertEquals("de", later.get("interface")),
                        () -> assertEquals("same", later.get("model")));
            }
        }

        @Test
        @DisplayName("refuses the outcome of a job once the state has moved on, and takes no other link for it")
        void shouldRefuseALinkTheStateDoesNotOffer() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                runtime.goToState("roles.review");

                assertEquals(409, stepStatus(client, auth, "{\"link\":\"submitted\"}"));
                assertEquals("roles.review", currentState(client, auth));
            }
        }

        @Test
        @DisplayName("a held jump keeps a state that moves on by itself until it is stepped")
        void shouldHoldTheAutomaticMoveOfAHeldJump() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                runtime.goToStateHeld("harness.scan");
                assertEquals(409, stepStatus(client, auth, "{\"link\":\"continue\"}"));
                assertEquals("harness.scan", currentState(client, auth));

                runtime.goToStateHeld("roles.propose");
                assertEquals("roles.propose", currentState(client, auth));
                assertEquals(200, stepStatus(client, auth, "{\"link\":\"submitted\"}"));
                assertEquals("roles.review", currentState(client, auth));
            }
        }

        @Test
        @DisplayName("records the language values of a later run under the names its own link declares")
        void shouldRecordTheLaterRunLanguageUnderItsOwnNames() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                runtime.goToState("language.choose@later");
                // Neither value is the mock's default (en, en): a name the engine does not read
                // would leave it.
                assertEquals(200, stepStatus(client, auth,
                        "{\"link\":\"set\",\"interface\":\"de\",\"model\":\"de\"}"));
                var recorded = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth))
                                .body(), StandardCharsets.UTF_8));
                assertAll(
                        () -> assertEquals("de", recorded.languageInterface()),
                        () -> assertEquals("de", recorded.languageModel()));
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "{\"link\":\"set\",\"providers\":[{\"provider\":\"github\",\"variant\":\"gh\"}]}",
                // The terminal names the chosen providers by their ids alone.
                "{\"link\":\"set\",\"providers\":[\"github\"]}"})
        @DisplayName("providers.select goes on past the token state when no chosen provider lacks its token")
        void shouldPassTheTokenStateWithoutAProviderThatNeedsOne(String body) throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                runtime.goToState("providers.select");
                assertEquals(200, stepStatus(client, auth, body));

                assertEquals("providers.verify-consent", currentState(client, auth));
            }
        }

        @Test
        @DisplayName("providers.select declares the list of the chosen providers, so a client without boxes can leave one out")
        void shouldDeclareTheChosenProvidersAsAParameter() {
            var scenario = ScenarioLoader.load(StandardScenarios.ONBOARDING);
            var set = JsonTree.asArray(
                    JsonTree.asObject(scenario.states().get("providers.select").representation()).get("links")).stream()
                    .map(JsonTree::asObject)
                    .filter(link -> "set".equals(JsonTree.string(link, "id")))
                    .findFirst()
                    .orElseThrow();

            assertEquals(Map.of("providers", "list<text>"), set.get("params"));
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "{\"link\":\"set\",\"providers\":[{\"provider\":\"github\",\"variant\":\"gh\"},"
                        + "{\"provider\":\"sonar\",\"variant\":\"native\"}]}",
                "{\"link\":\"set\",\"providers\":[\"sonar\"]}",
                "{\"link\":\"set\"}"})
        @DisplayName("providers.select asks for the token of a chosen provider that lacks it, and where the step names no list")
        void shouldAskForTheTokenOfAChosenProvider(String body) throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                runtime.goToState("providers.select");
                assertEquals(200, stepStatus(client, auth, body));

                assertEquals("providers.credentials", currentState(client, auth));
            }
        }

        @Test
        @DisplayName("providers.credentials leads back to the choice of the providers")
        void shouldLeadBackFromTheTokenState() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                runtime.goToState("providers.credentials");

                assertEquals("providers.select", step(client, auth, "back").get("state"));
            }
        }

        @Test
        @DisplayName("a token stored through the credential route ends the state that asks for it")
        void shouldLeaveTheTokenStateOnceTheTokenIsStoredElsewhere() throws Exception {
            var secret = Generators.letterStrings(12, 24).next();
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                runtime.goToState("providers.credentials");

                // Another provider's token changes nothing for this state.
                assertEquals(200, client.send(HttpRequest.json("PUT", "/api/v1/credentials/github",
                        "{\"secret\":\"" + secret + "\"}").withHeader("Authorization", auth)).status());
                assertEquals("providers.credentials", currentState(client, auth));

                assertEquals(200, client.send(HttpRequest.json("PUT", "/api/v1/credentials/sonar",
                        "{\"secret\":\"" + secret + "\"}").withHeader("Authorization", auth)).status());
                assertEquals("providers.verify-consent", currentState(client, auth));
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
        @DisplayName("a later run of the providers records the check as verified when its set asks for it")
        void shouldRecordTheLaterRunOfTheProvidersAsVerified(String scenario) throws Exception {
            try (var runtime = MockRuntime.start(scenario)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                runtime.goToState("providers.select@later");

                assertEquals(200, stepStatus(client, auth, "{\"link\":\"set\",\"verify\":\"true\"}"));

                var config = client.send(HttpRequest.get("/api/v1/config").withHeader("Authorization", auth));
                assertEquals(200, config.status());
                var body = new String(config.body(), StandardCharsets.UTF_8);
                assertTrue(body.contains("github (verified)"), body);
            }
        }

        @ParameterizedTest(name = "{0} with {1}")
        @CsvSource(delimiter = ';', value = {
                StandardScenarios.ONBOARDING + ";[\"sonar\"]",
                StandardScenarios.FULLY_ONBOARDED + ";[\"sonar\"]",
                StandardScenarios.ONBOARDING + ";[{\"provider\":\"sonar\",\"variant\":\"native\"}]",
                StandardScenarios.FULLY_ONBOARDED + ";[{\"provider\":\"sonar\"}]"})
        @DisplayName("a later run of the providers records the providers its set names, by id or by row, and proposes them again")
        void shouldRecordTheProvidersOfALaterRun(String scenario, String providers) throws Exception {
            try (var runtime = MockRuntime.start(scenario)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();
                runtime.goToState("providers.select@later");

                assertEquals(200, stepStatus(client, auth, "{\"link\":\"set\",\"providers\":" + providers + "}"));

                var config = client.send(HttpRequest.get("/api/v1/config").withHeader("Authorization", auth));
                var body = new String(config.body(), StandardCharsets.UTF_8);
                // The way a client takes: a jump of the control route would seed the engine anew.
                var again = client.send(HttpRequest.json("POST", "/api/v1/onboarding/step",
                        "{\"link\":\"reconfigure:providers\"}").withHeader("Authorization", auth));
                var served = new String(again.body(), StandardCharsets.UTF_8);
                var settings = client.send(HttpRequest.get("/api/v1/machine/settings").withHeader("Authorization", auth));
                var aspects = new String(settings.body(), StandardCharsets.UTF_8);
                assertAll(
                        () -> assertTrue(body.contains("\"sonar\""), body),
                        () -> assertFalse(body.contains("github"), body),
                        () -> assertTrue(served.contains("\"use\":\"sonar\""), served),
                        () -> assertTrue(aspects.contains("\"summary\":\"SonarCloud\""), aspects),
                        () -> assertFalse(aspects.contains("GitHub (gh)"), aspects));
            }
        }

        @Test
        @DisplayName("the later run of the roles serves the recorded rows in both scenarios")
        void shouldServeTheRecordedRolesInBothScenarios() {
            var first = ScenarioLoader.load(StandardScenarios.ONBOARDING);
            var second = ScenarioLoader.load(StandardScenarios.FULLY_ONBOARDED);

            for (var member : List.of("roles", "harnesses", "models")) {
                assertEquals(factOf(first, "roles.review@later", member),
                        factOf(second, "roles.review@later", member), member);
                assertTrue(factOf(second, "roles.review@later", member) instanceof List<?> rows
                        && !rows.isEmpty(), member);
            }
        }

        @Test
        @DisplayName("settings.verify-providers records providers.enabled as verified when scenario declares ready")
        void verifyProvidersRecordsVerified() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                runtime.goToState("settings.verify-providers");
                var step = step(client, auth, "yes");
                assertEquals("providers.verified", step.get("state"));

                var config = client.send(HttpRequest.get("/api/v1/config").withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, config.status());
                assertTrue(new String(config.body(), StandardCharsets.UTF_8).contains("github (verified)"));
            }
        }

        @Test
        @DisplayName("settings.verify-providers does not record an unready provider as verified")
        void verifyProvidersKeepsUnreadyProviderUnverified() throws Exception {
            var scenario = withUnreadyProvider(new ScenarioRegistry().resolve(StandardScenarios.ONBOARDING), "github");
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                         .initialScenario(scenario).timing(MockTiming.ORDERED).build())) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                runtime.goToState(STATE_VERIFY_PROVIDERS);
                assertEquals("providers.verified", step(client, auth, "yes").get("state"));

                var config = client.send(HttpRequest.get("/api/v1/config")
                        .withHeader("Authorization", "Bearer " + runtime.token()));
                assertEquals(200, config.status());
                var body = new String(config.body(), StandardCharsets.UTF_8);
                assertTrue(body.contains("github"), body);
                assertFalse(body.contains("github (verified)"), body);
            }
        }

        @ParameterizedTest(name = "a declared row: {0}")
        @CsvSource({"true,sonar", "false,sonar (verified)"})
        @DisplayName("the check of one credential records what its row says, and ready where the scenario declares no row")
        void shouldRecordTheDeclaredOutcomeOfOneCredential(boolean declared, String recorded) throws Exception {
            var scenario = withUnreadyProvider(new ScenarioRegistry().resolve(StandardScenarios.ONBOARDING),
                    declared ? "sonar" : "github");
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                         .initialScenario(scenario).timing(MockTiming.ORDERED).build())) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());
                runtime.goToState("providers.select@later");
                stepBody(client, auth, Map.of("link", "set", "providers", List.of("sonar")));
                stepBody(client, auth, Map.of("link", "verify_providers", "key", "sonar"));

                var result = step(client, auth, "yes");

                var config = client.send(HttpRequest.get("/api/v1/config").withHeader("Authorization", "Bearer " + runtime.token())).bodyText();
                assertAll(
                        () -> assertEquals(STATE_PROVIDERS_VERIFIED, result.get("state")),
                        () -> assertEquals(!declared, Objects.requireNonNull(JsonTree.asObject(Objects.requireNonNull(
                                JsonTree.asArray(result.get("providers"))).getFirst())).get("ready"), "the served row"),
                        () -> assertTrue(config.contains("\"" + recorded + "\""), config));
            }
        }

        @Test
        @DisplayName("adds and verifies a harness the binary does not know, failing the usage stage")
        void shouldAddAnUnknownHarness() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_UNKNOWN_HARNESS)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = Map.of("Authorization", "Bearer " + runtime.token());

                var add = step(client, auth, "add");
                assertEquals("harness.add", add.get("state"));
                assertEquals("aider", add.get("client_id"));
                assertEquals("opencode", add.get("start_from"));

                var consent = step(client, auth, "submit");
                assertEquals("harness.add-consent", consent.get("state"));
                assertEquals(ConsentKind.VERIFY_HARNESS_PROFILE.wireValue(), consent.get("kind"));

                assertEquals("harness.add", step(client, auth, "no").get("state"));
                assertEquals("harness.add-consent", step(client, auth, "submit").get("state"));

                var verified = step(client, auth, "yes");
                assertEquals("harness.verify-profile", verified.get("state"));
                var verification = HarnessVerification.fromMap(JsonTree.asObject(verified.get("verification")));
                assertFalse(verification.passed());
                assertEquals(HarnessVerificationStage.USAGE, verification.firstFailure().orElseThrow());
                assertNotNull(verification.usage());
                assertEquals(List.of("cache_write"), verification.usage().missingFigures());
            }
        }

        @Test
        @DisplayName("refuses a documents-mode change against an older revision and applies it again")
        void shouldRefuseAStaleSettingsChange() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_SETTINGS_CONFLICT)) {
                assertEquals("settings.conflict", runtime.currentStateName());
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var applied = client.send(HttpRequest.json("PUT", "/api/v1/machine/settings",
                        "{\"key\":\"documents_mode\",\"value\":\"copy\",\"revision\":4}")
                        .withHeader("Authorization", auth));
                assertEquals(200, applied.status());

                var stale = client.send(HttpRequest.json("PUT", "/api/v1/machine/settings",
                        "{\"key\":\"documents_mode\",\"value\":\"move\",\"revision\":4}")
                        .withHeader("Authorization", auth));
                assertEquals(409, stale.status());
                var conflict = MachineSettingsUpdateResult.fromJson(new String(stale.body(), StandardCharsets.UTF_8));
                assertTrue(conflict.conflict());
                assertEquals("copy", conflict.currentValue());

                var again = client.send(HttpRequest.json("PUT", "/api/v1/machine/settings",
                        "{\"key\":\"documents_mode\",\"value\":\"move\",\"revision\":5}")
                        .withHeader("Authorization", auth));
                assertEquals(200, again.status());
                var reread = MachineSettingsRecord.fromJson(new String(
                        client.send(HttpRequest.get("/api/v1/machine/settings")
                                .withHeader("Authorization", auth)).body(), StandardCharsets.UTF_8));
                assertEquals(DocumentsMode.MOVE, reread.documentsMode());
            }
        }

        private static void assertTokenReport(String scenario, String harnessId, TokenUsageCoverage coverage,
                List<String> missingFigures) throws Exception {
            try (var runtime = MockRuntime.start(scenario)) {
                var client = new UnixSocketHttpClient(runtime.socketPath());
                var auth = "Bearer " + runtime.token();

                var res = client.send(HttpRequest.get("/api/v1/onboarding/state").withHeader("Authorization", auth));
                assertEquals(200, res.status());
                var state = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
                var harness = findHarness(state, harnessId);

                assertEquals(coverage, harness.tokenUsage());
                assertNotNull(harness.usage());
                assertEquals(coverage, harness.usage().coverage());
                assertEquals(missingFigures, harness.usage().missingFigures());
            }
        }

        private static HarnessScanResult findHarness(Map<String, Object> state, String harnessId) throws Exception {
            var array = JsonTree.asArray(state.get("harnesses"));
            assertNotNull(array, "the state must list the scanned harnesses");
            for (var element : array) {
                var harness = HarnessScanResult.fromMap(JsonTree.asObject(element));
                if (harnessId.equals(harness.harnessId())) {
                    return harness;
                }
            }
            throw new AssertionError("harness not found in the scan: " + harnessId);
        }
    }

    /**
     * @param scenario a scenario
     * @param state    one of its states
     * @param member   a member of the state's facts
     * @return that member, or {@code null} when the state serves none
     */
    private static Object factOf(Scenario scenario, String state, String member) {
        var representation = JsonTree.asObject(
                Objects.requireNonNull(scenario.state(state), state).representation());
        var facts = JsonTree.asObject(Objects.requireNonNull(representation).get("facts"));
        return Objects.requireNonNull(facts).get(member);
    }

    private static int put(UnixSocketHttpClient client, String auth, String body) throws Exception {
        return client.send(HttpRequest.json("PUT", "/api/v1/machine/settings", body)
                .withHeader("Authorization", auth)).status();
    }

    /**
     * @param continueLink the run's continue link
     * @return the entry id the link names
     */
    private static String entryIdOf(String continueLink) {
        var matcher = Pattern.compile("/entries/([^/]+)/").matcher(continueLink);
        assertTrue(matcher.find(), "continue_link names an entry: " + continueLink);
        return matcher.group(1);
    }

    /**
     * @param client the client of the running mock
     * @param auth   the bearer header value
     * @return the state the onboarding reports now
     */
    private static String currentState(UnixSocketHttpClient client, String auth)
            throws Exception {
        var res = client.send(HttpRequest.get("/api/v1/onboarding/state")
                .withHeader("Authorization", auth));
        return JsonTree.string(JsonTree.asObject(
                JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8))), "state");
    }

    private static Map<String, Object> step(UnixSocketHttpClient client, Map<String, String> auth, String link)
            throws Exception {
        return stepBody(client, auth, "step_out".equals(link)
                ? Map.of("link", link, "reason", Generators.nonBlankStrings().next())
                : Map.of("link", link));
    }

    private static Map<String, Object> stepBody(UnixSocketHttpClient client, Map<String, String> auth,
            Map<String, Object> body) throws Exception {
        var res = client.send(HttpRequest.json("POST", "/api/v1/onboarding/step", JsonTree.write(body))
                .withHeader("Authorization", auth.get("Authorization")));
        assertEquals(200, res.status(), "step " + body + " must be accepted");
        var map = JsonTree.asObject(JsonTree.parse(new String(res.body(), StandardCharsets.UTF_8)));
        assertNotNull(map);
        return map;
    }

    /**
     * Takes one step of the current state with a body of its own, for the states whose answer the
     * mock records.
     *
     * @param client the client of the running mock
     * @param auth   the bearer header value
     * @param body   the step's request body
     * @return the response's status
     * @throws Exception when the request cannot be sent
     */
    private static int stepStatus(UnixSocketHttpClient client, String auth, String body)
            throws Exception {
        return client.send(HttpRequest.json("POST", "/api/v1/onboarding/step", body)
                .withHeader("Authorization", auth)).status();
    }

    /**
     * @param values the configuration resources a config read serves
     * @param key    the effective configuration key
     * @return the value served for that key, or {@code null} when the read carries none
     */
    private static String configValue(List<Object> values, String key) {
        for (var item : values) {
            var entry = JsonTree.asObject(item);
            if (entry != null && key.equals(JsonTree.string(entry, "key"))) {
                var value = entry.get("value");
                return value == null ? null : String.valueOf(value);
            }
        }
        return null;
    }

    /**
     * Copies a scenario with one provider in its {@code providers.verified} state, declared not
     * ready, so a check ends in a result without a ready provider.
     *
     * @param base     the scenario to copy
     * @param provider the provider of the unready row
     * @return the copy with an unready provider list
     */
    private static Scenario withUnreadyProvider(Scenario base, String provider) {
        var state = Objects.requireNonNull(base.state(STATE_PROVIDERS_VERIFIED));
        var representation = new LinkedHashMap<>(Objects.requireNonNull(JsonTree.asObject(state.representation())));
        var facts = new LinkedHashMap<>(Objects.requireNonNull(
                JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS))));
        facts.put("providers", List.of(Map.of("provider", provider, "ready", false)));
        representation.put(OperatorStateResource.FIELD_FACTS, facts);
        var states = new LinkedHashMap<>(base.states());
        states.put(STATE_PROVIDERS_VERIFIED, new StateDefinition(representation, state.links(), state.events(),
                state.auto(), state.chatFailures()));
        return new Scenario(base.formatVersion(), base.name(), base.description(), base.start(), base.pairingCode(),
                base.routes(), states);
    }
}
