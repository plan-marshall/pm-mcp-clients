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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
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

/**
 * The withdrawal of one remembered consent ({@code DELETE /api/v1/machine/consents/{consent_id}}):
 * the mock names every record by an id of its own, and a withdrawal takes the one record its id
 * names, never every record of the kind.
 */
@DisplayName("The mock withdraws one remembered consent by its id")
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@EnableGeneratorController
class ConsentWithdrawalRouteTest {

    private static final String SETTINGS = "/api/v1/machine/settings";
    private static final String CONSENTS = "/api/v1/machine/consents/";
    private static final String KIND = "inspect_checkout";
    private static final String CHECK_UPDATES = "check_updates";
    private static final String CONSENT_ID = "consent_id";
    private static final String PROJECT = "project";

    /** The scenario with one kind remembered for two projects, and the calls a test makes on it. */
    private static final class Machine implements AutoCloseable {

        private final MockRuntime runtime;
        private final UnixSocketHttpClient client;
        private final String auth;

        Machine() throws IOException {
            runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED);
            client = new UnixSocketHttpClient(runtime.socketPath());
            auth = "Bearer " + runtime.token();
        }

        HttpResponse send(HttpRequest request) throws IOException {
            return client.send(request.withHeader("Authorization", auth));
        }

        Map<String, Object> settings() throws IOException {
            return Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(send(HttpRequest.get(SETTINGS)).bodyText())));
        }

        List<Map<String, Object>> consents() throws IOException {
            var listed = Objects.requireNonNull(JsonTree.asArray(settings().get("consents")));
            return listed.stream().map(JsonTree::asObject).map(Objects::requireNonNull).toList();
        }

        List<Map<String, Object>> ofTheKind() throws IOException {
            return consents().stream().filter(consent -> KIND.equals(consent.get("kind"))).toList();
        }

        HttpResponse withdraw(Object consentId) throws IOException {
            return send(HttpRequest.delete(CONSENTS + consentId));
        }

        @Override
        public void close() {
            runtime.close();
        }
    }

    @Test
    @DisplayName("every remembered consent carries an id of its own")
    void everyRecordHasItsOwnId() throws Exception {
        try (var machine = new Machine()) {
            var consents = machine.consents();

            var ids = new HashSet<>();
            consents.forEach(consent -> ids.add(consent.get(CONSENT_ID)));
            assertAll(
                    () -> assertTrue(consents.size() >= 4, consents.toString()),
                    () -> assertFalse(ids.contains(null), "a record without an id: " + consents),
                    () -> assertEquals(consents.size(), ids.size(), "two records share an id: " + consents));
        }
    }

    @Test
    @DisplayName("withdrawing the consent of one project leaves the same kind of the other project")
    void withdrawsOneProjectOnly() throws Exception {
        try (var machine = new Machine()) {
            var before = machine.ofTheKind();
            assertEquals(List.of("pm-mcp-clients", "pm-mcp-core"),
                    before.stream().map(consent -> consent.get(PROJECT)).toList(), "the scenario's two records");
            var revision = JsonTree.integer(machine.settings(), "revision");

            var response = machine.withdraw(before.getFirst().get(CONSENT_ID));

            var after = machine.ofTheKind();
            assertAll(
                    () -> assertEquals(200, response.status(), response.bodyText()),
                    () -> assertEquals(1, after.size(), after.toString()),
                    () -> assertEquals("pm-mcp-core", after.getFirst().get(PROJECT)),
                    () -> assertEquals(before.getLast().get(CONSENT_ID), after.getFirst().get(CONSENT_ID)),
                    () -> assertEquals(Objects.requireNonNull(revision) + 1,
                            JsonTree.integer(machine.settings(), "revision"), "a withdrawal moves the revision"));
        }
    }

    @Test
    @DisplayName("an id no record carries is refused target_not_found, and every consent stays")
    void refusesAnUnknownId() throws Exception {
        try (var machine = new Machine()) {
            var before = machine.consents();
            var unknown = "none-" + Generators.letterStrings(6, 10).next();

            var response = machine.withdraw(unknown);

            var body = JsonTree.asObject(JsonTree.parse(response.bodyText()));
            assertAll(
                    () -> assertEquals(404, response.status(), response.bodyText()),
                    () -> assertNotNull(body, response.bodyText()),
                    () -> assertEquals("target_not_found", Objects.requireNonNull(body).get("error")),
                    () -> assertEquals(before, machine.consents()));
        }
    }

    @Test
    @DisplayName("the setting that grants check_updates remembers it with an id of its own, and the consents of projects stay")
    void theGrantIsRemembered() throws Exception {
        try (var machine = new Machine()) {
            var before = machine.consents();
            var revision = JsonTree.integer(machine.settings(), "revision");

            var response = machine.send(HttpRequest.json("PUT", SETTINGS,
                    "{\"key\":\"consent:" + CHECK_UPDATES + "\",\"value\":\"true\",\"revision\":" + revision + "}"));

            var granted = machine.consents().stream()
                    .filter(consent -> CHECK_UPDATES.equals(consent.get("kind"))).toList();
            assertAll(
                    () -> assertEquals(200, response.status(), response.bodyText()),
                    () -> assertEquals(1, granted.size(), "the consent is remembered once: " + granted),
                    () -> assertNotNull(granted.getFirst().get(CONSENT_ID), granted.toString()),
                    () -> assertEquals("terminal", granted.getFirst().get("channel"),
                            "the channel a consent names, not the client's name on an event"),
                    () -> assertFalse(before.stream().anyMatch(
                                    consent -> Objects.equals(consent.get(CONSENT_ID), granted.getFirst().get(CONSENT_ID))),
                            "the id is the new record's own"),
                    () -> assertEquals(2, machine.ofTheKind().size(), "the consents of the projects stay"));
        }
    }

    @ParameterizedTest(name = "consent:{0} = {1}")
    @CsvSource({
            "verify_harness_profile,true",
            "auto_run,true",
            "install_release,true",
            "transcribe_browser,true",
            "inspect_checkout,true",
            "fetch_icons,true",
            "check_updates,false",
            "check_updates,TRUE"})
    @DisplayName("no other kind is granted by a setting, and check_updates by no other value: the change is taken and remembers nothing")
    void onlyCheckUpdatesIsGrantedBySetting(String kind, String value) throws Exception {
        try (var machine = new Machine()) {
            var before = machine.consents();
            var revision = JsonTree.integer(machine.settings(), "revision");

            var response = machine.send(HttpRequest.json("PUT", SETTINGS,
                    "{\"key\":\"consent:" + kind + "\",\"value\":\"" + value + "\",\"revision\":" + revision + "}"));

            assertAll(
                    () -> assertEquals(200, response.status(), response.bodyText()),
                    () -> assertEquals(before, machine.consents(), "nothing is remembered, nothing withdrawn"));
        }
    }

    @Test
    @DisplayName("a kind the contract does not know is granted by no setting")
    void anUnknownKindIsNotGranted() throws Exception {
        try (var machine = new Machine()) {
            var before = machine.consents();
            var revision = JsonTree.integer(machine.settings(), "revision");
            var unknown = "kind_of_" + Generators.letterStrings(4, 10).next();

            var response = machine.send(HttpRequest.json("PUT", SETTINGS,
                    "{\"key\":\"consent:" + unknown + "\",\"value\":\"true\",\"revision\":" + revision + "}"));

            assertAll(
                    () -> assertEquals(200, response.status(), response.bodyText()),
                    () -> assertEquals(before, machine.consents()));
        }
    }

    @Test
    @DisplayName("a setting written under the kind of a consent withdraws nothing: only the id does")
    void theKindIsNoWithdrawal() throws Exception {
        try (var machine = new Machine()) {
            var before = machine.consents();
            var revision = JsonTree.integer(machine.settings(), "revision");

            machine.send(HttpRequest.json("PUT", SETTINGS,
                    "{\"key\":\"consent:" + KIND + "\",\"revision\":" + revision + "}"));

            assertEquals(before, machine.consents(), "both projects keep their consent");
        }
    }
}
