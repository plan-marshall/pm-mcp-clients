/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The verb each request for a pairing code names ({@code 03-web-server.adoc}, <em>Pairing Protocol</em>):
 * {@code open} where {@code pm-operator} opens the browser of this machine itself, {@code pair} where
 * the code is for a browser elsewhere. The runtime records it as the {@code paired_by} of the device,
 * by which the entry on the desktop finds its browser again.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("The verb of a pairing code")
class PairingVerbTest {

    private static final String PAIRINGS = "/api/v1/web/pairings";

    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();
    private final List<URI> opened = new ArrayList<>();

    @Nested
    @DisplayName("in the request")
    class InTheRequest {

        private RuntimeFixture fixture;
        private FakeRuntimeServer server;
        private boolean onboarded = true;

        @BeforeEach
        void setUp() throws IOException {
            fixture = RuntimeFixture.create();
            PmOperatorTest.writeLiveRecord(fixture);
            var code = Generators.letterStrings(8, 8).next().toUpperCase(Locale.ROOT);
            var lanHost = Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT) + ".local";
            var fingerprint = "%02X:%02X".formatted(Generators.integers(0, 255).next(),
                                Generators.integers(0, 255).next());
            server = fixture.start((request, response) -> {
                switch (request.target()) {
                    case "/api/v1/status" -> response.json(200,
                                        "{\"status\":\"%s\",\"onboarded\":%s,\"onboard\":{\"step\":0},\"web\":{\"enabled\":true,\"port\":7420}}"
                                                            .formatted(onboarded ? "ready" : "onboarding", onboarded));
                    case "/api/v1/web/devices" -> response.json(200, "[]");
                    case "/api/v1/web" -> response.json(200, "{\"enabled\":true,\"lan\":true,\"port\":7420,\"open\":true}");
                    case "/api/v1/status/connection" -> response.json(200,
                                        "{\"lan_url\":\"https://%s:7421\",\"lan_fingerprint\":\"%s\"}"
                                                            .formatted(lanHost, fingerprint));
                    case PAIRINGS -> response.json(201, "{\"code\":\"%s\",\"url\":\"http://127.0.0.1:7420/pair#code=%s\"}"
                                        .formatted(code, code));
                    default -> response.send(404, null, "");
                }
            });
        }

        @AfterEach
        void tearDown() throws IOException {
            fixture.close();
        }

        @ParameterizedTest(name = "pm-operator {0} sends {1}")
        @CsvSource({"web pair, pair", "web open --yes, open", "web open --pair --yes, open", "web enable --lan --yes, pair"})
        @DisplayName("is the one of the verb the operator typed")
        void aTypedVerbNamesItself(String line, String verb) {
            var code = PmOperator.execute(context(fixture.environment(), fixture.base()), new PrintWriter(out),
                                new PrintWriter(err), line.split(" "));

            assertAll(
                                () -> assertEquals(0, code, err::toString),
                                () -> assertEquals(List.of(verb), sentVerbs()));
        }

        @Test
        @DisplayName("is open when the entry on the desktop opens the browser itself")
        void theEntryOnTheDesktopSendsOpen() throws Exception {
            enter(context(fixture.environment(), fixture.base()));

            assertAll(
                                () -> assertEquals(List.of("open"), sentVerbs()),
                                () -> assertEquals(1, opened.size(), "the browser of this machine is opened"));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"SSH_CONNECTION", "SSH_TTY"})
        @DisplayName("is pair when the entry runs in an SSH session")
        void theEntryInAnSshSessionSendsPair(String variable) throws Exception {
            var environment = new HashMap<>(fixture.environment());
            environment.put(variable, Generators.letterStrings(4, 16).next());

            enter(context(environment, fixture.base()));

            assertAll(
                                () -> assertEquals(List.of("pair"), sentVerbs()),
                                () -> assertEquals(List.of(), opened, "no browser is opened on the remote machine"));
        }

        @ParameterizedTest(name = "SSH session: {0}")
        @CsvSource({"false, open, 1", "true, pair, 0"})
        @DisplayName("follows the surroundings when the operator takes the machine setup to the web app")
        void theSetupInTheWebAppFollowsTheSurroundings(boolean ssh, String verb, int browsers) throws Exception {
            onboarded = false;
            var environment = new HashMap<>(fixture.environment());
            if (ssh) {
                environment.put("SSH_TTY", Generators.letterStrings(4, 16).next());
            }

            enter(context(environment, fixture.base()), "w\n");

            assertAll(
                                () -> assertEquals(List.of(verb), sentVerbs(), out::toString),
                                () -> assertEquals(browsers, opened.size()));
        }

        @Test
        @DisplayName("is pair for the web pair of the console, beside the label the operator named")
        void webPairOfTheConsoleSendsPair() throws Exception {
            var label = Generators.letterStrings(3, 10).next();
            var console = new ConsoleWebVerbs(context(fixture.environment(), fixture.base()));

            try (var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream())) {
                assertTrue(console.run("web pair --label " + label, new PrintWriter(out), terminal));
            }

            assertAll(
                                () -> assertEquals(List.of("pair"), sentVerbs()),
                                () -> assertEquals(List.of(label), sent("label")));
        }

        @Test
        @DisplayName("is pair for the code that replaces a redeemed one, which is for the next device")
        void theFreshCodeOfTheConsoleSendsPair() throws Exception {
            new ConsoleWebVerbs(context(fixture.environment(), fixture.base())).issue(null);

            assertEquals(List.of("pair"), sentVerbs());
        }

        private List<@Nullable String> sentVerbs() throws IOException {
            return sent("verb");
        }

        private List<@Nullable String> sent(String member) throws IOException {
            var values = new ArrayList<@Nullable String>();
            for (var request : server.requests()) {
                if ("POST".equals(request.method()) && PAIRINGS.equals(request.target())) {
                    values.add(JsonTree.string(JsonTree.asObject(JsonTree.parse(request.bodyText())), member));
                }
            }
            return values;
        }
    }

    @Test
    @DisplayName("lets a second start on the desktop find the browser the first one paired, against the mock runtime")
    void aSecondStartOnTheDesktopFindsItsBrowser() throws Exception {
        var config = MockRuntimeConfig.builder().scenario(StandardScenarios.ENTRY_FRESH_CODE).webPort(0)
                            .timing(MockTiming.ORDERED).build();
        try (var mock = MockRuntime.start(config)) {
            var self = ProcessHandle.current();
            Files.writeString(mock.paths().runtimeRecord(), "{\"pid\":" + self.pid()
                                + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}");
            var context = context(Map.of(MachinePaths.ENV_BASE, mock.base().toString()), mock.base());
            var issued = new ArrayList<EntryFlow.PairingCode>();
            context.onPairingIssued(issued::add);

            enter(context);
            var redemption = redeem(mock.webPort(), issued.getFirst().code());
            var second = enter(context);

            assertAll(
                                () -> assertEquals(200, redemption),
                                () -> assertEquals(1, issued.size(), "the second start issues no code"),
                                () -> assertEquals(1, opened.size(), "the second start opens no pairing page"),
                                () -> assertNull(second.activePairing()),
                                () -> assertTrue(out.toString().contains("(paired: Mock Browser)"), out.toString()));
        }
    }

    private OperatorContext context(Map<String, String> environment, Path base) {
        return new OperatorContext(environment, Objects.requireNonNull(base.getParent()), true,
                            ClientEnvironment.capture(environment), null, opened::add);
    }

    /** Runs the entry of {@code pm-operator} without a verb. */
    private EntryFlow.EntryResult enter(OperatorContext context) throws IOException {
        return enter(context, "");
    }

    /** Runs the entry with the lines the operator types at its questions. */
    private EntryFlow.EntryResult enter(OperatorContext context, String typed) throws IOException {
        var keys = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        try (var terminal = new DumbTerminal(keys, new ByteArrayOutputStream())) {
            return new EntryFlow(context).run(new PrintWriter(out),
                                LineReaderBuilder.builder().terminal(terminal).build());
        }
    }

    /** Redeems the code as the pairing page of the web app does. */
    private static int redeem(int webPort, String code) throws IOException, InterruptedException {
        try (var client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + webPort + "/api/v1/pair"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("{\"code\":\"" + code + "\"}"))
                                .build(), HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }
}
