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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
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

    private static MachineSettingsRecord settings(UnixSocketHttpClient client, String auth) throws Exception {
        return MachineSettingsRecord.fromJson(new String(
                client.send(HttpRequest.get(SETTINGS).withHeader(AUTHORIZATION, auth)).body(),
                StandardCharsets.UTF_8));
    }
}
