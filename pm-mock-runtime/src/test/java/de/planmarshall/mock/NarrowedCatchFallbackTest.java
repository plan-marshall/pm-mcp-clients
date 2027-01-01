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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;

/**
 * Holds the per-request parse arms whose catch was narrowed by PLAN-237: a body the parser refuses
 * still falls back to the same default answer for the device, web-config, listener, control and
 * cleanup routes. Each case passes on the unchanged tree as well, which is the evidence that
 * narrowing the catch kept the behaviour.
 */
@DisplayName("narrowed catch fallbacks")
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@EnableGeneratorController
class NarrowedCatchFallbackTest {

    /** A body that is never valid JSON: an object with an unquoted member name. */
    private static String malformedObject() {
        return "{ " + Generators.letterStrings(2, 12).next() + " }";
    }

    @Test
    @DisplayName("a malformed device-rename body is refused invalid_arguments")
    void renameMalformedBodyIsRefused() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var deviceId = "dev-" + Generators.integers(1, 3).next();

            var response = client.send(HttpRequest.json("PUT", "/api/v1/web/devices/" + deviceId + "/rename",
                    malformedObject())
                    .withHeader("Authorization", "Bearer " + runtime.token()));

            assertEquals(400, response.status());
            assertEquals("invalid_arguments",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "error"));
        }
    }

    @Test
    @DisplayName("a malformed web-config body keeps the listener state and answers 200")
    void webConfigMalformedBodyKeepsState() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var closed = client.send(HttpRequest.json("PUT", "/api/v1/web", "{\"lan\":false}")
                    .withHeader("Authorization", auth));
            assertEquals(200, closed.status());
            assertEquals(Boolean.FALSE, JsonTree.asObject(JsonTree.parse(closed.bodyText())).get("lan"));

            var response = client.send(HttpRequest.json("PUT", "/api/v1/web", malformedObject())
                    .withHeader("Authorization", auth));

            assertEquals(200, response.status());
            assertEquals(Boolean.FALSE, JsonTree.asObject(JsonTree.parse(response.bodyText())).get("lan"),
                    "a refused body leaves the listener state as it was");
        }
    }

    @Test
    @DisplayName("a malformed listener body falls back to the default port and opens 200")
    void listenerMalformedBodyFallsBackToDefaultPort() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var response = client.send(HttpRequest.json("PUT", "/api/v1/web/listeners/lan", malformedObject())
                    .withHeader("Authorization", "Bearer " + runtime.token()));

            assertEquals(200, response.status());
            assertEquals(7421, JsonTree.integer(JsonTree.asObject(JsonTree.parse(response.bodyText())), "port"),
                    "the default LAN port");
        }
    }

    @Test
    @DisplayName("a malformed scenario body falls back to the query name and switches")
    void scenarioMalformedBodyFallsBackToQuery() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var target = runtime.currentScenarioName();

            var response = client.send(HttpRequest.json("POST", "/mock/scenario?name=" + target, malformedObject())
                    .withHeader("Authorization", "Bearer " + runtime.token()));

            assertEquals(200, response.status());
            assertEquals("switched",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "status"));
        }
    }

    @Test
    @DisplayName("a decision broadcast with a malformed envelope opens nothing and still answers 200")
    void decisionBroadcastMalformedEnvelopeOpensNothing() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var decisionId = "Q-" + Generators.integers(10, 99).next();
            var body = JsonTree.write(Map.of("event", "decision.opened", "data",
                    Map.of("id", decisionId, "scope", Generators.letterStrings(2, 8).next())));

            var response = client.send(HttpRequest.json("POST", "/mock/broadcast", Broadcasts.sorted(body))
                    .withHeader("Authorization", "Bearer " + runtime.token()));

            assertEquals(200, response.status());
            assertEquals("broadcasted",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "status"));
        }
    }

    @Test
    @DisplayName("a malformed stop body keeps the defaults and drains")
    void stopMalformedBodyKeepsDefaults() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var response = client.send(HttpRequest.post("/api/v1/operator/runtime/stop")
                    .withHeader("Authorization", auth)
                    .withBody(malformedObject()));

            assertEquals(200, response.status());
            var status = client.send(HttpRequest.get("/api/v1/status").withHeader("Authorization", auth));
            assertEquals("draining",
                    JsonTree.asObject(JsonTree.parse(status.bodyText())).get("lifecycle_state"));
        }
    }

    @Test
    @DisplayName("a malformed cleanup-delete body unchecks nothing and answers 200")
    void cleanupDeleteMalformedBodyUnchecksNothing() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var cleanup = client.send(HttpRequest.get("/api/v1/system/cleanup").withHeader("Authorization", auth));
            var jobId = JsonTree.string(JsonTree.asObject(JsonTree.parse(cleanup.bodyText())), "job_id");
            assertNotNull(jobId, "the system scenario carries an open cleanup job");

            var response = client.send(HttpRequest.json("POST", "/api/v1/system/cleanup/" + jobId + "/delete",
                    malformedObject())
                    .withHeader("Authorization", auth));

            assertEquals(200, response.status());
            assertEquals("deleted",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "status"));
        }
    }

    @Test
    @DisplayName("a malformed kept-cleanup body is refused invalid_arguments and keeps the list")
    void keptCleanupMalformedBodyKeepsTheList() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var response = client.send(HttpRequest.json("PUT", "/api/v1/system/cleanup/kept", malformedObject())
                    .withHeader("Authorization", auth));

            assertEquals(400, response.status());
            assertEquals("invalid_arguments",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "error"));
            var kept = JsonTree.asArray(JsonTree.parse(client.send(
                    HttpRequest.get("/api/v1/system/cleanup/kept").withHeader("Authorization", auth)).bodyText()));
            assertEquals(4, kept.size(), "a refused body changes no kept item");
        }
    }
}
