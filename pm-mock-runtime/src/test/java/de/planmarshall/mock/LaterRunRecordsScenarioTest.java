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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.entry.PairingRequest;
import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.ScenarioLoader;

/**
 * What a later run of one aspect records in the machine's settings, and what the route of one
 * remembered consent answers for an address that names none.
 */
@DisplayName("What a later run records")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class LaterRunRecordsScenarioTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String SETTINGS = "/api/v1/machine/settings";
    private static final String STEP = "/api/v1/onboarding/step";
    private static final String LANGUAGE_LATER = "language.choose@later";
    private static final String PROVIDERS_LATER = "providers.select@later";
    private static final String AUTO_RESULT = "auto.result";
    /** One character of two chars, so that a bound counted in chars is told from one in code points. */
    private static final String SUPPLEMENTARY = Character.toString(0x1F600);
    private static final Map<String, Object> OPUS =
            Map.of("harness_id", "claude", "model_id", "opus-5.5", "source", "probe");
    private static final Map<String, Object> OUTLINE_ON_OPENCODE = Map.of("role", "outline",
            "harness_id", "opencode", "model_id", "qwen-coder-32b", "effort", "high");

    @Test
    @DisplayName("a later run of the languages records nothing of a body in the first run's spelling")
    void shouldRecordNothingOfTheFirstRunsNamesInALaterRun() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(LANGUAGE_LATER);
            var before = settings(client, auth);
            // Neither value is the one recorded: a name the engine read would change it.
            var other = "de".equals(before.languageInterface()) ? "en" : "de";

            var status = client.send(HttpRequest.json("POST", STEP, JsonTree.write(Map.of(
                    "link", "set", "language_interface", other, "language_model", other)))
                    .withHeader(AUTHORIZATION, auth)).status();

            var after = settings(client, auth);
            assertAll(
                    () -> assertEquals(200, status, "the step is taken, and records nothing"),
                    () -> assertEquals(before.languageInterface(), after.languageInterface()),
                    () -> assertEquals(before.languageModel(), after.languageModel()),
                    () -> assertEquals(before.revision(), after.revision()));
        }
    }

    @Test
    @DisplayName("a path no route answers names the state of a later run by the catalogue's id, without the scenario's mark")
    void shouldNameTheServedStateWhereNoRouteMatches() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            runtime.goToState(LANGUAGE_LATER);

            var response = client.send(HttpRequest.get("/api/v1/no-such-route")
                    .withHeader(AUTHORIZATION, "Bearer " + runtime.token()));

            var body = new String(response.body(), StandardCharsets.UTF_8);
            assertAll(
                    () -> assertEquals(404, response.status()),
                    () -> assertTrue(body.contains("in state 'language.choose'"), body),
                    () -> assertFalse(body.contains("@"), body));
        }
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("the later run of the languages declares interface and model as the parameters of its set")
    void shouldDeclareTheLanguagesOfALaterRun(String name) {
        var scenario = ScenarioLoader.load(name);
        var representation = Objects.requireNonNull(JsonTree.asObject(
                Objects.requireNonNull(scenario.states().get(LANGUAGE_LATER), LANGUAGE_LATER).representation()));
        var set = Objects.requireNonNull(JsonTree.asArray(representation.get("links"))).stream()
                .map(JsonTree::asObject)
                .filter(link -> "set".equals(JsonTree.string(Objects.requireNonNull(link), "id")))
                .findFirst().orElseThrow();

        assertEquals(Map.of("interface", "enum[de|en]", "model", "enum[same|de|en]"),
                JsonTree.asObject(Objects.requireNonNull(set).get("params")));
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("a later run of the providers moves the revision of the settings when it changes what is recorded")
    void shouldMoveTheRevisionWithTheRecordedProviders(String scenario) throws Exception {
        try (var runtime = MockRuntime.start(scenario)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("providers.select@later");
            var before = settings(client, auth).revision();

            var status = client.send(HttpRequest.json("POST", STEP, "{\"link\":\"set\",\"providers\":[\"sonar\"]}")
                    .withHeader(AUTHORIZATION, auth)).status();

            var after = settings(client, auth).revision();
            assertAll(
                    () -> assertEquals(200, status),
                    () -> assertEquals(before + 1, after, "the providers are part of the record a stale write is held against"));
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"%", "%zz", "con%2"})
    @DisplayName("the withdrawal of a consent whose address is no valid encoding is answered target_not_found")
    void shouldAnswerAMalformedConsentAddress(String segment) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var before = settings(client, auth);

            var answer = client.send(HttpRequest.delete("/api/v1/machine/consents/"
                    + Generators.letterStrings(1, 6).next() + segment).withHeader(AUTHORIZATION, auth));

            var body = new String(answer.body(), StandardCharsets.UTF_8);
            var after = settings(client, auth);
            assertAll(
                    () -> assertEquals(404, answer.status(), body),
                    () -> assertTrue(body.contains("\"error\":\"target_not_found\""), body),
                    () -> assertEquals(before.consents().size(), after.consents().size()));
        }
    }

    @ParameterizedTest(name = "{0} enters {1}")
    @CsvSource({"change:language,language.choose,0,0", "change:harness,harness.consent,1,1",
            "change:store,store.choose,5,4"})
    @DisplayName("a change opened from the automatic run's result leaves the machine not set up: the result is not accepted")
    void shouldReportNoSetUpMachineInAChangeOfTheResult(String change, String entered, int doneSteps,
            int summarised) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(AUTO_RESULT);

            var step = client.send(HttpRequest.json("POST", STEP, JsonTree.write(Map.of("link", change)))
                    .withHeader(AUTHORIZATION, auth));

            var status = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(
                    client.send(HttpRequest.get("/api/v1/status").withHeader(AUTHORIZATION, auth)).bodyText())));
            var onboard = Objects.requireNonNull(JsonTree.asObject(status.get("onboard")), status.toString());
            var state = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(
                    client.send(HttpRequest.get("/api/v1/onboarding/state").withHeader(AUTHORIZATION, auth)).bodyText())));
            var summaries = Objects.requireNonNull(JsonTree.asObject(state.get("step_summaries")), state.toString());
            assertAll(
                    () -> assertEquals(200, step.status(), step.bodyText()),
                    () -> assertEquals(entered, JsonTree.string(onboard, "state")),
                    () -> assertEquals(Boolean.FALSE, onboard.get("completed"), "the first run is not over"),
                    () -> assertEquals(Boolean.FALSE, status.get("onboarded"), "done alone accepts the result"),
                    () -> assertEquals(JsonTree.integer(onboard, "step"), JsonTree.integer(state, "completed_steps"),
                            "the state counts the done steps as the status does"),
                    () -> assertEquals(doneSteps, JsonTree.integer(state, "completed_steps")),
                    () -> assertEquals(summarised, summaries.size(),
                            "a summary for each done step that has one: " + summaries));
        }
    }

    @Test
    @DisplayName("the language of a change opened from the result is recorded under the names its link declares, on a machine that is not set up")
    void shouldRecordTheLanguageOfAChangeOfTheResult() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(AUTO_RESULT);
            var before = settings(client, auth);
            var other = "de".equals(before.languageInterface()) ? "en" : "de";
            client.send(HttpRequest.json("POST", STEP, "{\"link\":\"change:language\"}").withHeader(AUTHORIZATION, auth));
            var during = client.send(HttpRequest.get("/api/v1/status").withHeader(AUTHORIZATION, auth)).bodyText();

            var answer = client.send(HttpRequest.json("POST", STEP, JsonTree.write(Map.of(
                    "link", "set", "interface", other, "model", "same"))).withHeader(AUTHORIZATION, auth));

            var after = settings(client, auth);
            assertAll(
                    () -> assertEquals(Boolean.FALSE, Objects.requireNonNull(
                            JsonTree.asObject(JsonTree.parse(during))).get("onboarded"), during),
                    () -> assertEquals(200, answer.status(), answer.bodyText()),
                    () -> assertTrue(answer.bodyText().contains("\"state\":\"auto.result\""), answer.bodyText()),
                    () -> assertEquals(other, after.languageInterface()),
                    () -> assertEquals("same", after.languageModel()));
        }
    }

    @Test
    @DisplayName("a later run that changes the providers announces settings.changed of the machine with the new revision")
    void shouldAnnounceTheChangedProviders() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(PROVIDERS_LATER);
            var before = settings(client, auth).revision();
            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader(AUTHORIZATION, auth))) {
                var events = exchange.events();

                client.send(HttpRequest.json("POST", STEP, "{\"link\":\"set\",\"providers\":[\"sonar\"]}")
                        .withHeader(AUTHORIZATION, auth));

                var event = Objects.requireNonNull(events.next());
                var data = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(event.data())), event.data());
                assertAll(
                        () -> assertEquals("settings.changed", event.event()),
                        () -> assertEquals("machine", JsonTree.string(data, "level")),
                        () -> assertEquals(List.of("providers"), data.get("keys")),
                        () -> assertEquals(before + 1, JsonTree.integer(data, "revision")));
            }
        }
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("a later run that drops SonarCloud again leaves the settings without it: the recorded choice is not the default picture")
    void shouldNotDrawTheDefaultPictureForARecordedChoice(String scenario) throws Exception {
        try (var runtime = MockRuntime.start(scenario)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(PROVIDERS_LATER);
            client.send(HttpRequest.json("POST", STEP, "{\"link\":\"set\",\"providers\":[\"github\",\"sonar\"]}")
                    .withHeader(AUTHORIZATION, auth));
            // The way a client takes: a jump of the control route would seed the engine anew.
            client.send(HttpRequest.json("POST", STEP, "{\"link\":\"reconfigure:providers\"}")
                    .withHeader(AUTHORIZATION, auth));

            var second = client.send(HttpRequest.json("POST", STEP, "{\"link\":\"set\",\"providers\":[\"github\"]}")
                    .withHeader(AUTHORIZATION, auth));

            var providers = settings(client, auth).aspects().stream()
                    .filter(aspect -> aspect.aspect() == OnboardingAspect.PROVIDERS).findFirst().orElseThrow();
            assertAll(
                    () -> assertEquals(200, second.status(), second.bodyText()),
                    () -> assertEquals("GitHub", providers.summary()),
                    () -> assertEquals("github", providers.current()));
        }
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("a variant a later run records as native comes back as native in the settings and in the next proposal")
    void shouldKeepTheVariantOfARecordedProvider(String scenario) throws Exception {
        try (var runtime = MockRuntime.start(scenario)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(PROVIDERS_LATER);
            var saved = client.send(HttpRequest.json("POST", STEP,
                    "{\"link\":\"set\",\"providers\":[{\"provider\":\"github\",\"variant\":\"native\"}]}")
                    .withHeader(AUTHORIZATION, auth));
            var settingsBody = client.send(HttpRequest.get(SETTINGS).withHeader(AUTHORIZATION, auth)).bodyText();
            var settings = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(settingsBody)));
            var providers = JsonTree.asArray(settings.get("aspects")).stream()
                    .map(JsonTree::asObject)
                    .filter(aspect -> "providers".equals(JsonTree.string(aspect, "aspect")))
                    .findFirst().orElseThrow();
            var values = Objects.requireNonNull(JsonTree.asObject(providers.get("values")));
            var row = JsonTree.asArray(values.get("providers")).stream()
                    .map(JsonTree::asObject)
                    .filter(item -> "github".equals(JsonTree.string(item, "provider")))
                    .findFirst().orElseThrow();

            client.send(HttpRequest.json("POST", STEP, "{\"link\":\"reconfigure:providers\"}")
                    .withHeader(AUTHORIZATION, auth));
            var proposed = client.send(HttpRequest.get("/api/v1/onboarding/state")
                    .withHeader(AUTHORIZATION, auth)).bodyText();
            var proposedState = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(proposed)));
            var proposedRows = JsonTree.asArray(proposedState.get("providers")).stream()
                    .map(JsonTree::asObject)
                    .filter(item -> "github".equals(JsonTree.string(item, "provider")))
                    .findFirst().orElseThrow();

            assertAll(
                    () -> assertEquals(200, saved.status(), saved.bodyText()),
                    () -> assertEquals("native", JsonTree.string(row, "variant"), settingsBody),
                    () -> assertEquals("native", JsonTree.string(proposedRows, "variant"), proposed));
        }
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("a save without a check leaves an unchanged provider verified")
    void shouldKeepAnUnchangedProviderVerifiedWithoutACheck(String scenario) throws Exception {
        try (var runtime = MockRuntime.start(scenario)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(PROVIDERS_LATER);
            client.send(HttpRequest.json("POST", STEP,
                    "{\"link\":\"set\",\"providers\":[{\"provider\":\"github\",\"variant\":\"gh\"}],"
                            + "\"verify\":\"true\"}")
                    .withHeader(AUTHORIZATION, auth));
            var verified = client.send(HttpRequest.get("/api/v1/config").withHeader(AUTHORIZATION, auth))
                    .bodyText();

            // The check ends in its result, which is left for the settings.
            client.send(HttpRequest.json("POST", STEP, "{\"link\":\"done\"}")
                    .withHeader(AUTHORIZATION, auth));
            client.send(HttpRequest.json("POST", STEP, "{\"link\":\"reconfigure:providers\"}")
                    .withHeader(AUTHORIZATION, auth));
            var saved = client.send(HttpRequest.json("POST", STEP,
                    "{\"link\":\"set\",\"providers\":[{\"provider\":\"github\",\"variant\":\"gh\"}],"
                            + "\"verify\":\"false\"}")
                    .withHeader(AUTHORIZATION, auth));
            var after = client.send(HttpRequest.get("/api/v1/config").withHeader(AUTHORIZATION, auth))
                    .bodyText();

            assertAll(
                    () -> assertTrue(verified.contains("github (verified)"), verified),
                    () -> assertEquals(200, saved.status(), saved.bodyText()),
                    () -> assertTrue(after.contains("github (verified)"), after));
        }
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("a second later run of the harnesses ticks what the first enrolled, and not what was removed")
    void shouldProposeTheHarnessesOfTheFirstLaterRun(String scenario) throws Exception {
        try (var runtime = MockRuntime.start(scenario)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("harness.choose@later");
            var saved = client.send(HttpRequest.json("POST", STEP,
                    JsonTree.write(Map.of("link", "set",
                            "harnesses", List.of("claude", "codex"), "default", "codex")))
                    .withHeader(AUTHORIZATION, auth));
            client.send(HttpRequest.json("POST", STEP, "{\"link\":\"reconfigure:harnesses\"}")
                    .withHeader(AUTHORIZATION, auth));
            var consent = client.send(HttpRequest.json("POST", STEP, "{\"link\":\"yes\"}")
                    .withHeader(AUTHORIZATION, auth));
            var state = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(consent.bodyText())));
            var rows = JsonTree.asArray(state.get("harnesses")).stream()
                    .map(JsonTree::asObject)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(
                            row -> JsonTree.string(row, "harness_id"), row -> row));

            assertAll(
                    () -> assertEquals(200, saved.status(), saved.bodyText()),
                    () -> assertEquals(200, consent.status(), consent.bodyText()),
                    () -> assertEquals("harness.choose", JsonTree.string(state, "state"),
                            consent.bodyText()),
                    () -> assertEquals(Boolean.TRUE, rows.get("claude").get("enrolled"), consent.bodyText()),
                    () -> assertEquals(Boolean.FALSE, rows.get("opencode").get("enrolled"), consent.bodyText()),
                    () -> assertEquals(Boolean.TRUE, rows.get("codex").get("enrolled"), consent.bodyText()),
                    () -> assertEquals(Boolean.TRUE, rows.get("codex").get("default"), consent.bodyText()),
                    () -> assertEquals("codex", JsonTree.string(state, "default"), consent.bodyText()));
        }
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("a later run of the credential store proposes the store the first later run recorded")
    void shouldProposeTheCredentialStoreOfTheFirstLaterRun(String scenario) throws Exception {
        try (var runtime = MockRuntime.start(scenario)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("store.choose@later");
            var saved = client.send(HttpRequest.json("POST", STEP,
                    "{\"link\":\"set\",\"current\":\"file\"}")
                    .withHeader(AUTHORIZATION, auth));
            // Another store is recorded once the move of the tokens is confirmed.
            client.send(HttpRequest.json("POST", STEP, "{\"link\":\"move\"}")
                    .withHeader(AUTHORIZATION, auth));
            OperatorInteractionScenarioTest.waitForState(runtime, "settings.choose");
            var again = client.send(HttpRequest.json("POST", STEP,
                    "{\"link\":\"reconfigure:credentials\"}")
                    .withHeader(AUTHORIZATION, auth));
            var state = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(again.bodyText())));

            var operator = Objects.requireNonNull(JsonTree.asObject(state.get("operator")));
            var facts = Objects.requireNonNull(JsonTree.asObject(operator.get("facts")));
            assertAll(
                    () -> assertEquals(200, saved.status(), saved.bodyText()),
                    () -> assertEquals(200, again.status(), again.bodyText()),
                    () -> assertEquals("store.choose", JsonTree.string(state, "state"), again.bodyText()),
                    () -> assertEquals("file", JsonTree.string(state, "current"), again.bodyText()),
                    () -> assertEquals("file", JsonTree.string(facts, "current"), again.bodyText()));
        }
    }

    @Test
    @DisplayName("a later run that records GitHub alone on a fresh machine leaves the settings without SonarCloud, and moves the revision")
    void shouldReplaceTheDefaultPictureWithTheFirstRecordedList() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(PROVIDERS_LATER);
            var before = settings(client, auth);

            var answer = client.send(HttpRequest.json("POST", STEP, "{\"link\":\"set\",\"providers\":[\"github\"]}")
                    .withHeader(AUTHORIZATION, auth));

            var after = settings(client, auth);
            var providers = after.aspects().stream()
                    .filter(aspect -> aspect.aspect() == OnboardingAspect.PROVIDERS).findFirst().orElseThrow();
            assertAll(
                    () -> assertEquals(200, answer.status(), answer.bodyText()),
                    () -> assertEquals("GitHub", providers.summary()),
                    () -> assertEquals(before.revision() + 1, after.revision(), "the aspect reads otherwise"));
        }
    }

    @Test
    @DisplayName("a browser that pairs again is answered and announced with the label its device was given, not the first one")
    void shouldAnswerAPairingAgainWithTheRecordedLabel() throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(StandardScenarios.WEB_PAIRING)
                     .webPort(0).timing(MockTiming.ORDERED).build())) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var first = pair(runtime);
            var label = "renamed-" + Generators.letterStrings(4, 12).next();
            var renamed = client.send(HttpRequest.json("PATCH",
                    "/api/v1/web/devices/" + JsonTree.string(first, "device_id"),
                    JsonTree.write(Map.of("label", label))).withHeader(AUTHORIZATION, auth));
            var issued = client.send(HttpRequest.json("POST", "/api/v1/web/pairings",
                    new PairingRequest(Generators.enumValues(PairingVerb.class).next(), null).toJson())
                    .withHeader(AUTHORIZATION, auth));
            assertEquals(200, renamed.status(), renamed.bodyText());
            assertEquals(201, issued.status(), issued.bodyText());
            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader(AUTHORIZATION, auth))) {
                var events = exchange.events();

                var again = pair(runtime);

                var event = Objects.requireNonNull(events.next());
                assertAll(
                        () -> assertEquals(label, JsonTree.string(again, "label")),
                        () -> assertEquals("device.paired", event.event()),
                        () -> assertEquals(label, JsonTree.string(
                                Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(event.data()))), "label")));
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("aspectsWithAnAnswer")
    @DisplayName("leaving a later run records nothing of what its set would record")
    void shouldRecordNothingWhenALaterRunIsLeft(String link, String state, Map<String, Object> answer)
            throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("settings.choose");
            var opened = open(client, auth, link);
            var before = recorded(client, auth);
            var leave = new LinkedHashMap<>(answer);
            leave.put("link", "step_out");
            leave.put("reason", Generators.nonBlankStrings().next());

            var left = client.send(HttpRequest.json("POST", STEP, JsonTree.write(leave)).withHeader(AUTHORIZATION, auth));

            var after = recorded(client, auth);
            var openedAgain = open(client, auth, link);
            var set = new LinkedHashMap<>(answer);
            set.put("link", "set");
            client.send(HttpRequest.json("POST", STEP, JsonTree.write(set)).withHeader(AUTHORIZATION, auth));
            if ("credentials".equals(link)) {
                // Another store is recorded once the move of the tokens is confirmed.
                client.send(HttpRequest.json("POST", STEP, "{\"link\":\"move\"}").withHeader(AUTHORIZATION, auth));
                OperatorInteractionScenarioTest.waitForState(runtime, "settings.choose");
            }
            var openedAfterSet = open(client, auth, link);
            assertAll(
                    () -> assertEquals(state, JsonTree.string(opened, "state"), opened.toString()),
                    () -> assertEquals(200, left.status(), left.bodyText()),
                    () -> assertEquals("settings.choose", JsonTree.string(object(left), "state"), left.bodyText()),
                    () -> assertEquals(before, after, "the settings and the configuration of the machine"),
                    () -> assertEquals(opened.get("operator"), openedAgain.get("operator"), "what the run proposes"),
                    () -> assertNotEquals(opened.get("operator"), openedAfterSet.get("operator"),
                            "the same answer is recorded by its set, so leaving could have recorded it"));
        }
    }

    static Stream<Arguments> aspectsWithAnAnswer() {
        return Stream.of(
                Arguments.of("language", "language.choose", Map.of("interface", "de", "model", "de")),
                Arguments.of("harnesses", "harness.choose",
                        Map.of("harnesses", List.of("claude", "codex"), "default", "codex")),
                Arguments.of("models", "catalogue.select", Map.of("models", List.of(OPUS))),
                Arguments.of("roles", "roles.review", Map.of("roles", List.of(OUTLINE_ON_OPENCODE))),
                Arguments.of("credentials", "store.choose", Map.of("current", "file")),
                Arguments.of("providers", "providers.select", Map.of("providers", List.of("github", "sonar"))),
                Arguments.of("plan-defaults", "defaults.review", Map.of("landing", "landing.files")));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"without a reason", "with an empty reason", "with a reason above 2000 characters",
            "with a number", "with null", "with a list"})
    @DisplayName("a step_out whose reason is not the text[1..2000] its link declares is refused, by either address")
    void shouldRefuseAStepOutWithoutAValidReason(String wrong) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(LANGUAGE_LATER);
            var body = new LinkedHashMap<String, Object>();
            body.put("link", "step_out");
            if (wrong.contains("empty")) {
                body.put("reason", "");
            } else if (wrong.contains("above")) {
                // Counted in code points: each of these takes two chars.
                body.put("reason", SUPPLEMENTARY.repeat(2001));
            } else if (wrong.contains("number")) {
                body.put("reason", Generators.integers(1, 2000).next());
            } else if (wrong.contains("null")) {
                body.put("reason", null);
            } else if (wrong.contains("list")) {
                body.put("reason", List.of(Generators.nonBlankStrings().next()));
            }

            var byStep = client.send(HttpRequest.json("POST", STEP, JsonTree.write(body))
                    .withHeader(AUTHORIZATION, auth));
            var byLink = client.send(HttpRequest.json("POST", "/api/v1/onboarding/settings", JsonTree.write(body))
                    .withHeader(AUTHORIZATION, auth));
            var stateAfter = state(client, auth);
            body.put("reason", SUPPLEMENTARY.repeat(2000));
            var longest = client.send(HttpRequest.json("POST", STEP, JsonTree.write(body))
                    .withHeader(AUTHORIZATION, auth));

            assertAll(
                    () -> assertEquals(400, byStep.status(), byStep.bodyText()),
                    () -> assertEquals("invalid_arguments", JsonTree.string(object(byStep), "error")),
                    () -> assertEquals("language.choose", JsonTree.string(object(byStep), "state")),
                    () -> assertEquals(400, byLink.status(), byLink.bodyText()),
                    () -> assertEquals("language.choose", JsonTree.string(stateAfter, "state"), "nothing was left"),
                    () -> assertEquals(200, longest.status(), longest.bodyText()));
        }
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("the speech role opened from a later run of the roles offers step_out on both its questions, on a machine that stays set up")
    void shouldOfferStepOutInTheSpeechWalkOfALaterRun(String scenario) throws Exception {
        try (var runtime = MockRuntime.start(scenario)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("roles.review@later");

            var choose = step(client, auth, Map.of("link", "speech"));
            var consent = step(client, auth, Map.of("link", "allow", "methods", List.of("browser")));
            var left = step(client, auth, Map.of("link", "step_out", "reason", Generators.nonBlankStrings().next()));

            assertAll(
                    () -> assertEquals("roles.speech", JsonTree.string(choose, "state")),
                    () -> assertEquals(Map.of("reason", "text[1..2000]"), stepOutParams(choose), choose.toString()),
                    () -> assertEquals(8, JsonTree.integer(choose, "completed_steps"),
                            "the walk belongs to the later run of a machine that is set up"),
                    () -> assertEquals("roles.speech-consent", JsonTree.string(consent, "state")),
                    () -> assertEquals(Map.of("reason", "text[1..2000]"), stepOutParams(consent), consent.toString()),
                    () -> assertEquals("settings.choose", JsonTree.string(left, "state")));
        }
    }

    @Test
    @DisplayName("the speech role opened from the first run offers no step_out, and refuses one that is sent")
    void shouldOfferNoStepOutInTheSpeechWalkOfTheFirstRun() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("roles.review");

            var choose = step(client, auth, Map.of("link", "speech"));
            var consent = step(client, auth, Map.of("link", "allow", "methods", List.of("browser")));
            var refused = client.send(HttpRequest.json("POST", STEP, JsonTree.write(
                    Map.of("link", "step_out", "reason", Generators.nonBlankStrings().next())))
                    .withHeader(AUTHORIZATION, auth));

            assertAll(
                    () -> assertEquals(Map.of(), stepOutParams(choose), choose.toString()),
                    () -> assertFalse(Objects.requireNonNull(JsonTree.asObject(choose.get("links")))
                            .containsKey("step_out"), choose.toString()),
                    () -> assertEquals(Map.of(), stepOutParams(consent), consent.toString()),
                    () -> assertEquals(409, refused.status(), refused.bodyText()),
                    () -> assertEquals("act_not_available", JsonTree.string(object(refused), "error")),
                    () -> assertEquals("roles.speech-consent", JsonTree.string(state(client, auth), "state")));
        }
    }

    @ParameterizedTest(name = "then {0}")
    @CsvSource(delimiter = ';', value = {
            "[{\"provider\":\"github\",\"variant\":\"gh\"},{\"provider\":\"sonar\"}];github (verified), sonar",
            "[{\"provider\":\"sonar\"},{\"provider\":\"github\",\"variant\":\"gh\"}];sonar, github (verified)",
            "[{\"provider\":\"github\",\"variant\":\"native\"}];github",
            "[{\"provider\":\"sonar\"}];sonar"})
    @DisplayName("a save without a check keeps each provider verified that is still used in the same variant")
    void shouldKeepTheVerificationOfEachProvider(String providers, String enabled) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(PROVIDERS_LATER);
            step(client, auth, Map.of("link", "set", "verify", "true",
                    "providers", List.of(Map.of("provider", "github", "variant", "gh"))));
            // The check ends in its result, which is left for the settings.
            step(client, auth, Map.of("link", "done"));
            step(client, auth, Map.of("link", "reconfigure:providers"));

            step(client, auth, Map.of("link", "set", "verify", "false", "providers", JsonTree.parse(providers)));

            var config = client.send(HttpRequest.get("/api/v1/config").withHeader(AUTHORIZATION, auth)).bodyText();
            var recorded = Objects.requireNonNull(JsonTree.asArray(JsonTree.parse(config))).stream()
                    .map(value -> Objects.requireNonNull(JsonTree.asObject(value)))
                    .filter(value -> "providers.enabled".equals(value.get("key")))
                    .findFirst().orElseThrow();
            assertEquals(enabled, recorded.get("value"), config);
        }
    }

    /** The two forms an answer names a model in that the operator typed, each with the id typed. */
    static Stream<Arguments> typedModels() {
        var typed = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        return Stream.of(
                Arguments.of(Map.of("models", List.of(
                        Map.of("harness_id", "claude", "model_id", "opus-5.5", "source", "probe"),
                        Map.of("harness_id", "opencode", "model_id", typed, "source", "operator"))), typed),
                Arguments.of(Map.of("allow", "claude:opus-5.5,opencode:" + typed), typed));
    }

    @ParameterizedTest(name = "recorded as {0}")
    @MethodSource("typedModels")
    @DisplayName("a second later run of the models proposes the models the first allowed, and keeps them over a set that names none")
    void shouldProposeTheRecordedModels(Map<String, Object> answer, String typed) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("catalogue.select@later");
            var body = new LinkedHashMap<>(answer);
            body.put("link", "set");
            step(client, auth, body);

            var second = step(client, auth, Map.of("link", "reconfigure:models"));
            step(client, auth, Map.of("link", "set"));
            var third = step(client, auth, Map.of("link", "reconfigure:models"));

            // What was not allowed stays on offer, so that it can be allowed again.
            var recorded = List.of(
                    Map.of("harness_id", "claude", "model_id", "opus-5.5", "source", "probe", "recommended", true),
                    Map.of("harness_id", "claude", "model_id", "sonnet-5.5", "source", "probe", "recommended", false),
                    Map.of("harness_id", "opencode", "model_id", "qwen-coder-32b", "source", "operator",
                            "recommended", false),
                    Map.of("harness_id", "opencode", "model_id", typed, "source", "operator",
                            "recommended", true));
            assertAll(
                    () -> assertEquals(recorded, second.get("models")),
                    () -> assertEquals("claude:opus-5.5,opencode:" + typed, second.get("allow")),
                    () -> assertEquals(recorded, third.get("models")));
        }
    }

    @Test
    @DisplayName("the ids the terminal's dialogue sends are recorded with the harness that offers them, one typed before included")
    void shouldRecordTheModelsNamedByTheirIds() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var typed = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
            runtime.goToState("settings.choose");
            open(client, auth, "models");
            step(client, auth, Map.of("link", "set", "allow", "opencode:" + typed));
            open(client, auth, "models");

            step(client, auth, Map.of("link", "set", "models", List.of("sonnet-5.5", typed)));

            assertEquals("claude:sonnet-5.5,opencode:" + typed, open(client, auth, "models").get("allow"));
        }
    }

    @Test
    @DisplayName("the address of a link serves the recorded models as the step route does")
    void shouldProposeTheRecordedModelsAtTheLinksOwnAddress() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("settings.choose");
            open(client, auth, "models");
            step(client, auth, Map.of("link", "set", "allow", "claude:sonnet-5.5"));

            var byAddress = client.send(HttpRequest.json("POST", "/api/v1/onboarding/settings/reconfigure/models", "{}")
                    .withHeader(AUTHORIZATION, auth));

            var facts = Objects.requireNonNull(JsonTree.asObject(object(byAddress).get("facts")), byAddress.bodyText());
            assertAll(
                    () -> assertEquals("claude:sonnet-5.5", facts.get("allow")),
                    () -> assertEquals(state(client, auth).get("models"), facts.get("models")));
        }
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = ';', value = {
            "claude:opus-5.5;1 model on 1 harness;1;1",
            "claude:opus-5.5,claude:sonnet-5.5;2 models on 1 harness;2;1",
            "claude:opus-5.5,claude:sonnet-5.5,opencode:qwen-coder-32b;3 models on 2 harnesses;3;2"})
    @DisplayName("the settings count the models a later run recorded, as the configuration does")
    void shouldCountTheRecordedModelsInTheSettings(String allow, String summary, int models, int harnesses)
            throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("settings.choose");
            open(client, auth, "models");

            step(client, auth, Map.of("link", "set", "allow", allow));

            var served = object(client.send(HttpRequest.get(SETTINGS).withHeader(AUTHORIZATION, auth)));
            var aspect = Objects.requireNonNull(JsonTree.asArray(served.get("aspects"))).stream()
                    .map(row -> Objects.requireNonNull(JsonTree.asObject(row)))
                    .filter(row -> "catalogue".equals(row.get("aspect"))).findFirst().orElseThrow();
            var values = Objects.requireNonNull(JsonTree.asObject(aspect.get("values")));
            assertAll(
                    () -> assertEquals(summary, aspect.get("summary")),
                    () -> assertEquals(String.valueOf(models), aspect.get("current")),
                    () -> assertEquals(models, JsonTree.integer(values, "model_count")),
                    () -> assertEquals(harnesses, JsonTree.integer(values, "harness_count")));
        }
    }

    @ParameterizedTest(name = "{0}, then {1}")
    @CsvSource(delimiter = ';', quoteCharacter = '~', value = {
            "{\"set\":\"outline=opencode:qwen-coder-32b:low\"};{\"set\":\"outline=opencode:qwen-coder-32b\"};low",
            "{};{\"set\":\"outline=claude:opus-5.5\"};high",
            "{\"set\":\"outline=claude:opus-5.5:low\"};{\"set\":\"outline=opencode:qwen-coder-32b\"};~~",
            "{\"set\":\"outline=claude:opus-5.5:low\"};{\"roles\":[{\"role\":\"outline\",\"harness_id\":\"claude\","
                    + "\"model_id\":\"opus-5.5\",\"effort\":\"\"}]};~~"})
    @DisplayName("an assignment that names no effort keeps the one of the same model, and an effort set to none is none")
    void shouldKeepTheEffortOfTheSameModel(String first, String second, String effort) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("settings.choose");
            open(client, auth, "roles");
            step(client, auth, setOf(first));
            open(client, auth, "roles");

            step(client, auth, setOf(second));

            var row = firstRow(open(client, auth, "roles"), "roles");
            assertEquals(effort, row.get("effort"), row.toString());
        }
    }

    @ParameterizedTest(name = "recorded as {0}")
    @ValueSource(strings = {
            "{\"roles\":[{\"role\":\"outline\",\"harness_id\":\"opencode\",\"model_id\":\"qwen-coder-32b\",\"effort\":\"low\"}]}",
            "{\"set\":\"outline=opencode:qwen-coder-32b:low\"}"})
    @DisplayName("a second later run of the roles proposes the assignment the first recorded, and the harnesses count it")
    void shouldProposeTheRecordedRoles(String answer) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("settings.choose");
            var countsBefore = usedByRoles(open(client, auth, "harnesses"));
            step(client, auth, Map.of("link", "step_out", "reason", Generators.nonBlankStrings().next()));
            open(client, auth, "roles");
            step(client, auth, setOf(answer));

            var row = firstRow(open(client, auth, "roles"), "roles");
            step(client, auth, Map.of("link", "step_out", "reason", Generators.nonBlankStrings().next()));
            var countsAfter = usedByRoles(open(client, auth, "harnesses"));
            step(client, auth, Map.of("link", "step_out", "reason", Generators.nonBlankStrings().next()));
            open(client, auth, "roles");
            step(client, auth, Map.of("link", "set", "reset_all", "true"));
            var resetRow = firstRow(open(client, auth, "roles"), "roles");

            assertAll(
                    () -> assertEquals(Map.of("claude", 1, "opencode", 0, "codex", 0), countsBefore),
                    () -> assertEquals("opencode", row.get("harness_id")),
                    () -> assertEquals("qwen-coder-32b", row.get("model_id")),
                    () -> assertEquals("low", row.get("effort")),
                    () -> assertEquals("changed", row.get("origin")),
                    () -> assertEquals(Map.of("claude", 0, "opencode", 1, "codex", 0), countsAfter),
                    () -> assertEquals("claude", resetRow.get("harness_id")));
        }
    }

    @ParameterizedTest(name = "{0} leads to {1}")
    @CsvSource({"accept,sonnet-5.5", "reject,opus-5.5"})
    @DisplayName("a departure of the steward is proposed again as it was decided")
    void shouldProposeADecidedDeparture(String decision, String model) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("roles.review@later-proposed");

            step(client, auth, Map.of("link", "set", "departures",
                    List.of(Map.of("role", "outline", "decision", decision))));

            var decided = firstRow(open(client, auth, "roles"), "roles");
            step(client, auth, Map.of("link", "set", "set", "outline=claude:" + model));
            var assigned = firstRow(open(client, auth, "roles"), "roles");
            assertAll(
                    () -> assertEquals(model, decided.get("model_id")),
                    () -> assertEquals("high", decided.get("effort")),
                    () -> assertEquals("high", assigned.get("effort"), "the same model named without an effort"));
        }
    }

    @Test
    @DisplayName("a check of the providers records for each of them what its result shows")
    void shouldRecordTheResultTheCheckShows() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState(PROVIDERS_LATER);

            var result = step(client, auth, Map.of("link", "set", "verify", "true", "providers",
                    List.of(Map.of("provider", "github", "variant", "gh"), Map.of("provider", "sonar"),
                            Map.of("provider", "codeberg"))));

            var config = client.send(HttpRequest.get("/api/v1/config").withHeader(AUTHORIZATION, auth)).bodyText();
            var shown = Objects.requireNonNull(JsonTree.asArray(result.get("providers"))).stream()
                    .map(row -> Objects.requireNonNull(JsonTree.asObject(row)))
                    .map(row -> row.get("provider") + "=" + row.get("ready")).toList();
            assertAll(
                    () -> assertEquals(List.of("github=true", "sonar=true", "codeberg=true"), shown),
                    () -> assertTrue(config.contains("github (verified), sonar (verified), codeberg (verified)"), config));
        }
    }

    @Test
    @DisplayName("leaving a question for consents remembers none of them")
    void shouldRememberNoConsentWhenTheQuestionIsLeft() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            runtime.goToState("harness.consent@later");
            var before = client.send(HttpRequest.get(SETTINGS).withHeader(AUTHORIZATION, auth)).bodyText();

            step(client, auth, Map.of("link", "step_out", "reason", Generators.nonBlankStrings().next(),
                    "remember", List.of("model_advice")));

            var after = client.send(HttpRequest.get(SETTINGS).withHeader(AUTHORIZATION, auth));
            assertAll(
                    () -> assertEquals(200, after.status(), after.bodyText()),
                    () -> assertEquals(before, after.bodyText()));
        }
    }

    private static Map<String, Object> setOf(String answer) throws Exception {
        var body = new LinkedHashMap<>(Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(answer))));
        body.put("link", "set");
        return body;
    }

    /** Opens a later run from the settings, past the consent of the scan where it asks one. */
    private static Map<String, Object> open(UnixSocketHttpClient client, String auth, String link) throws Exception {
        var entered = step(client, auth, Map.of("link", "reconfigure:" + link));
        return "harness.consent".equals(JsonTree.string(entered, "state"))
                ? step(client, auth, Map.of("link", "yes")) : entered;
    }

    private static Map<String, Object> step(UnixSocketHttpClient client, String auth, Map<String, Object> body)
            throws Exception {
        var answer = client.send(HttpRequest.json("POST", STEP, JsonTree.write(body)).withHeader(AUTHORIZATION, auth));
        assertEquals(200, answer.status(), answer.bodyText());
        return object(answer);
    }

    private static Map<String, Object> state(UnixSocketHttpClient client, String auth) throws Exception {
        return object(client.send(HttpRequest.get("/api/v1/onboarding/state").withHeader(AUTHORIZATION, auth)));
    }

    private static Map<String, Object> object(de.planmarshall.api.http.HttpResponse answer) throws Exception {
        return Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(answer.bodyText())), answer.bodyText());
    }

    /** What the machine has recorded: its settings and its configuration. */
    private static List<String> recorded(UnixSocketHttpClient client, String auth) throws Exception {
        return List.of(client.send(HttpRequest.get(SETTINGS).withHeader(AUTHORIZATION, auth)).bodyText(),
                client.send(HttpRequest.get("/api/v1/config").withHeader(AUTHORIZATION, auth)).bodyText());
    }

    private static Map<String, Object> firstRow(Map<String, Object> state, String member) {
        return Objects.requireNonNull(JsonTree.asObject(
                Objects.requireNonNull(JsonTree.asArray(state.get(member)), member).getFirst()));
    }

    private static Map<Object, Object> usedByRoles(Map<String, Object> state) {
        return Objects.requireNonNull(JsonTree.asArray(state.get("harnesses"))).stream()
                .map(row -> Objects.requireNonNull(JsonTree.asObject(row)))
                .collect(Collectors.toMap(row -> row.get("harness_id"),
                        row -> Objects.requireNonNull(JsonTree.integer(row, "used_by_roles"), row.toString())));
    }

    /** The parameters the state's {@code step_out} declares; empty where the state offers none. */
    private static Map<String, Object> stepOutParams(Map<String, Object> state) {
        var operator = Objects.requireNonNull(JsonTree.asObject(state.get("operator")));
        return Objects.requireNonNull(JsonTree.asArray(operator.get("links"))).stream()
                .map(link -> Objects.requireNonNull(JsonTree.asObject(link)))
                .filter(link -> "step_out".equals(link.get("id")))
                .map(link -> Objects.requireNonNull(JsonTree.asObject(link.get("params"))))
                .findFirst().orElse(Map.of());
    }

    /**
     * @param runtime the mock, with its web listener
     * @return the answer to the redemption of the pairing code that is open
     */
    private static Map<String, Object> pair(MockRuntime runtime) throws Exception {
        var request = java.net.http.HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + runtime.webPort() + "/api/v1/pair"))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(
                        JsonTree.write(Map.of("code", Objects.requireNonNull(runtime.pairingCode())))))
                .build();
        try (var http = HttpClient.newHttpClient()) {
            var answer = http.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, answer.statusCode(), answer.body());
            return Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(answer.body())));
        }
    }

    private static MachineSettingsRecord settings(UnixSocketHttpClient client, String auth) throws Exception {
        return MachineSettingsRecord.fromJson(new String(
                client.send(HttpRequest.get(SETTINGS).withHeader(AUTHORIZATION, auth)).body(),
                StandardCharsets.UTF_8));
    }
}
