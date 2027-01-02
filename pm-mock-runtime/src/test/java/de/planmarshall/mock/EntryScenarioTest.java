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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.entry.ConnectionStatus;
import de.planmarshall.api.entry.DeviceListResource;
import de.planmarshall.api.entry.DeviceRenamedEvent;
import de.planmarshall.api.entry.DeviceRevokedEvent;
import de.planmarshall.api.entry.ListenerChangedEvent;
import de.planmarshall.api.entry.ListenerKind;
import de.planmarshall.api.entry.ListenerResource;
import de.planmarshall.api.entry.ListenerState;
import de.planmarshall.api.entry.PairingRequest;
import de.planmarshall.api.entry.PairingResource;
import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.entry.RuntimeEntryResource;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.ScenarioRegistry;

@DisplayName("EntryScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class EntryScenarioTest {

    /** The code the mock generates first, written as a scenario writes a code: with the dash. */
    private static final String FIRST_GENERATED_CODE = "CKKK-KKKK";

    private String deviceSecret;
    private String runtimeToken;

    @BeforeEach
    void generateCredentials() {
        deviceSecret = Generators.letterStrings(8, 16).next();
        runtimeToken = Generators.letterStrings(8, 16).next();
    }

    @Test
    @DisplayName("loads the entry scenario and registers it among the standard scenarios")
    void shouldLoadEntryScenario() throws Exception {
        assertTrue(StandardScenarios.ALL.contains(StandardScenarios.ENTRY));

        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            assertEquals(StandardScenarios.ONBOARDING, runtime.currentScenarioName());
            assertEquals("entry.ready", runtime.currentStateName());
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("entryCases")
    @DisplayName("loads every entry case scenario and serves its runtime status")
    void shouldLoadEveryCaseScenario(String scenario) throws Exception {
        try (var runtime = MockRuntime.start(scenario)) {
            assertEquals(StandardScenarios.ONBOARDING, runtime.currentScenarioName());

            var client = new UnixSocketHttpClient(runtime.socketPath());
            var res = client.send(HttpRequest.get("/api/v1/status")
                    .withHeader("Authorization", "Bearer " + runtime.token()));
            assertEquals(200, res.status());
            var entry = RuntimeEntryResource.fromJson(new String(res.body(), StandardCharsets.UTF_8));
            assertNotNull(entry.onboarding());
            assertEquals(2, entry.listeners().size());
        }
    }

    @Test
    @DisplayName("serves the connection status with both listeners and the device count")
    void shouldServeConnectionStatus() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/status/connection").withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var status = ConnectionStatus.fromJson(new String(res.body(), StandardCharsets.UTF_8));
            assertTrue(status.loopbackOpen());
            assertEquals("http://127.0.0.1:7420", status.loopbackUrl());
            assertTrue(status.lanEnabled());
            assertNotNull(status.lanFingerprint());
            assertEquals(3, status.pairedDevicesCount());
            assertFalse(status.onboarded(), "the entry scenario shows a machine not onboarded yet");
        }
    }

    @Test
    @DisplayName("reports the onboarding progress and both listeners in the runtime status")
    void shouldReportOnboardingProgressAndListeners() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_ONBOARDING)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var res = client.send(HttpRequest.get("/api/v1/status")
                    .withHeader("Authorization", "Bearer " + runtime.token()));
            var entry = RuntimeEntryResource.fromJson(new String(res.body(), StandardCharsets.UTF_8));

            assertFalse(entry.onboarded());
            assertEquals("harness.choose", entry.onboarding().state());
            // The language, step 1, is done; the setup stopped in the harnesses, step 3 of 8.
            assertEquals(1, entry.onboarding().step());
            assertEquals(8, entry.onboarding().steps());
            assertEquals("mock-machine", entry.host());
            assertEquals(ListenerKind.LOOPBACK, entry.listeners().getFirst().listener());
            assertEquals(ListenerState.OPEN, entry.listeners().getFirst().state());
            assertEquals(ListenerKind.LAN, entry.listeners().get(1).listener());
            assertEquals(ListenerState.CLOSED, entry.listeners().get(1).state());
            assertEquals(7421, entry.listeners().get(1).port());
        }
    }

    @Test
    @DisplayName("shows the onboarding not started on the un-onboarded machine")
    void shouldShowOnboardingNotStarted() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_UNONBOARDED)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());

            var res = client.send(HttpRequest.get("/api/v1/status")
                    .withHeader("Authorization", "Bearer " + runtime.token()));
            var entry = RuntimeEntryResource.fromJson(new String(res.body(), StandardCharsets.UTF_8));

            assertEquals("onboard.none", entry.onboarding().state());
            assertEquals(0, entry.onboarding().step());
            assertFalse(entry.onboarded());
            assertEquals(0, entry.pairedDevicesCount());
            assertEquals(ListenerState.CLOSED, lanListener(entry).state());
        }
    }

    @Test
    @DisplayName("refuses issuing a pairing code and opening the network listener on a web listener as cli_only")
    void shouldRefuseCliOnlyActsOnWeb() throws Exception {
        try (var runtime = webRuntime(StandardScenarios.ENTRY, runtimeToken, deviceSecret)) {
            var baseUrl = "http://127.0.0.1:" + runtime.webPort();

            var pairingResp = post(baseUrl + "/api/v1/web/pairings", "{}");
            assertEquals(403, pairingResp.statusCode());
            assertEquals("cli_only", JsonTree.string(JsonTree.asObject(JsonTree.parse(pairingResp.body())), "error"));

            var lanResp = put(baseUrl + "/api/v1/web/listeners/lan", "{}");
            assertEquals(403, lanResp.statusCode());
            assertEquals("cli_only", JsonTree.string(JsonTree.asObject(JsonTree.parse(lanResp.body())), "error"));
        }
    }

    @Test
    @DisplayName("opens the network listener over the local socket, broadcasts listener.changed, and refuses a colliding port")
    void shouldOpenLanListener() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                var conflict = client.send(HttpRequest.json("PUT", "/api/v1/web/listeners/lan", "{\"port\":7420}")
                        .withHeader("Authorization", auth));
                assertEquals(409, conflict.status());
                assertEquals("web_listener_conflict",
                        JsonTree.string(JsonTree.asObject(JsonTree.parse(conflict.body())), "error"));

                var occupied = sse.next();
                assertNotNull(occupied);
                assertEquals(ListenerChangedEvent.EVENT_NAME, occupied.event());
                var occupiedEvent = ListenerChangedEvent.fromJson(occupied.data());
                assertEquals(ListenerKind.LAN, occupiedEvent.listener());
                assertEquals(ListenerState.PORT_OCCUPIED, occupiedEvent.state());
                assertEquals(7420, occupiedEvent.port());

                var res = client.send(HttpRequest.json("PUT", "/api/v1/web/listeners/lan", "{\"port\":7421}")
                        .withHeader("Authorization", auth));
                assertEquals(200, res.status());

                var changed = sse.next();
                assertNotNull(changed);
                assertEquals(ListenerChangedEvent.EVENT_NAME, changed.event());
                var opened = ListenerChangedEvent.fromJson(changed.data());
                assertEquals(ListenerKind.LAN, opened.listener());
                assertEquals(ListenerState.OPEN, opened.state());
                assertEquals(7421, opened.port());
            }
        }
    }

    @Test
    @DisplayName("broadcasts device.paired with its paired_from when a code is redeemed")
    void shouldBroadcastDevicePairedOnRedemption() throws Exception {
        try (var runtime = webRuntime(StandardScenarios.ENTRY, runtimeToken, deviceSecret)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var baseUrl = "http://127.0.0.1:" + runtime.webPort();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                var pairResp = post(baseUrl + "/api/v1/pair", "{\"code\":\"KXQB-MRTN\"}");
                assertEquals(200, pairResp.statusCode());

                var event = sse.next();
                assertNotNull(event);
                assertEquals("device.paired", event.event());
                var data = JsonTree.asObject(JsonTree.parse(event.data()));
                assertEquals("mock-device-1", JsonTree.string(data, "device_id"));
                assertEquals("loopback", JsonTree.string(data, "paired_from"));
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("bodiesWithoutAVerb")
    @DisplayName("refuses a request for a pairing code without the verb pair or open, and issues none")
    void shouldRefuseAPairingWithoutItsVerb(String shape, String body) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_FRESH_CODE)) {
            var before = redeemableCode(runtime);

            var refused = issue(runtime, body);

            assertAll(
                    () -> assertEquals(400, refused.status(), shape),
                    () -> assertEquals("invalid_arguments", JsonTree.string(
                            JsonTree.asObject(JsonTree.parse(refused.body())), "error")),
                    () -> assertEquals(before, redeemableCode(runtime), "the open code is as it was"));
        }
    }

    /**
     * The bodies that name no verb of the closed list, each with the name of its shape. The text of
     * the label, of the unknown verb and of the number is input and is generated.
     */
    private static Stream<Arguments> bodiesWithoutAVerb() {
        var label = Generators.letterStrings(3, 12).next();
        var unknown = Generators.letterStrings(5, 12).next().toLowerCase(Locale.ROOT);
        var upperCase = Generators.enumValues(PairingVerb.class).next().wireValue().toUpperCase(Locale.ROOT);
        var verb = "verb";
        var withNull = new LinkedHashMap<String, Object>();
        withNull.put(verb, null);
        return Stream.of(
                Arguments.of("no body", ""),
                Arguments.of("an empty object", "{}"),
                Arguments.of("a label only", JsonTree.write(Map.of("label", label))),
                Arguments.of("a verb of null", JsonTree.write(withNull)),
                Arguments.of("an empty verb", JsonTree.write(Map.of(verb, ""))),
                Arguments.of("an unknown verb", JsonTree.write(Map.of(verb, unknown))),
                Arguments.of("a verb in upper case", JsonTree.write(Map.of(verb, upperCase))),
                Arguments.of("a number as the verb", JsonTree.write(Map.of(verb, Generators.integers().next()))),
                Arguments.of("an array", "[]"),
                Arguments.of("no JSON", Generators.letterStrings(3, 12).next()));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(PairingVerb.class)
    @DisplayName("records the device a redemption creates with the verb its code was issued for")
    void shouldRecordTheVerbOfTheCode(PairingVerb verb) throws Exception {
        try (var runtime = webRuntime(StandardScenarios.ENTRY_FRESH_CODE, runtimeToken, deviceSecret)) {
            pairWith(runtime, verb);

            assertEquals(List.of(verb.wireValue()), pairedBy(runtime));
        }
    }

    @Test
    @DisplayName("keeps the browser of this machine when a code of pair is redeemed after one of open")
    void shouldKeepTheBrowserOfThisMachine() throws Exception {
        try (var runtime = webRuntime(StandardScenarios.ENTRY_FRESH_CODE, runtimeToken, deviceSecret)) {
            pairWith(runtime, PairingVerb.PAIR);
            pairWith(runtime, PairingVerb.OPEN);
            pairWith(runtime, PairingVerb.PAIR);

            assertEquals(List.of("open"), pairedBy(runtime));
        }
    }

    @Test
    @DisplayName("replaces the open code when a request asks with another verb, and the first code is refused")
    void shouldReplaceTheCodeOfAnotherVerb() throws Exception {
        try (var runtime = webRuntime(StandardScenarios.ENTRY_FRESH_CODE, runtimeToken, deviceSecret)) {
            var pairUrl = "http://127.0.0.1:" + runtime.webPort() + "/api/v1/pair";
            var first = issueCode(runtime, PairingVerb.OPEN);

            var second = issueCode(runtime, PairingVerb.PAIR);

            assertNotEquals(first, second, "a request with another verb gets a new code");
            var refused = post(pairUrl, codeBody(first));
            assertEquals(400, refused.statusCode());
            assertEquals("pairing_invalid",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(refused.body())), "error"));
            assertEquals(200, post(pairUrl, codeBody(second)).statusCode());
            assertEquals(List.of("pair"), pairedBy(runtime));
        }
    }

    @Test
    @DisplayName("replaces a scenario's code that is written with its dash by another code")
    void shouldReplaceACodeWrittenWithItsDash() throws Exception {
        var base = new ScenarioRegistry().resolve(StandardScenarios.ENTRY_FRESH_CODE);
        var scenario = new Scenario(base.formatVersion(), base.name(), base.description(), base.start(),
                FIRST_GENERATED_CODE, base.routes(), base.states());
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                     .initialScenario(scenario).timing(MockTiming.ORDERED).build())) {
            var first = issueCode(runtime, PairingVerb.OPEN);

            var second = issueCode(runtime, PairingVerb.PAIR);

            assertEquals(FIRST_GENERATED_CODE, first);
            assertNotEquals(first, second, "the new code is another one, however the open one is written");
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(PairingVerb.class)
    @DisplayName("gives the open code again when a request asks with the verb it was issued for")
    void shouldReuseTheCodeOfTheSameVerb(PairingVerb verb) throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_FRESH_CODE)) {
            var first = issueCode(runtime, verb);

            var second = issueCode(runtime, verb);

            assertEquals(first, second);
        }
    }

    private static String issueCode(MockRuntime runtime, PairingVerb verb) throws Exception {
        var issued = issue(runtime, new PairingRequest(verb, null).toJson());
        assertEquals(201, issued.status());
        return PairingResource.fromJson(new String(issued.body(), StandardCharsets.UTF_8)).code().display();
    }

    private static String codeBody(String code) {
        return JsonTree.write(Map.of("code", code));
    }

    private void pairWith(MockRuntime runtime, PairingVerb verb) throws Exception {
        var code = issueCode(runtime, verb);
        var redeemed = post("http://127.0.0.1:" + runtime.webPort() + "/api/v1/pair", codeBody(code));
        assertEquals(200, redeemed.statusCode());
    }

    private static de.planmarshall.api.http.HttpResponse issue(MockRuntime runtime, String body) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath()).send(HttpRequest.json("POST", "/api/v1/web/pairings", body)
                .withHeader("Authorization", "Bearer " + runtime.token()));
    }

    private static String redeemableCode(MockRuntime runtime) throws Exception {
        var state = new UnixSocketHttpClient(runtime.socketPath()).send(HttpRequest.get("/mock/state"));
        return JsonTree.string(JsonTree.asObject(JsonTree.parse(state.body())), "pairing_code");
    }

    private static List<String> pairedBy(MockRuntime runtime) throws Exception {
        var devices = new UnixSocketHttpClient(runtime.socketPath()).send(HttpRequest.get("/api/v1/web/devices")
                .withHeader("Authorization", "Bearer " + runtime.token()));
        return JsonTree.parse(devices.body()) instanceof List<?> list
                ? list.stream().map(device -> JsonTree.string(JsonTree.asObject(device), "paired_by")).toList()
                : List.of();
    }

    @Test
    @DisplayName("issues a fresh code after a redemption and refuses the consumed one")
    void shouldIssueFreshCodeAfterRedemption() throws Exception {
        try (var runtime = webRuntime(StandardScenarios.ENTRY_FRESH_CODE, runtimeToken, deviceSecret)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            var baseUrl = "http://127.0.0.1:" + runtime.webPort();
            var request = new PairingRequest(Generators.enumValues(PairingVerb.class).next(), null).toJson();

            var first = client.send(HttpRequest.json("POST", "/api/v1/web/pairings", request)
                    .withHeader("Authorization", auth));
            assertEquals(201, first.status());
            var firstCode = PairingResource.fromJson(new String(first.body(), StandardCharsets.UTF_8));
            assertEquals("KXQB-MRTN", firstCode.code().display());

            assertEquals(200, post(baseUrl + "/api/v1/pair", "{\"code\":\"KXQB-MRTN\"}").statusCode());

            // The control state names the code that is accepted, not the scenario's now-consumed one.
            var consumedState = JsonTree.asObject(JsonTree.parse(
                    new String(client.send(HttpRequest.get("/mock/state")).body(), StandardCharsets.UTF_8)));
            assertEquals("", JsonTree.string(consumedState, "pairing_code"));

            var second = client.send(HttpRequest.json("POST", "/api/v1/web/pairings", request)
                    .withHeader("Authorization", auth));
            var fresh = PairingResource.fromJson(new String(second.body(), StandardCharsets.UTF_8));
            assertNotEquals(firstCode.code(), fresh.code());

            var issuedState = JsonTree.asObject(JsonTree.parse(
                    new String(client.send(HttpRequest.get("/mock/state")).body(), StandardCharsets.UTF_8)));
            assertEquals(fresh.code().value(), JsonTree.string(issuedState, "pairing_code"));

            var consumed = post(baseUrl + "/api/v1/pair", "{\"code\":\"KXQB-MRTN\"}");
            assertEquals(400, consumed.statusCode());
            assertEquals("pairing_invalid",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(consumed.body())), "error"));
        }
    }

    @Test
    @DisplayName("refuses opening the network listener on an occupied port and closes it in the status")
    void shouldRefuseOccupiedLanPort() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_LAN_CONFLICT)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.json("PUT", "/api/v1/web/listeners/lan", "{\"port\":7421}")
                    .withHeader("Authorization", auth));
            assertEquals(409, res.status());
            assertEquals("web_listener_conflict",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(res.body())), "error"));

            var status = client.send(HttpRequest.get("/api/v1/status").withHeader("Authorization", auth));
            var entry = RuntimeEntryResource.fromJson(new String(status.body(), StandardCharsets.UTF_8));
            assertEquals(ListenerState.CLOSED, lanListener(entry).state());
        }
    }

    @Test
    @DisplayName("refuses the network listener on an occupied port through the web object too, and only it")
    void shouldRefuseOccupiedLanPortThroughTheWebObject() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_LAN_CONFLICT)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var withLan = client.send(HttpRequest.json("PUT", "/api/v1/web",
                    "{\"enabled\":true,\"lan\":true,\"port\":7420}").withHeader("Authorization", auth));
            var afterRefusal = client.send(HttpRequest.get("/api/v1/status").withHeader("Authorization", auth));
            var loopbackOnly = client.send(HttpRequest.json("PUT", "/api/v1/web",
                    "{\"enabled\":true,\"lan\":false,\"port\":7420}").withHeader("Authorization", auth));

            var refusal = JsonTree.asObject(JsonTree.parse(withLan.body()));
            assertEquals(409, withLan.status());
            assertEquals(ListenerState.CLOSED, lanListener(RuntimeEntryResource.fromJson(
                            new String(afterRefusal.body(), StandardCharsets.UTF_8))).state(),
                    "the refused opening opened nothing");
            assertEquals("web_listener_conflict", JsonTree.string(refusal, "error"));
            assertEquals("Port 7421 is in use on 192.168.1.20; stop the program that uses it or choose another port",
                    JsonTree.string(refusal, "message"));
            assertEquals(200, loopbackOnly.status());
            var status = client.send(HttpRequest.get("/api/v1/status").withHeader("Authorization", auth));
            var entry = RuntimeEntryResource.fromJson(new String(status.body(), StandardCharsets.UTF_8));
            assertEquals(ListenerState.CLOSED, lanListener(entry).state());
        }
    }

    @Test
    @DisplayName("refuses a credential on the network listener with loopback_only")
    void shouldRefuseCredentialOnNetworkListener() throws Exception {
        try (var runtime = webRuntime(StandardScenarios.ENTRY_LAN_CREDENTIALS, runtimeToken, deviceSecret)) {
            var baseUrl = "http://127.0.0.1:" + runtime.webPort();

            var secret = Generators.letterStrings(8, 16).next();
            var resp = put(baseUrl + "/api/v1/credentials/github", "{\"secret\":\"" + secret + "\"}");
            assertEquals(403, resp.statusCode());
            assertEquals("loopback_only", JsonTree.string(JsonTree.asObject(JsonTree.parse(resp.body())), "error"));
        }
    }

    @Test
    @DisplayName("accepts a credential on the loopback listener")
    void shouldAcceptCredentialOnLoopbackListener() throws Exception {
        try (var runtime = webRuntime(StandardScenarios.ENTRY, runtimeToken, deviceSecret)) {
            var baseUrl = "http://127.0.0.1:" + runtime.webPort();

            var secret = Generators.letterStrings(8, 16).next();
            var resp = put(baseUrl + "/api/v1/credentials/github", "{\"secret\":\"" + secret + "\"}");
            assertEquals(200, resp.statusCode());
            assertEquals("github", JsonTree.string(JsonTree.asObject(JsonTree.parse(resp.body())), "credential_key"));
        }
    }

    @Test
    @DisplayName("broadcasts listener.changed when the network listener is turned off")
    void shouldBroadcastListenerChangedOnClose() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                var res = client.send(new HttpRequest("DELETE", "/api/v1/web/listeners/lan",
                        Map.of("Authorization", auth), new byte[0]));
                assertEquals(200, res.status());

                var changed = sse.next();
                assertNotNull(changed);
                assertEquals(ListenerChangedEvent.EVENT_NAME, changed.event());
                var closed = ListenerChangedEvent.fromJson(changed.data());
                assertEquals(ListenerState.CLOSED, closed.state());
                assertEquals(7421, closed.port());

                var terminated = sse.next();
                assertNotNull(terminated);
                assertEquals("stream.closed", terminated.event());
                assertEquals("listener_closed",
                        JsonTree.string(JsonTree.asObject(JsonTree.parse(terminated.data())), "reason"));
            }
        }
    }

    @Test
    @DisplayName("lists the paired devices with their paired_by")
    void shouldListPairedDevicesWithPairedBy() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_DEVICE_LIFECYCLE)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var res = client.send(HttpRequest.get("/api/v1/web/devices").withHeader("Authorization", auth));
            assertEquals(200, res.status());
            var devices = DeviceListResource.fromJson(new String(res.body(), StandardCharsets.UTF_8));

            assertEquals(3, devices.size());
            assertEquals(PairingVerb.OPEN, devices.devices().getFirst().pairedBy());
            assertEquals("lan", devices.devices().get(1).pairedFrom());
            assertEquals(PairingVerb.PAIR, devices.devices().get(1).pairedBy());
        }
    }

    @Test
    @DisplayName("broadcasts device.renamed with its paired_from and device.revoked with stream.closed")
    void shouldManageDeviceLifecycle() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_DEVICE_LIFECYCLE)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                assertTrue(exchange.isEventStream());
                var sse = exchange.events();

                var newLabel = Generators.letterStrings(4, 12).next();
                var renameResp = client.send(HttpRequest.json("PATCH", "/api/v1/web/devices/dev-2",
                        JsonTree.write(Map.of("label", newLabel))).withHeader("Authorization", auth));
                assertEquals(200, renameResp.status());

                var renamed = sse.next();
                assertNotNull(renamed);
                assertEquals(DeviceRenamedEvent.EVENT_NAME, renamed.event());
                var renamedEvent = DeviceRenamedEvent.fromJson(renamed.data());
                assertEquals("dev-2", renamedEvent.deviceId());
                assertEquals(newLabel, renamedEvent.label());
                assertEquals("lan", renamedEvent.pairedFrom());

                var revokeResp = client.send(new HttpRequest("DELETE", "/api/v1/web/devices/dev-3",
                        Map.of("Authorization", auth), new byte[0]));
                assertEquals(200, revokeResp.status());

                var revoked = sse.next();
                assertNotNull(revoked);
                assertEquals(DeviceRevokedEvent.EVENT_NAME, revoked.event());
                var revokedEvent = DeviceRevokedEvent.fromJson(revoked.data());
                assertEquals("dev-3", revokedEvent.deviceId());
                assertEquals("Chrome on build-box", revokedEvent.label());

                var terminated = sse.next();
                assertNotNull(terminated);
                assertEquals("stream.closed", terminated.event());
                assertEquals("device_revoked",
                        JsonTree.string(JsonTree.asObject(JsonTree.parse(terminated.data())), "reason"));
            }
        }
    }

    @Test
    @DisplayName("ends a revoked device's stream with stream.closed and device_revoked")
    void shouldEndRevokedDeviceStream() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY_STREAM_CLOSE)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            try (var exchange = client.open(HttpRequest.get("/api/v1/events").withHeader("Authorization", auth))) {
                var sse = exchange.events();

                var revokeResp = client.send(new HttpRequest("DELETE", "/api/v1/web/devices/dev-2",
                        Map.of("Authorization", auth), new byte[0]));
                assertEquals(200, revokeResp.status());

                assertEquals(DeviceRevokedEvent.EVENT_NAME, sse.next().event());
                var terminated = sse.next();
                assertEquals("stream.closed", terminated.event());
                var data = JsonTree.asObject(JsonTree.parse(terminated.data()));
                assertEquals("device_revoked", JsonTree.string(data, "reason"));
                assertEquals("cli", JsonTree.string(data, "channel"));
            }
        }
    }

    @Test
    @DisplayName("stores a credential over the local socket")
    void shouldStoreCredentialLocally() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var secret = Generators.letterStrings(8, 16).next();
            var res = client.send(HttpRequest.json("PUT", "/api/v1/credentials/github",
                    "{\"secret\":\"" + secret + "\"}")
                    .withHeader("Authorization", auth));
            assertEquals(200, res.status());
            assertEquals("github",
                    JsonTree.string(JsonTree.asObject(JsonTree.parse(res.body())), "credential_key"));
        }
    }

    @Test
    @DisplayName("reports the network listener closed in the connection status")
    void shouldReportLanClosed() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            client.send(new HttpRequest("DELETE", "/api/v1/web/listeners/lan", Map.of("Authorization", auth), new byte[0]));

            var res = client.send(HttpRequest.get("/api/v1/status/connection").withHeader("Authorization", auth));
            var status = ConnectionStatus.fromJson(new String(res.body(), StandardCharsets.UTF_8));
            assertFalse(status.lanEnabled());
            assertNull(status.lanFingerprint());
        }
    }

    @Test
    @DisplayName("turns the network listener on again through PUT /api/v1/web")
    void shouldTurnLanOnThroughWebConfig() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            client.send(new HttpRequest("DELETE", "/api/v1/web/listeners/lan", Map.of("Authorization", auth), new byte[0]));
            var res = client.send(HttpRequest.json("PUT", "/api/v1/web", "{\"lan\":true}")
                    .withHeader("Authorization", auth));
            assertEquals(200, res.status());

            var statusRes = client.send(HttpRequest.get("/api/v1/status/connection").withHeader("Authorization", auth));
            var status = ConnectionStatus.fromJson(new String(statusRes.body(), StandardCharsets.UTF_8));
            assertTrue(status.lanEnabled());
        }
    }

    @Test
    @DisplayName("refuses to open the loopback listener with lan false while the network listener is open, as the daemon does")
    void shouldRefuseToCloseTheNetworkListenerInPassing() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            client.send(HttpRequest.json("PUT", "/api/v1/web", "{\"enabled\":true,\"lan\":true}").withHeader("Authorization", auth));

            var refused = client.send(HttpRequest.json("PUT", "/api/v1/web",
                    "{\"enabled\":true,\"lan\":false,\"port\":7420}").withHeader("Authorization", auth));
            var asItStands = client.send(HttpRequest.json("PUT", "/api/v1/web",
                    "{\"enabled\":true,\"lan\":true,\"port\":7420}").withHeader("Authorization", auth));

            assertAll(
                    () -> assertEquals(409, refused.status()),
                    () -> assertEquals("web_listener_conflict",
                            JsonTree.string(JsonTree.asObject(JsonTree.parse(refused.body())), "error")),
                    () -> assertEquals(200, asItStands.status()),
                    () -> assertEquals(true, JsonTree.asObject(JsonTree.parse(asItStands.body())).get("lan"),
                            "the refused request closed nothing"));
        }
    }

    @Test
    @DisplayName("closes web access through the web object, and opens it again")
    void shouldCloseWebAccessThroughWebConfig() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();

            var closed = JsonTree.asObject(JsonTree.parse(client.send(HttpRequest.json("PUT", "/api/v1/web",
                    "{\"enabled\":false,\"lan\":false,\"port\":7420}").withHeader("Authorization", auth)).body()));
            var status = JsonTree.asObject(JsonTree.parse(client.send(HttpRequest.get("/api/v1/status")
                    .withHeader("Authorization", auth)).body()));
            var opened = JsonTree.asObject(JsonTree.parse(client.send(HttpRequest.json("PUT", "/api/v1/web",
                    "{\"enabled\":true,\"lan\":false,\"port\":7420}").withHeader("Authorization", auth)).body()));

            assertEquals(false, closed.get("enabled"));
            assertEquals(false, closed.get("open"));
            assertEquals(false, closed.get("lan"));
            assertEquals(false, JsonTree.object(status, "web").get("enabled"), "the status follows");
            assertEquals(true, opened.get("enabled"));
            assertEquals(true, opened.get("open"));
        }
    }

    @Test
    @DisplayName("closed web access is closed in every read: the web object, the connection status and its listeners")
    void shouldServeClosedWebAccessInEveryRead() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            client.send(HttpRequest.json("PUT", "/api/v1/web", "{\"enabled\":false}").withHeader("Authorization", auth));

            var web = JsonTree.asObject(JsonTree.parse(client.send(HttpRequest.get("/api/v1/web")
                    .withHeader("Authorization", auth)).body()));
            var answer = client.send(HttpRequest.get("/api/v1/status/connection").withHeader("Authorization", auth));
            var connection = ConnectionStatus.fromJson(new String(answer.body(), StandardCharsets.UTF_8));
            var loopback = RuntimeEntryResource.fromJson(new String(answer.body(), StandardCharsets.UTF_8)).listeners()
                    .stream().filter(listener -> listener.listener() == ListenerKind.LOOPBACK).findFirst().orElseThrow();

            assertAll(
                    () -> assertEquals(false, web.get("enabled"), web.toString()),
                    () -> assertEquals(false, web.get("open"), web.toString()),
                    () -> assertFalse(connection.loopbackOpen(), connection.toString()),
                    () -> assertNull(connection.loopbackUrl(), "a closed listener serves no address"),
                    () -> assertEquals(ListenerState.CLOSED, loopback.state()),
                    () -> assertNull(loopback.url(), "the listener's own entry serves none either"));
        }
    }

    @Test
    @DisplayName("opening the network listener through its own endpoint opens closed web access again")
    void shouldOpenWebAccessWithTheLanListener() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.ENTRY)) {
            var client = new UnixSocketHttpClient(runtime.socketPath());
            var auth = "Bearer " + runtime.token();
            client.send(HttpRequest.json("PUT", "/api/v1/web", "{\"enabled\":false}").withHeader("Authorization", auth));

            var opened = client.send(HttpRequest.json("PUT", "/api/v1/web/listeners/lan", "{\"port\":7421}")
                    .withHeader("Authorization", auth));

            var status = client.send(HttpRequest.get("/api/v1/status").withHeader("Authorization", auth));
            var web = JsonTree.object(JsonTree.asObject(JsonTree.parse(status.body())), "web");
            var entry = RuntimeEntryResource.fromJson(new String(status.body(), StandardCharsets.UTF_8));
            var loopback = entry.listeners().stream()
                    .filter(listener -> listener.listener() == ListenerKind.LOOPBACK).findFirst().orElseThrow();
            assertAll(
                    () -> assertEquals(200, opened.status()),
                    () -> assertEquals(true, web.get("enabled"), "web access is open again: " + web),
                    () -> assertEquals(true, web.get("open"), web.toString()),
                    () -> assertEquals(true, web.get("lan"), web.toString()),
                    () -> assertEquals(ListenerState.OPEN, loopback.state(), "the loopback listener opens with it"),
                    () -> assertEquals(ListenerState.OPEN, lanListener(entry).state()));
        }
    }

    private static List<String> entryCases() {
        return StandardScenarios.ENTRY_CASES;
    }

    private static ListenerResource lanListener(RuntimeEntryResource entry) {
        return entry.listeners().stream()
                .filter(listener -> listener.listener() == ListenerKind.LAN)
                .findFirst()
                .orElseThrow();
    }

    private static MockRuntime webRuntime(String scenario, String runtimeToken, String deviceSecret)
            throws Exception {
        return MockRuntime.start(MockRuntimeConfig.builder()
                .scenario(scenario)
                .webPort(0)
                .runtimeToken(runtimeToken)
                .deviceSecret(deviceSecret)
                .timing(MockTiming.ORDERED)
                .build());
    }

    private HttpResponse<String> post(String url, String body) throws Exception {
        var request = java.net.http.HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + deviceSecret)
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String url, String body) throws Exception {
        var request = java.net.http.HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + deviceSecret)
                .PUT(java.net.http.HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
