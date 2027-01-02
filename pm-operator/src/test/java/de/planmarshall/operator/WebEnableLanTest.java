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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@code web enable --lan} asks before it opens the network listener, with <em>no</em> as the answer
 * of {@code Enter} ({@code 05-transcripts-entry.adoc}, <em>Another Device</em>), and a device counts
 * as a browser of this machine only when {@code web open} or the desktop entry paired it
 * ({@code 01-cli-and-installer.adoc}, <em>Open on the same machine</em>).
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@DisplayName("web enable --lan and the browser of this machine")
class WebEnableLanTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-14T10:20:00Z"), ZoneOffset.UTC);
    private static final String QUESTION = "Reach plan-marshall from a phone or another computer?";
    private static final String PROMPT = "Open to the network?   y) yes   n) no, keep it on this machine [Enter]   q) leave";
    private static final String NOTHING_OPENED = "Nothing was opened.";
    private static final AtomicInteger DEVICES = new AtomicInteger();
    private static final String OPEN_LISTENER = "PUT /api/v1/web";
    private static final String ISSUE = "POST /api/v1/web/pairings";

    private RuntimeFixture fixture;
    private @Nullable FakeRuntimeServer server;
    private @Nullable VirtualScreenTerminal virtual;
    private String code;
    private String lanUrl;
    private String fingerprint;
    private String language = "en_US.UTF-8";
    private int columns = 120;
    /** What the environment names beside the language: the size of the window, where a test sets one. */
    private final Map<String, String> window = new HashMap<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        code = Generators.letterStrings(8, 8).next().toUpperCase(Locale.ROOT);
        lanUrl = "https://" + Generators.letterStrings(5, 10).next().toLowerCase(Locale.ROOT) + ".local:7421";
        fingerprint = Stream.generate(() -> "%02X".formatted(Generators.integers(0, 255).next())).limit(6)
                            .collect(Collectors.joining(":"));
    }

    /** @return the id of one device of a fixture, never the same twice */
    private static String deviceId() {
        return "d" + DEVICES.incrementAndGet() + Generators.letterStrings(3, 6).next();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (virtual != null) {
            virtual.close();
        }
        fixture.close();
    }

    @Nested
    @DisplayName("the question")
    class TheQuestion {

        @ParameterizedTest(name = "{0}")
        @CsvSource({"Enter, 0", "n, 0", "q, 3", "Ctrl+D, 3", "Ctrl+C, 130"})
        @DisplayName("says what is opened and opens nothing on any answer but yes")
        void anyAnswerButYesOpensNothing(String answer, int exitCode) throws Exception {
            serve(200, 201);

            var result = run(keysOf(answer), "web", "enable", "--lan");

            assertAll(
                                () -> assertEquals(exitCode, result.code(), result.err()),
                                () -> assertEquals(List.of(), requests(), "nothing is sent"),
                                () -> assertTrue(result.out().contains(QUESTION), result.out()),
                                () -> assertTrue(result.out().contains("serves      HTTPS on every network interface"
                                                    + " of this machine, port 7421,"), result.out()),
                                () -> assertTrue(result.out().contains("beside http://127.0.0.1:7420, which stays as it is"),
                                                    result.out()),
                                () -> assertTrue(result.out().contains("certificate self-signed; your browser warns once,"
                                                    + " compare the fingerprint"), result.out()),
                                () -> assertTrue(result.out().contains("means       every device on your network can reach"
                                                    + " the pairing page;"), result.out()),
                                () -> assertTrue(result.out().contains("undo        pm-operator web devices listener-off;"),
                                                    result.out()),
                                () -> assertTrue(TestText.plain(result.screen()).contains(PROMPT), result.screen()),
                                () -> assertTrue(result.out().contains(NOTHING_OPENED), result.out())
            );
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"en_US.UTF-8, Open to the network?", "de_DE.UTF-8, Für das Netzwerk öffnen?"})
        @DisplayName("fits 80 columns with the widest ports, the prompt with room for the answer")
        void theQuestionFitsEightyColumns(String lang, String prompt) throws Exception {
            serve(200, 201);
            language = lang;
            columns = 80;
            var config = new OperatorContext(fixture.environment(), fixture.base().getParent()).directFiles()
                                .machineConfigPath();
            Files.createDirectories(config.getParent());
            Files.writeString(config, "{\"web\":{\"lan_port\":65535}}");

            var result = run("\n", "web", "enable", "--lan", "--port", "65534");

            var asked = result.screen().lines().filter(line -> line.contains(prompt)).findFirst().orElseThrow();
            assertAll(
                                () -> assertTrue(result.out().contains("65535") && result.out().contains("65534"),
                                                    result.out()),
                                () -> assertTrue(result.out().lines().allMatch(line -> line.length() <= 80),
                                                    "a line of the question is wider than 80 columns: " + result.out()),
                                () -> assertTrue(asked.substring(asked.indexOf(prompt)).length() < 80,
                                                    "the prompt leaves no room for the answer: " + asked)
            );
        }

        @Test
        @DisplayName("is asked again for an answer that is not offered")
        void anAnswerThatIsNotOfferedAsksAgain() throws Exception {
            serve(200, 201);
            var other = "x" + Generators.letterStrings(2, 5).next();

            var result = run(other + "\n\n", "web", "enable", "--lan");

            assertAll(
                                () -> assertEquals(0, result.code(), result.err()),
                                () -> assertEquals(List.of(), requests()),
                                () -> assertTrue(result.out().contains(other + " is not offered here: Enter, y, n, q, ?"),
                                                    result.out()),
                                () -> assertTrue(result.out().contains(NOTHING_OPENED), result.out())
            );
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"en_US.UTF-8", "de_DE.UTF-8"})
        @DisplayName("prints every line the catalogue holds for it")
        void theQuestionPrintsEveryLineOfTheCatalogue(String lang) throws Exception {
            serve(200, 201);
            language = lang;
            var locale = lang.substring(0, 2);
            var ports = Map.of("lan_port", "7421", "loopback", "http://127.0.0.1:7420");
            var lines = MessageCatalogue.getMessages(locale, "operator").keySet().stream()
                                .filter(key -> key.matches("operator\\.web\\.enable_lan\\.[a-z]+\\.(label|\\d+)"))
                                .sorted().toList();

            var result = run("\n", "web", "enable", "--lan");

            assertAll(
                                () -> assertFalse(lines.isEmpty(), "the catalogue holds the lines of the question"),
                                () -> assertAll(lines.stream().map(key -> () -> assertTrue(
                                                    result.out().contains(MessageCatalogue.format(locale, key, ports)),
                                                    key + " is not printed: " + result.out())))
            );
        }

        @Test
        @DisplayName("names the port of the machine configuration and the port the verb was given")
        void theQuestionNamesTheConfiguredPorts() throws Exception {
            serve(200, 201);
            var lanPort = Generators.integers(20_000, 29_999).next();
            var port = Generators.integers(30_000, 39_999).next();
            var config = new OperatorContext(fixture.environment(), fixture.base().getParent()).directFiles()
                                .machineConfigPath();
            Files.createDirectories(config.getParent());
            Files.writeString(config, "{\"web\":{\"lan_port\":%d}}".formatted(lanPort));

            var result = run("\n", "web", "enable", "--lan", "--port", String.valueOf(port));

            assertAll(
                                () -> assertEquals(List.of(), requests()),
                                () -> assertTrue(result.out().contains("of this machine, port " + lanPort + ","),
                                                    result.out()),
                                () -> assertTrue(result.out().contains("beside http://127.0.0.1:" + port
                                                    + ", which stays as it is"), result.out())
            );
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"", "--yes"})
        @DisplayName("is not asked without a terminal, where nothing is opened either")
        void withoutATerminalNothingIsOpened(String option) throws Exception {
            serve(200, 201);
            var args = option.isEmpty() ? new String[]{"web", "enable", "--lan"}
                                : new String[]{"web", "enable", "--lan", option};

            var result = runWithoutATerminal(args);

            assertAll(
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, result.code()),
                                () -> assertEquals(List.of(), requests()),
                                () -> assertFalse(result.out().contains(QUESTION), result.out()),
                                () -> assertTrue(result.err().contains(NOTHING_OPENED), result.err()),
                                () -> assertTrue(result.err().contains("not attached to an interactive terminal"),
                                                    result.err())
            );
        }

        @Test
        @DisplayName("is not asked by web enable without --lan")
        void withoutLanNothingIsAsked() throws Exception {
            serve(200, 201);

            var result = run("", "web", "enable");

            assertAll(
                                () -> assertEquals(0, result.code(), result.err()),
                                () -> assertEquals(List.of("GET /api/v1/status", OPEN_LISTENER), requests()),
                                () -> assertTrue(result.out().contains("web       enabled (loopback), port 7420, open"),
                                                    result.out()),
                                () -> assertFalse(result.out().contains(QUESTION), result.out()),
                                () -> assertFalse(result.out().contains(NOTHING_OPENED), result.out())
            );
        }
    }

    @Nested
    @DisplayName("after a yes")
    class AfterAYes {

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"y", "--yes", "-y"})
        @DisplayName("opens the listener and shows the LAN URL with the code, its QR code, the validity and the fingerprint")
        void yesOpensAndShowsTheWayIn(String yes) throws Exception {
            serve(200, 201);
            var typed = "y".equals(yes);
            var args = typed ? new String[]{"web", "enable", "--lan"} : new String[]{"web", "enable", "--lan", yes};

            var result = run(typed ? "y\n" : "", args);

            assertAll(
                                () -> assertEquals(0, result.code(), result.err()),
                                () -> assertEquals(typed, result.out().contains(QUESTION), "--yes answers the question"),
                                () -> assertTrue(requests().indexOf(OPEN_LISTENER) >= 0
                                                    && requests().indexOf(OPEN_LISTENER) < requests().indexOf(ISSUE),
                                                    "the listener is opened before a code is issued: " + requests()),
                                () -> assertTrue(result.out().contains("Web access on " + lanUrl + " and every interface;"
                                                    + " http://127.0.0.1:7420 unchanged"), result.out()),
                                () -> assertTrue(result.out().contains(lanUrl + "/pair#code=" + code), result.out()),
                                () -> assertTrue(result.out().contains("\u2588"), "the QR code is printed: " + result.out()),
                                () -> assertTrue(result.out().contains("Code " + code + ", valid until 10:22"), result.out()),
                                () -> assertTrue(result.out().contains("  Fingerprint SHA-256\n    " + fingerprint),
                                                    result.out()),
                                () -> assertFalse(result.out().contains(NOTHING_OPENED), result.out())
            );
        }

        @ParameterizedTest(name = "{0} rows")
        @CsvSource({"29, false", "30, true"})
        @DisplayName("the code is drawn where the window holds every row below it: an address and the lines of the"
                            + " fingerprint that are wider than the window take two rows each")
        void theRowsOfTheAddressAndTheFingerprintCount(int rows, boolean fits) throws Exception {
            lanUrl = "https://" + Generators.letterStrings(10, 10).next().toLowerCase(Locale.ROOT) + ".local:7421";
            fingerprint = Stream.generate(() -> "%02X".formatted(Generators.integers(0, 255).next())).limit(32)
                                .collect(Collectors.joining(":"));
            window.put("COLUMNS", "50");
            window.put("LINES", String.valueOf(rows));
            serve(200, 201);

            var result = run("", "web", "enable", "--lan", "--yes");

            // 21 rows of the code; below them the address of 54 cells (two rows of 50), the code to
            // type, the title of the fingerprint and its two lines of 51 cells (two rows each), and
            // the line of the prompt: 21 + 2 + 1 + 1 + 4 + 1 = 30.
            assertAll(
                                () -> assertEquals(0, result.code(), result.err()),
                                () -> assertEquals(fits, result.out().contains("\u2588"), result.out()),
                                () -> assertEquals(!fits, result.out().contains("it is left out."), result.out()),
                                () -> assertTrue(result.out().contains(lanUrl + "/pair#code=" + code), result.out())
            );
        }

        @Test
        @DisplayName("a listener that does not open is named with its cause and the port to change, and no code is issued")
        void aListenerThatDoesNotOpenIssuesNoCode() throws Exception {
            var cause = "Port 7421 is in use on 192.168.%d.%d".formatted(Generators.integers(0, 255).next(),
                                Generators.integers(1, 254).next());
            serve(409, 201, cause);

            var result = run("", "web", "enable", "--lan", "--yes");

            assertAll(
                                () -> assertEquals(PmOperator.EXIT_FAILURE, result.code()),
                                () -> assertEquals(List.of(OPEN_LISTENER), requests(), "no code is asked for"),
                                () -> assertFalse(result.out().contains("Web access on"), result.out()),
                                () -> assertTrue(result.err().contains("The network listener did not open"), result.err()),
                                () -> assertTrue(result.err().contains(cause), result.err()),
                                () -> assertTrue(result.err().contains("Free the port or choose another: pm-operator config set"
                                                    + " web.lan_port <port>"), result.err()),
                                () -> assertFalse(result.out().contains("/pair#code="), result.out())
            );
        }

        @Test
        @DisplayName("a listener whose address the runtime does not report gets no code, and the verb says so")
        void anOpenListenerWithoutAnAddressSaysWhy() throws Exception {
            server = fixture.start((request, response) -> {
                if ("PUT".equals(request.method())) {
                    response.json(200, "{\"enabled\":true,\"lan\":true,\"port\":7420,\"open\":true}");
                } else {
                    response.json(200, "{\"loopback_open\":true,\"lan_enabled\":true}");
                }
            });

            var result = run("", "web", "enable", "--lan", "--yes");

            assertAll(
                                () -> assertEquals(0, result.code(), "the listener is open: " + result.err()),
                                () -> assertFalse(requests().contains(ISSUE), "no code without an address to show it with"),
                                () -> assertTrue(result.out().contains("web       enabled (lan), port 7420, open"),
                                                    result.out()),
                                () -> assertTrue(result.err().contains("The network listener is open, but no pairing code was"
                                                    + " issued"), result.err()),
                                () -> assertTrue(result.err().contains("The runtime did not report the address of the network"
                                                    + " listener."), result.err())
            );
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"{\"enabled\":true,\"lan\":false,\"open\":true}", "{\"enabled\":true,\"lan\":true,\"open\":false}", "{}"})
        @DisplayName("an answer that does not prove the network listener open is no success")
        void anAnswerWithoutProofIsNoSuccess(String answer) throws Exception {
            server = fixture.start((request, response) -> response.json(200, "PUT".equals(request.method()) ? answer : "{}"));

            var result = run("", "web", "enable", "--lan", "--yes");

            assertAll(
                                () -> assertEquals(PmOperator.EXIT_FAILURE, result.code(), result.out()),
                                () -> assertFalse(requests().contains(ISSUE), requests().toString()),
                                () -> assertFalse(result.err().contains("The network listener is open"), result.err()),
                                () -> assertFalse(result.err().isBlank(), "the reason is said"));
        }

        @Test
        @DisplayName("a refused read of the listener's state is shown as that refusal, not as a missing address")
        void aRefusedReadOfTheListenerIsShownAsThatRefusal() throws Exception {
            var reason = Generators.letterStrings(8, 20).next();
            server = fixture.start((request, response) -> {
                if ("PUT".equals(request.method())) {
                    response.json(200, "{\"enabled\":true,\"lan\":true,\"port\":7420,\"open\":true}");
                } else {
                    response.json(403, "{\"error\":\"forbidden\",\"message\":\"%s\"}".formatted(reason));
                }
            });

            var result = run("", "web", "enable", "--lan", "--yes");

            assertAll(
                                () -> assertEquals(0, result.code(), "the listener is open: " + result.err()),
                                () -> assertFalse(requests().contains(ISSUE), "no code without an address to show it with"),
                                () -> assertTrue(result.err().contains("The network listener is open, but no pairing code was"
                                                    + " issued"), result.err()),
                                () -> assertTrue(result.err().contains(reason), result.err()),
                                () -> assertFalse(result.err().contains("did not report the address"), result.err())
            );
        }

        @Test
        @DisplayName("a listener whose certificate fingerprint the runtime does not report gets no code")
        void anOpenListenerWithoutAFingerprintIssuesNoCode() throws Exception {
            server = fixture.start((request, response) -> {
                if ("PUT".equals(request.method())) {
                    response.json(200, "{\"enabled\":true,\"lan\":true,\"port\":7420,\"open\":true}");
                } else {
                    response.json(200, "{\"loopback_open\":true,\"lan_enabled\":true,\"lan_url\":\"%s\"}"
                                        .formatted(lanUrl));
                }
            });

            var result = run("", "web", "enable", "--lan", "--yes");

            assertAll(
                                () -> assertEquals(0, result.code(), "the listener is open: " + result.err()),
                                () -> assertFalse(requests().contains(ISSUE),
                                                    "no code without the fingerprint to check the listener by"),
                                () -> assertTrue(result.out().contains(lanUrl), result.out()),
                                () -> assertTrue(result.err().contains("The network listener is open, but no pairing code was"
                                                    + " issued"), result.err()),
                                () -> assertTrue(result.err().contains("The runtime did not report the fingerprint of the"
                                                    + " listener's certificate."), result.err()),
                                () -> assertTrue(result.err().contains("pm-operator web devices listener-off closes the"
                                                    + " listener."), result.err()),
                                () -> assertTrue(result.err().contains("issues a code only once the runtime reports what is"
                                                    + " missing."), result.err())
            );
        }

        @Test
        @DisplayName("a code the runtime does not issue is reported with its reason, and the listener's address stays")
        void anOpenListenerWithoutACodeSaysWhy() throws Exception {
            var reason = "no-code-" + Generators.letterStrings(5, 10).next();
            serve(200, 500, reason);

            var result = run("", "web", "enable", "--lan", "--yes");

            assertAll(
                                () -> assertEquals(0, result.code(), "the listener is open: " + result.err()),
                                () -> assertTrue(requests().contains(ISSUE), requests().toString()),
                                () -> assertTrue(result.out().contains("Web access on " + lanUrl), result.out()),
                                () -> assertTrue(result.out().contains("  Fingerprint SHA-256\n    " + fingerprint),
                                                    result.out()),
                                () -> assertFalse(result.out().contains("/pair#code="), result.out()),
                                () -> assertTrue(result.err().contains("The network listener is open, but no pairing code was"
                                                    + " issued"), result.err()),
                                () -> assertTrue(result.err().contains(reason), result.err()),
                                () -> assertTrue(result.err().contains("Run pm-operator web enable --lan again"),
                                                    result.err())
            );
        }
    }

    @Nested
    @DisplayName("the fingerprint")
    class TheFingerprint {

        @Test
        @DisplayName("of a SHA-256 certificate is shown in full on two lines of sixteen bytes")
        void aSha256FingerprintTakesTwoLines() {
            var bytes = IntStream.range(0, 32)
                                .mapToObj(index -> "%02X".formatted(Generators.integers(0, 255).next())).toList();

            var lines = LanListenerOpening.fingerprintLines(String.join(":", bytes));

            assertEquals(List.of(String.join(":", bytes.subList(0, 16)), String.join(":", bytes.subList(16, 32))),
                                lines);
        }
    }

    @Nested
    @DisplayName("a browser of this machine")
    class ABrowserOfThisMachine {

        @Test
        @DisplayName("is not a device web pair or the SSH entry paired through the loopback listener, as over an SSH forward")
        void aDeviceWebPairPairedIsNoBrowserOfThisMachine() throws Exception {
            var label = Generators.letterStrings(5, 12).next();
            devices("[{\"device_id\":\"" + deviceId() + "\",\"label\":\"%s\",\"paired_from\":\"loopback\",\"paired_by\":\"pair\"}]"
                                .formatted(label));
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true);

            assertNull(new EntryFlow(context).findPairedBrowser(context.runtime(true)));
        }

        @Test
        @DisplayName("is the device web open or the desktop entry paired")
        void theDeviceWebOpenPairedIsTheBrowserOfThisMachine() throws Exception {
            var label = Generators.letterStrings(5, 12).next();
            devices("[{\"device_id\":\"" + deviceId() + "\",\"label\":\"%s\",\"paired_from\":\"loopback\",\"paired_by\":\"open\"}]"
                                .formatted(label));
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true);

            assertEquals(label, new EntryFlow(context).findPairedBrowser(context.runtime(true)));
        }

        @Test
        @DisplayName("is found behind a device that another verb paired through the loopback listener")
        void theBrowserOfThisMachineIsFoundBehindAnotherDevice() throws Exception {
            var label = Generators.letterStrings(5, 12).next();
            var other = Generators.letterStrings(5, 12).next();
            devices(("[{\"device_id\":\"" + deviceId() + "\",\"label\":\"%s\",\"paired_from\":\"loopback\",\"paired_by\":\"pair\"},"
                                + "{\"device_id\":\"" + deviceId() + "\",\"label\":\"%s\",\"paired_from\":\"loopback\",\"paired_by\":\"open\"}]")
                                .formatted(other, label));
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true);

            assertEquals(label, new EntryFlow(context).findPairedBrowser(context.runtime(true)));
        }

        private void devices(String json) throws IOException {
            server = fixture.start((request, response) -> {
                if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, json);
                } else {
                    response.send(404, null, "");
                }
            });
        }
    }

    private static String keysOf(String answer) {
        return switch (answer) {
            case "Enter" -> "\n";
            case "Ctrl+C" -> "\u0003";
            case "Ctrl+D" -> "\u0004";
            default -> answer + "\n";
        };
    }

    private List<String> requests() {
        return Objects.requireNonNull(server).requests().stream()
                            .map(request -> request.method() + " " + request.target())
                            .toList();
    }

    private void serve(int openStatus, int issueStatus) throws IOException {
        serve(openStatus, issueStatus, "");
    }

    /** Serves a runtime that answers the opening of the listener and the issue of a code as given. */
    private void serve(int openStatus, int issueStatus, String message) throws IOException {
        server = fixture.start((request, response) -> {
            if ("/api/v1/web".equals(request.target()) && "PUT".equals(request.method())) {
                if (openStatus == 200) {
                    response.json(200, "{\"enabled\":true,\"lan\":%s,\"port\":7420,\"open\":true}"
                                        .formatted(request.bodyText().contains("\"lan\":true")));
                } else {
                    response.json(openStatus, "{\"error\":\"web_listener_conflict\",\"message\":\"%s\"}"
                                        .formatted(message));
                }
            } else if ("/api/v1/status/connection".equals(request.target())) {
                response.json(200, "{\"loopback_open\":true,\"lan_enabled\":true,\"lan_url\":\"%s\","
                                    .formatted(lanUrl) + "\"lan_fingerprint\":\"%s\"}".formatted(fingerprint));
            } else if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                if (issueStatus == 201) {
                    response.json(201, "{\"code\":\"%s\",\"url\":\"http://127.0.0.1:7420/pair#code=%s\","
                                        .formatted(code, code) + "\"expires_in_seconds\":120}");
                } else {
                    response.json(issueStatus, "{\"error\":\"internal\",\"message\":\"%s\"}".formatted(message));
                }
            } else {
                response.send(404, null, "");
            }
        });
    }

    /**
     * Runs the verb on a terminal at which the keys are typed once the question is asked: a key typed
     * before a reader waits is no answer, and a {@code Ctrl+C} typed then interrupts nobody.
     */
    private Result run(String keys, String... args) throws IOException {
        var terminal = VirtualScreenTerminal.create(columns, 40);
        virtual = terminal;
        if (!keys.isEmpty()) {
            Thread.ofVirtual().start(() -> typeAtTheQuestion(terminal, keys));
        }
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", language);
        environment.putAll(window);
        var context = new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment), terminal::terminal, null, CLOCK);
        var out = new StringWriter();
        var err = new StringWriter();
        var exit = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        return new Result(exit, TestText.plain(out.toString()), TestText.plain(err.toString()), terminal.rawOutput());
    }

    private static void typeAtTheQuestion(VirtualScreenTerminal terminal, String keys) {
        try {
            if (terminal.awaitOutput("?   \u203a ", 1, 20_000L)) {
                terminal.type(keys);
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private Result runWithoutATerminal(String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "en_US.UTF-8");
        var context = new OperatorContext(environment, fixture.base().getParent(), false,
                            ClientEnvironment.capture(environment), null, null, CLOCK);
        var out = new StringWriter();
        var err = new StringWriter();
        var exit = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        return new Result(exit, TestText.plain(out.toString()), TestText.plain(err.toString()), "");
    }

    /** What a run left: its exit code, its two streams and what the terminal showed. */
    private record Result(int code, String out, String err, String screen) {
    }
}
