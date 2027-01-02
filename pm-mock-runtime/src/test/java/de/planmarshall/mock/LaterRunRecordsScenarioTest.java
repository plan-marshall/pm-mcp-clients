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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
