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

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;


import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.ConsentRecord;
import de.planmarshall.api.onboarding.MachineSettingsRecord;

/** What the mock records of an answer to the setup, and what it serves of it afterwards. */
@DisplayName("The answers of the setup")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class SetupAnswersScenarioTest {

    private static final String STEP = "/api/v1/onboarding/step";
    private static final String ROLES = "roles.review";

    private MockRuntime runtime;
    private UnixSocketHttpClient client;

    @BeforeEach
    void startTheRuntime() throws Exception {
        runtime = MockRuntime.start(StandardScenarios.ONBOARDING);
        client = new UnixSocketHttpClient(runtime.socketPath());
    }

    @AfterEach
    void stopTheRuntime() {
        runtime.close();
    }

    private HttpResponse send(String method, String path, Map<String, Object> body) throws Exception {
        var request = "GET".equals(method) ? HttpRequest.get(path) : HttpRequest.json(method, path, JsonTree.write(body));
        return client.send(request.withHeader("Authorization", "Bearer " + runtime.token()));
    }

    private static Map<String, Object> read(HttpResponse response) throws Exception {
        assertEquals(200, response.status(), () -> new String(response.body(), StandardCharsets.UTF_8));
        return Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(new String(response.body(), StandardCharsets.UTF_8))));
    }

    private static Map<String, Object> role(Map<String, Object> state, String name) {
        return Objects.requireNonNull(JsonTree.asArray(state.get("roles"))).stream().map(JsonTree::asObject)
                .filter(Objects::nonNull).filter(row -> name.equals(row.get("role"))).findFirst().orElseThrow();
    }

    private Map<String, Object> step(Map<String, Object> body) throws Exception {
        return read(send("POST", STEP, body));
    }

    @Test
    @DisplayName("an accepted departure stands in the overview the next time it is opened")
    void shouldServeTheDecidedRoles() throws Exception {
        runtime.goToState("roles.consent@later");
        var proposed = step(Map.of("link", "yes"));

        step(Map.of("link", "set", "departures", List.of(Map.of("role", "outline", "decision", "accept"))));
        var opened = step(Map.of("link", "reconfigure:roles"));

        var outline = role(opened, "outline");
        assertAll(
                () -> assertTrue(role(proposed, "outline").containsKey("departure"), proposed.toString()),
                () -> assertEquals("accepted", outline.get("origin")),
                () -> assertEquals("sonnet-5.5", outline.get("model_id")),
                () -> assertFalse(outline.containsKey("departure"), outline.toString()));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({"outline, accept", "qgate, later"})
    @DisplayName("a decision about no departure, or one that is neither accept nor reject, is refused and records nothing")
    void shouldRefuseAnImpossibleDecision(String role, String decision) throws Exception {
        runtime.goToState(ROLES);

        var refused = send("POST", STEP, Map.of("link", "accept",
                "departures", List.of(Map.of("role", role, "decision", decision))));

        assertEquals(400, refused.status());
        assertTrue(role(read(send("GET", "/api/v1/onboarding/state", Map.of())), "qgate").containsKey("departure"),
                "the departure still waits");
    }

    @Test
    @DisplayName("each consent of the models step is remembered for its own kind")
    void shouldRememberEachConsentForItself() throws Exception {
        runtime.goToState("catalogue.consent");

        send("POST", STEP, Map.of("link", "yes", "remember", List.of("model_advice")));

        var kinds = MachineSettingsRecord.fromJson(new String(send("GET", "/api/v1/machine/settings", Map.of()).body(),
                StandardCharsets.UTF_8)).consents().stream().map(ConsentRecord::kind).toList();
        assertAll(
                () -> assertTrue(kinds.contains("model_advice"), kinds.toString()),
                () -> assertFalse(kinds.contains("probe_harness_models"), kinds.toString()));
    }

    @Test
    @DisplayName("the check of one credential reports the provider that uses it, with its checks")
    void shouldReportTheCheckedProvider() throws Exception {
        runtime.goToState("settings.choose");
        step(Map.of("link", "verify_providers", "key", "sonar"));

        var providers = Objects.requireNonNull(JsonTree.asArray(step(Map.of("link", "yes")).get("providers")));
        var provider = Objects.requireNonNull(JsonTree.asObject(providers.getFirst()));
        assertAll(
                () -> assertEquals(1, providers.size(), providers.toString()),
                () -> assertEquals("sonar", provider.get("provider")),
                () -> assertTrue(provider.get("checks") instanceof List<?> checks && !checks.isEmpty(), provider.toString()));
    }

    @ParameterizedTest(name = "{0} opens {1}")
    @CsvSource({
            "reconcile, setup.seed-build-map, 5", "aspect:operator_values, project.operator, 4",
            "aspect:team_settings, setup.project-settings, 5", "aspect:providers, setup.select-providers, 7",
            "aspect:finalize, setup.configure-finalize, 7", "aspect:qualification, setup.qualify-consent, 8",
            "aspect:architecture, setup.discover-modules, 6"})
    @DisplayName("a project that is set up opens the state of the link, and its answer leads back")
    void shouldOpenTheStateOfALink(String link, String state, int step) throws Exception {
        runtime.switchScenario(StandardScenarios.PROJECTS_AND_START);
        var path = "/api/v1/projects/pm-mcp-core/setup";

        var opened = read(send("POST", path, Map.of("link", link)));
        var links = Objects.requireNonNullElse(JsonTree.asObject(opened.get("links")), Map.<String, Object>of());

        assertAll(
                () -> assertEquals(state, opened.get("state")),
                () -> assertEquals(step, JsonTree.integer(opened, "step")));
        if (!links.isEmpty()) {
            assertEquals("project.completed", read(send("POST", path, Map.of("link", links.keySet().iterator().next()))).get("state"));
        }
    }

    @Test
    @DisplayName("a link the project's state does not offer changes nothing")
    void shouldStayWhereALinkIsNotOffered() throws Exception {
        runtime.switchScenario(StandardScenarios.PROJECTS_AND_START);

        var answered = read(send("POST", "/api/v1/projects/pm-mcp-core/setup",
                Map.of("link", Generators.letterStrings(5, 12).next())));

        assertEquals("project.completed", answered.get("state"));
    }

    @Test
    @DisplayName("a renamed project is ready under its new name")
    void shouldNameTheRenamedProject() throws Exception {
        runtime.switchScenario(StandardScenarios.PROJECTS_AND_START);
        var name = Generators.letterStrings(5, 12).next();

        var renamed = read(send("POST", "/api/v1/projects/pm-mcp-core/setup", Map.of("link", "rename", "name", name)));

        var detail = read(send("GET", "/api/v1/projects/pm-mcp-core", Map.of()));
        assertAll(
                () -> assertEquals(name + " is ready", renamed.get("summary")),
                () -> assertEquals(name, detail.get("display_name")));
    }

    @Test
    @DisplayName("a renamed project has its new name where the scenario serves it from a fixture")
    void shouldNameTheRenamedProjectOfAFixture() throws Exception {
        runtime.switchScenario(StandardScenarios.FULLY_ONBOARDED);
        var name = Generators.letterStrings(5, 12).next();

        read(send("POST", "/api/v1/projects/pm-mcp-core/setup", Map.of("link", "rename", "name", name)));

        var detail = read(send("GET", "/api/v1/projects/pm-mcp-core", Map.of()));
        var listed = new String(send("GET", "/api/v1/projects", Map.of()).body(), StandardCharsets.UTF_8);
        var found = new String(send("GET", "/api/v1/find?q=" + name, Map.of()).body(), StandardCharsets.UTF_8);
        assertAll(
                () -> assertEquals(name, detail.get("display_name")),
                () -> assertTrue(found.contains("\"" + name + "\""), found),
                () -> assertTrue(listed.contains("\"display_name\":\"" + name + "\""), listed),
                () -> assertFalse(listed.contains("\"display_name\":\"pm-mcp-core\""), listed));
    }

    @Test
    @DisplayName("the address of the link itself refuses an impossible decision as the step route does")
    void shouldRefuseAnImpossibleDecisionAtTheLink() throws Exception {
        runtime.goToState(ROLES);

        var refused = send("POST", "/api/v1/onboarding/roles/validate",
                Map.of("departures", List.of(Map.of("role", "qgate", "decision", Generators.letterStrings(7, 12).next()))));

        assertEquals(400, refused.status());
        assertTrue(role(read(send("GET", "/api/v1/onboarding/state", Map.of())), "qgate").containsKey("departure"),
                "the departure still waits");
    }

    @Test
    @DisplayName("a check that follows the choice of the providers reports those, each in its recorded variant")
    void shouldCheckTheChosenProviders() throws Exception {
        runtime.goToState("providers.select@later");

        var checked = step(Map.of("link", "set", "verify", "true",
                "providers", List.of(Map.of("provider", "github", "variant", "native"), Map.of("provider", "sonar", "variant", "native"))));

        var providers = Objects.requireNonNull(JsonTree.asArray(checked.get("providers")));
        var github = Objects.requireNonNull(JsonTree.asObject(providers.getFirst()));
        assertAll(
                () -> assertEquals("providers.verified", checked.get("state")),
                () -> assertEquals(2, providers.size(), providers.toString()),
                () -> assertTrue(String.valueOf(providers.getLast()).contains("checks"), "SonarCloud keeps its checks: " + providers),
                () -> assertEquals("github", github.get("provider")),
                () -> assertEquals("native", github.get("variant")),
                () -> assertFalse(github.containsKey("checks"), "the checks are those of the variant gh: " + github));
    }
}
