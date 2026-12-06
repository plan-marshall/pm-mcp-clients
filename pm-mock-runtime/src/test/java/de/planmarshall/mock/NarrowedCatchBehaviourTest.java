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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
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
 * Holds the arms whose catch was narrowed by PLAN-237 but whose outcome must not change: a body
 * the JSON parser refuses still falls back to the same default, and the JSON-RPC endpoint still
 * answers its catalogued parse error. Each case passes on the unchanged tree as well, which is the
 * evidence that narrowing the catch kept the behaviour.
 */
@DisplayName("narrowed catch behaviour")
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@EnableGeneratorController
class NarrowedCatchBehaviourTest {

    /** A body that is never valid JSON: an object with an unquoted member name. */
    private static String malformedObject() {
        return "{ " + Generators.letterStrings(2, 12).next() + " }";
    }

    @Test
    @DisplayName("a malformed /mcp body answers the JSON-RPC parse error")
    void mcpMalformedBodyAnswersParseError() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var response = client.send(HttpRequest.json("POST", "/mcp", malformedObject())
                    .withHeader("Authorization", "Bearer " + runtime.token())
                    .withHeader("Mcp-Method", "initialize"));

            assertEquals(200, response.status());
            var frame = JsonTree.asObject(JsonTree.parse(response.bodyText()));
            var error = JsonTree.object(frame, "error");
            assertNotNull(error, "the parse failure is answered as a JSON-RPC error");
            assertEquals(-32700, JsonTree.integer(error, "code"));
            assertEquals("parse_error", JsonTree.string(error, "message"));
        }
    }

    @Test
    @DisplayName("a malformed enrol body is refused for the missing checkout path")
    void enrolMalformedBodyIsRefused() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var response = client.send(HttpRequest.json("POST", "/api/v1/enrol", malformedObject())
                    .withHeader("Authorization", "Bearer " + runtime.token()));

            assertEquals(400, response.status());
            var body = JsonTree.asObject(JsonTree.parse(response.bodyText()));
            assertEquals("invalid_arguments", JsonTree.string(body, "error"));
        }
    }

    @Test
    @DisplayName("a broadcast with a malformed instant and scope keeps the event and its fallbacks")
    void broadcastWithMalformedEnvelopeFallbacks() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.STATUS_ONLY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var event = "test." + Generators.letterStrings(2, 10).next();
            var marker = Generators.letterStrings(4, 10).next();
            var data = Map.of(
                    "at", Generators.letterStrings(2, 10).next(),
                    "scope", Map.of("kind", "x-" + Generators.letterStrings(2, 10).next()),
                    "marker", marker);
            var body = JsonTree.write(Map.of("event", event, "data", data));

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());

                var response = client.send(HttpRequest.json("POST", "/mock/broadcast", body)
                        .withHeader("Authorization", auth));
                assertEquals(200, response.status());
                var echoed = JsonTree.asObject(JsonTree.parse(response.bodyText()));
                assertEquals("broadcasted", JsonTree.string(echoed, "status"));

                var frame = exchange.events().next();
                assertNotNull(frame, "the broadcast reaches the runtime-wide stream");
                assertEquals(event, frame.event());
                var envelope = JsonTree.asObject(JsonTree.parse(frame.data()));
                assertNotNull(Instant.parse(JsonTree.string(envelope, "at")),
                        "a malformed at falls back to a valid instant");
                assertEquals("runtime", JsonTree.string(JsonTree.object(envelope, "scope"), "kind"),
                        "a malformed scope falls back to the runtime scope");
                assertEquals(marker, JsonTree.string(envelope, "marker"), "a payload member is preserved");
            }
        }
    }

    @Test
    @DisplayName("a malformed upgrade body keeps the default target version")
    void upgradeMalformedBodyKeepsDefault() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.SYSTEM)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var response = client.send(HttpRequest.post("/api/v1/operator/runtime/upgrade")
                    .withHeader("Authorization", "Bearer " + runtime.token())
                    .withBody(malformedObject()));

            assertEquals(200, response.status());
            var body = JsonTree.asObject(JsonTree.parse(response.bodyText()));
            assertEquals("upgrading", JsonTree.string(body, "status"));
            assertNotNull(JsonTree.string(body, "version"), "a refused body keeps the runtime's own version");
        }
    }
}
