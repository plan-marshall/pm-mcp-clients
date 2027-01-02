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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


import org.jspecify.annotations.Nullable;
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
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.StateDefinition;

/**
 * The configuration routes the transport table keeps ({@code GET /api/v1/config}, {@code PUT} and
 * {@code DELETE /api/v1/config/{level}/{key}}): the operator's {@code config show|set|unset} read and
 * write them, so the mock serves them beside the machine settings.
 */
@EnableGeneratorController
@DisplayName("the configuration routes of the mock runtime")
@EnabledOnOs({OS.MAC, OS.LINUX})
class ConfigRoutesTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String ORIGIN = "origin";
    private static final String VALUE = "value";

    @Test
    @DisplayName("GET /api/v1/config serves the machine's values with their origin")
    void listsTheMachineValues() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var values = values(runtime);

            assertAll(
                    () -> assertTrue(values.containsKey("language.interface"), values.toString()),
                    () -> assertEquals("machine", values.get("language.interface").get(ORIGIN),
                            values.toString()),
                    () -> assertEquals("en", values.get("language.interface").get(VALUE),
                            values.toString()),
                    () -> assertTrue(values.containsKey("sources.documents_mode"), values.toString()));
        }
    }

    @Test
    @DisplayName("a credential PUT refreshes the entry a GET serves")
    void aCredentialPutRefreshesTheEntry() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var read = client(runtime).send(authorized(HttpRequest.get("/api/v1/credentials/github"), runtime));
            client(runtime).send(authorized(HttpRequest.json("PUT", "/api/v1/credentials/github",
                    "{\"mode\":\"rotate\",\"secret\":\"s3cret\",\"kind\":\"classic\"}"), runtime));
            var rotated = client(runtime).send(authorized(HttpRequest.get("/api/v1/credentials/github"), runtime));
            var unknown = client(runtime).send(authorized(HttpRequest.get("/api/v1/credentials/nope"), runtime));

            assertAll(
                    () -> assertEquals(200, read.status(), read.bodyText()),
                    () -> assertTrue(read.bodyText().contains("\"status\":\"present\""), read.bodyText()),
                    () -> assertTrue(rotated.bodyText().contains("\"kind\":\"classic\""), rotated.bodyText()),
                    () -> assertTrue(rotated.bodyText().contains("\"expired\":false"), rotated.bodyText()),
                    () -> assertEquals(404, unknown.status(), unknown.bodyText()));
        }
    }

    @Test
    @DisplayName("PUT /api/v1/config/{level}/{key} records a value that GET serves back")
    void putRecordsAValue() throws Exception {
        var value = Generators.letterStrings(2, 6).next();
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var written = client(runtime).send(authorized(HttpRequest.json("PUT",
                    "/api/v1/config/machine/custom.timeout", "{\"value\":\"" + value + "\"}"), runtime));
            var values = values(runtime);

            assertAll(
                    () -> assertEquals(200, written.status(), written.bodyText()),
                    () -> assertEquals(value, values.get("custom.timeout").get(VALUE), values.toString()),
                    () -> assertEquals("machine", values.get("custom.timeout").get(ORIGIN),
                            values.toString()));
        }
    }

    @Test
    @DisplayName("a value of a nearer level overrides the machine's and names it")
    void nearerLevelOverridesTheMachine() throws Exception {
        var nearer = Generators.letterStrings(2, 6).next();
        var machine = Generators.letterStrings(2, 6).next();
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var written = client(runtime).send(authorized(HttpRequest.json("PUT",
                    "/api/v1/config/project/custom.label", "{\"value\":\"" + nearer + "\"}"), runtime));
            client(runtime).send(authorized(HttpRequest.json("PUT",
                    "/api/v1/config/machine/custom.label", "{\"value\":\"" + machine + "\"}"), runtime));

            var value = values(runtime).get("custom.label");
            assertAll(
                    () -> assertEquals(200, written.status(), written.bodyText()),
                    () -> assertEquals(nearer, value.get(VALUE), value.toString()),
                    () -> assertEquals("project", value.get(ORIGIN), value.toString()),
                    () -> assertEquals("machine", value.get("overrides"), value.toString()));
        }
    }

    @Test
    @DisplayName("PUT refuses a key an aspect owns with 409 aspect_owned")
    void putRefusesAnAspectOwnedKey() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var refused = client(runtime).send(authorized(HttpRequest.json("PUT",
                    "/api/v1/config/machine/language.interface", "{\"value\":\"de\"}"), runtime));

            assertEquals(409, refused.status(), refused.bodyText());
            assertEquals("aspect_owned", JsonTree.string(JsonTree.asObject(JsonTree.parse(refused.bodyText())),
                    "error"));
        }
    }

    @Test
    @DisplayName("DELETE removes the value of one level and refuses an unknown key")
    void deleteRemovesOneLevel() throws Exception {
        var value = Generators.letterStrings(2, 6).next();
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            client(runtime).send(authorized(HttpRequest.json("PUT",
                    "/api/v1/config/machine/custom.flag", "{\"value\":\"" + value + "\"}"), runtime));
            var deleted = client(runtime).send(authorized(HttpRequest.json("DELETE",
                    "/api/v1/config/machine/custom.flag", "{\"revision\":1}"), runtime));
            var unknown = client(runtime).send(authorized(HttpRequest.json("DELETE",
                    "/api/v1/config/machine/custom.flag", "{\"revision\":1}"), runtime));

            assertAll(
                    () -> assertEquals(204, deleted.status(), deleted.bodyText()),
                    () -> assertEquals(404, unknown.status(), unknown.bodyText()));
        }
    }

    @Test
    @DisplayName("the machine settings offer the later run of every aspect")
    void settingsOfferTheLaterRuns() {
        var scenario = ScenarioLoader.load(StandardScenarios.ONBOARDING);
        var settings = scenario.state("settings.choose");

        assertNotNull(settings, "settings.choose");
        assertAll(
                () -> assertTrue(settings.links().containsKey("reconfigure:language"),
                        settings.links().keySet().toString()),
                () -> assertTrue(settings.links().containsKey("reconfigure:plan-defaults"),
                        settings.links().keySet().toString()));
    }

    @Test
    @DisplayName("a later run of one aspect starts at its own state and returns to the settings")
    void laterRunReturnsToTheSettings() {
        var scenario = ScenarioLoader.load(StandardScenarios.ONBOARDING);
        var settings = scenario.state("settings.choose");
        assertNotNull(settings, "settings.choose");

        var aspects = List.of(
                "language", "harnesses", "models", "roles", "credentials", "providers", "plan-defaults");
        for (var aspect : aspects) {
            var link = settings.links().get("reconfigure:" + aspect);
            assertNotNull(link, aspect);
            var start = scenario.state(link.next());
            assertNotNull(start, link.next());
            var submit = start;
            if (submit.links().get("set") == null) {
                // a later run may ask its consent first; its submit link is one state further on
                var consent = start.links().get("yes");
                assertNotNull(consent, link.next());
                submit = scenario.state(consent.next());
                assertNotNull(submit, consent.next());
            }
            var back = submit.links().get("set");
            assertNotNull(back, link.next());
            var next = back.next();
            for (int step = 0; step < 8 && !"settings.choose".equals(next); step++) {
                var state = scenario.state(next);
                assertNotNull(state, next);
                var auto = state.auto();
                String onward = auto == null ? null : auto.next();
                for (var entry : state.links().entrySet()) {
                    if (!"back".equals(entry.getKey()) && !"step_out".equals(entry.getKey())) {
                        onward = entry.getValue().next();
                        break;
                    }
                }
                assertNotNull(onward, next);
                next = onward;
            }
            assertEquals("settings.choose", next, link.next());
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("the machine settings open the roles at the steward's consent, and that run returns to them")
    void settingsOpenTheRolesAtTheStewardsConsent(String name) {
        var scenario = ScenarioLoader.load(name);
        var settings = scenario.state("settings.choose");
        assertNotNull(settings, "settings.choose");

        var steward = settings.links().get("reconfigure:steward");
        assertNotNull(steward, settings.links().keySet().toString());
        var offered = JsonTree.asArray(JsonTree.asObject(settings.representation()).get("links")).stream()
                .map(JsonTree::asObject)
                .map(link -> JsonTree.string(link, "id"))
                .toList();
        var consent = scenario.state(steward.next());
        assertNotNull(consent, steward.next());
        var facts = JsonTree.asObject(JsonTree.asObject(consent.representation()).get("facts"));
        var roles = scenario.state("roles.review@later");
        assertNotNull(roles, "roles.review");
        var proposed = scenario.state("roles.review@later-proposed");
        assertNotNull(proposed, "roles.review");

        assertAll(
                () -> assertTrue(offered.contains("reconfigure:steward"), offered.toString()),
                () -> assertEquals("roles.consent@later", steward.next()),
                () -> assertEquals("model_advice", JsonTree.string(facts, "kind")),
                () -> assertEquals("steward", JsonTree.string(facts, "role")),
                () -> assertEquals(Set.of("yes", "yes_remember", "no", "step_out"),
                        consent.links().keySet()),
                () -> assertEquals("roles.review@later-proposed", consent.links().get("yes").next()),
                () -> assertEquals("roles.review@later-proposed", consent.links().get("yes_remember").next()),
                () -> assertEquals("roles.review@later", consent.links().get("no").next()),
                () -> assertEquals("settings.choose", consent.links().get("step_out").next()),
                () -> assertEquals("settings.choose", roles.links().get("step_out").next()),
                () -> assertEquals("settings.choose", roles.links().get("set").next()),
                // The proposal is answered or left: dictation stays with the recorded roles.
                () -> assertEquals(Set.of("step_out", "set"), proposed.links().keySet()),
                () -> assertEquals("settings.choose", proposed.links().get("step_out").next()),
                () -> assertEquals("settings.choose", proposed.links().get("set").next()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("allowing the steward leads to roles that depart from the recorded ones, Not now to the recorded ones")
    void allowingTheStewardChangesWhatTheRolesPropose(String name) {
        var scenario = ScenarioLoader.load(name);
        var recorded = roleRows(scenario.state("roles.review@later"));
        var proposed = roleRows(scenario.state("roles.review@later-proposed"));
        var departing = proposed.stream()
                .filter(row -> "steward".equals(JsonTree.string(row, "origin")))
                .toList();

        assertAll(
                () -> assertFalse(departing.isEmpty(), "no role of the proposal departs: " + proposed),
                () -> assertNotEquals(recorded, proposed),
                () -> departing.forEach(row -> {
                    var departure = JsonTree.asObject(row.get("departure"));
                    var standing = JsonTree.asObject(row.get("default"));
                    assertNotNull(departure, row.toString());
                    assertNotNull(standing, row.toString());
                    assertEquals(JsonTree.string(departure, "model_id"), JsonTree.string(row, "model_id"));
                    assertNotEquals(JsonTree.string(standing, "model_id"), JsonTree.string(departure, "model_id"));
                    assertFalse(recorded.contains(row), "the departure is what is recorded already: " + row);
                }));
    }

    /**
     * @param state a state of the roles
     * @return the rows of its roles, empty where it lists none
     */
    private static List<Map<String, Object>> roleRows(@Nullable StateDefinition state) {
        assertNotNull(state);
        var facts = JsonTree.asObject(JsonTree.asObject(state.representation()).get("facts"));
        var rows = JsonTree.asArray(facts.get("roles"));
        return rows == null ? List.of() : rows.stream().map(JsonTree::asObject).toList();
    }

    @Test
    @DisplayName("the steward's link of the settings is answered with the consent, and step out of the roles with the settings")
    void theStewardsLinkIsAnswered() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_SETTINGS)) {
            var consent = stepTo(runtime, "reconfigure:steward");
            var roles = stepTo(runtime, "no");
            var settings = stepTo(runtime, "step_out");
            var again = stepTo(runtime, "reconfigure:steward");
            var proposed = stepTo(runtime, "yes");
            var back = stepTo(runtime, "step_out");

            assertAll(
                    () -> assertEquals("roles.consent", consent),
                    () -> assertEquals("roles.review", roles),
                    () -> assertEquals("settings.choose", settings),
                    () -> assertEquals("roles.consent", again),
                    () -> assertEquals("roles.review", proposed),
                    () -> assertEquals("settings.choose", back));
        }
    }

    @Test
    @DisplayName("a machine at rest reaches the steward's consent by the settings, then the steward's link")
    void aMachineAtRestReachesTheSteward() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
            var settings = stepTo(runtime, "settings");
            var consent = stepTo(runtime, "reconfigure:steward");

            assertAll(
                    () -> assertEquals("settings.choose", settings),
                    () -> assertEquals("roles.consent", consent));
        }
    }

    /**
     * Takes one link of the machine's setup.
     *
     * @param runtime the mock runtime
     * @param link the link to take
     * @return the state the runtime answers with
     */
    private static String stepTo(MockRuntime runtime, String link) throws Exception {
        var response = client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                JsonTree.write("step_out".equals(link)
                        ? Map.of("link", link, "reason", Generators.nonBlankStrings().next())
                        : Map.of("link", link))), runtime));
        assertEquals(200, response.status(), response.bodyText());
        return JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "state");
    }

    @Test
    @DisplayName("a later run records the answer it submits and the read serves it")
    void aLaterRunRecordsItsAnswer() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_SETTINGS)) {
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"reconfigure:language\"}"), runtime));
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"set\",\"interface\":\"de\",\"model\":\"same\"}"), runtime));
            var language = values(runtime).get("language.interface");

            assertAll(
                    () -> assertEquals("de", language.get(VALUE), language.toString()),
                    () -> assertEquals("machine", language.get(ORIGIN), language.toString()));
        }
    }

    @Test
    @DisplayName("a later run of the store and of the plan defaults records what they submit")
    void aLaterRunRecordsTheStoreAndTheDefaults() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_SETTINGS)) {
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"reconfigure:plan-defaults\"}"), runtime));
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"set\",\"landing\":\"landing.files\"}"), runtime));
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"reconfigure:providers\"}"), runtime));
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"set\",\"verify\":\"true\"}"), runtime));
            // The check a run asks for ends in its result, which leads back to the settings.
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"done\"}"), runtime));
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"reconfigure:credentials\"}"), runtime));
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"set\",\"current\":\"file\"}"), runtime));
            var beforeTheMove = values(runtime).get("credentials.store").get(VALUE);
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"move\"}"), runtime));
            var values = values(runtime);

            assertAll(
                    () -> assertEquals("os", beforeTheMove, "nothing is recorded before the move is confirmed"),
                    () -> assertEquals("file", values.get("credentials.store").get(VALUE),
                            values.toString()),
                    () -> assertEquals("landing.files", values.get("plan_defaults.landing").get(VALUE),
                            values.toString()),
                    // The rows of the later run say which provider is ready, so its check is recorded.
                    () -> assertTrue(String.valueOf(values.get("providers.enabled").get(VALUE))
                            .contains("github (verified)"), values.toString()));
        }
    }

    @Test
    @DisplayName("a later run of the providers that asks for no check records none")
    void aLaterRunWithoutAVerifyRecordsNoCheck() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING_SETTINGS)) {
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"reconfigure:providers\"}"), runtime));
            client(runtime).send(authorized(HttpRequest.json("POST", "/api/v1/onboarding/step",
                    "{\"link\":\"set\",\"verify\":\"false\"}"), runtime));
            var providers = values(runtime).get("providers.enabled");

            assertAll(
                    () -> assertTrue(String.valueOf(providers.get(VALUE)).contains("github"),
                            providers.toString()),
                    () -> assertFalse(String.valueOf(providers.get(VALUE)).contains("verified"),
                            providers.toString()));
        }
    }

    private static Map<String, Map<String, Object>> values(MockRuntime runtime) throws Exception {
        var response = client(runtime).send(authorized(HttpRequest.get("/api/v1/config"), runtime));
        assertEquals(200, response.status(), response.bodyText());
        var values = new LinkedHashMap<String, Map<String, Object>>();
        var elements = JsonTree.asArray(JsonTree.parse(response.bodyText()));
        assertNotNull(elements, response.bodyText());
        for (var element : elements) {
            var map = JsonTree.asObject(element);
            assertNotNull(map, response.bodyText());
            values.put(JsonTree.string(map, "key"), map);
        }
        return values;
    }

    private static HttpRequest authorized(HttpRequest request, MockRuntime runtime) {
        return request.withHeader(AUTHORIZATION, "Bearer " + runtime.token());
    }

    private static UnixSocketHttpClient client(MockRuntime runtime) {
        return new UnixSocketHttpClient(runtime.socketPath());
    }
}
