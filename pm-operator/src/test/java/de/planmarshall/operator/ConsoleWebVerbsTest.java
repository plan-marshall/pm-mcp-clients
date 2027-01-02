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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import org.jline.terminal.Size;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The console's {@code web copy}, {@code web qr} and {@code web pair}
 * ({@code 01-commands.adoc}, <em>In the console only</em>; {@code 03-dialogues.adoc},
 * <em>Copying</em>; {@code 05-transcripts-entry.adoc}, <em>Onboarded, over SSH</em>): what is copied
 * is printed, the validity shown is the one the runtime named when it issued the code, and
 * {@code web pair} takes a label and prints the QR code.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 120, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@DisplayName("The console's web verbs")
class ConsoleWebVerbsTest {

    private static final String OSC_52 = "\u001B]52;c;";
    private static final String BELL = "\u0007";
    private static final String COPY_DONE = " Copied, if your terminal allows it; the text is above.";
    private static final String NOT_COPIED = "\u2013 Not copied: this terminal takes no clipboard sequence."
                        + " The text is above; select it there.";
    private static final Pattern PAIRING_URL = Pattern.compile("http://127\\.0\\.0\\.1:\\d+/pair#code=[A-Z0-9-]+");
    private static final Pattern LAN_PAIRING_URL = Pattern.compile("https://\\S+/pair#code=[A-Z0-9-]+");
    private static final Pattern SSH_COMMAND = Pattern.compile("ssh -L \\d+:127\\.0\\.0\\.1:\\d+ \\S+@\\S+");
    /** The moment the code is issued; the mock runtime names ten minutes of validity. */
    private static final Instant ISSUED = Instant.parse("2026-10-14T10:20:00Z");
    private static final String VALID_UNTIL = "valid until 10:30";

    @Nested
    @DisplayName("on a terminal that takes the clipboard sequence")
    class WithTheClipboardSequence {

        private final MovableClock clock = new MovableClock(ISSUED);
        private @Nullable ConsoleSession session;

        @AfterEach
        void close() throws Exception {
            if (session != null) {
                session.close();
            }
        }

        @Test
        @DisplayName("web copy prints the open pairing URL above its line and sends it to the clipboard")
        void webCopyPrintsAndCopiesTheOpenUrl() throws Exception {
            var open = start();
            var from = run(open, "web pair", VALID_UNTIL);
            var url = first(PAIRING_URL, open.virtual().rawOutput().substring(from));

            var copied = tail(open, "web copy", COPY_DONE);

            assertAll(
                                () -> assertTrue(copied.indexOf(url) >= 0 && copied.indexOf(url) < copied.indexOf(COPY_DONE),
                                                    "the URL stands above the line: " + copied),
                                () -> assertTrue(copied.contains(OSC_52 + base64(url) + BELL), copied)
            );
        }

        @Test
        @DisplayName("web copy without an open code copies the web app's URL")
        void webCopyWithoutACodeCopiesTheAppUrl() throws Exception {
            var open = start();

            var copied = tail(open, "web copy", COPY_DONE);

            var url = first(Pattern.compile("http://127\\.0\\.0\\.1:\\d+"), copied);
            assertAll(
                                () -> assertFalse(copied.contains("/pair#code="), copied),
                                () -> assertTrue(copied.indexOf(url) < copied.indexOf(COPY_DONE), copied),
                                () -> assertTrue(copied.contains("\u001b[32m\u2713\u001b[0m" + COPY_DONE),
                                                    "the mark carries the done role: " + copied),
                                () -> assertTrue(copied.contains(OSC_52 + base64(url) + BELL), copied)
            );
        }

        @Test
        @DisplayName("web copy ssh prints the ssh command above its line and sends it to the clipboard")
        void webCopySshPrintsAndCopiesTheCommand() throws Exception {
            var open = start();

            var copied = tail(open, "web copy ssh", COPY_DONE);

            var command = first(SSH_COMMAND, copied);
            assertAll(
                                () -> assertTrue(copied.indexOf(command) < copied.indexOf(COPY_DONE), copied),
                                () -> assertTrue(copied.contains(OSC_52 + base64(command) + BELL), copied)
            );
        }

        @Test
        @DisplayName("web qr shows the time the code was issued with, also nine minutes later")
        void webQrShowsTheValidityOfTheIssue() throws Exception {
            var open = start();
            run(open, "web pair", VALID_UNTIL);

            clock.advance(Duration.ofMinutes(9));
            var shown = tail(open, "web qr", VALID_UNTIL);

            assertAll(
                                () -> assertTrue(PAIRING_URL.matcher(shown).find(), shown),
                                () -> assertFalse(shown.contains("valid until 10:39"), shown)
            );
        }

        @Test
        @DisplayName("an expired code is not shown as valid: web qr and web copy say so and name web pair")
        void anExpiredCodeIsNotShownAsValid() throws Exception {
            var open = start();
            run(open, "web pair", VALID_UNTIL);
            clock.advance(Duration.ofMinutes(10));
            var expired = "expired at 10:30; no device can pair with it any more. web pair issues a new one.";

            var shown = tail(open, "web qr", expired);
            var copied = tail(open, "web copy", expired);

            assertAll(
                                () -> assertFalse(shown.contains("valid until"), shown),
                                () -> assertFalse(PAIRING_URL.matcher(shown).find(), shown),
                                () -> assertFalse(copied.contains(OSC_52), copied),
                                () -> assertFalse(PAIRING_URL.matcher(copied).find(), copied),
                                () -> assertFalse(copied.contains(COPY_DONE), copied)
            );
        }

        @Test
        @DisplayName("the code web enable --lan issues is the one the console holds, with the address of this machine")
        void theCodeOfALanOpeningIsHeldWithTheAddressOfThisMachine() throws Exception {
            var open = start();
            run(open, "web pair", VALID_UNTIL);
            clock.advance(Duration.ofMinutes(5));

            var from = run(open, "web enable --lan --yes", "Fingerprint SHA-256");
            var lanUrl = first(LAN_PAIRING_URL, open.virtual().rawOutput().substring(from));
            var shown = tail(open, "web qr", "valid until");
            var copied = tail(open, "web copy", COPY_DONE);

            // The network link belongs with the fingerprint web enable --lan prints: the console repeats neither.
            assertAll(
                                () -> assertTrue(shown.contains("valid until 10:35"), "the code of the opening: " + shown),
                                () -> assertTrue(PAIRING_URL.matcher(shown).find(), shown),
                                () -> assertFalse(shown.contains(lanUrl), "no network link without its fingerprint: " + shown),
                                () -> assertTrue(PAIRING_URL.matcher(copied).find(), copied),
                                () -> assertFalse(copied.contains(OSC_52 + base64(lanUrl) + BELL), copied)
            );
        }

        @Test
        @DisplayName("a second console on the same context does not take the issued code away from the first")
        void aSecondConsoleLeavesTheFirstItsCode() throws Exception {
            var open = start();
            run(open, "web pair", VALID_UNTIL);
            // A bare --tui typed at the prompt of a terminal that cannot open the view starts one.
            var second = new PmConsole(open.context());
            clock.advance(Duration.ofMinutes(5));

            run(open, "web enable --lan --yes", "Fingerprint SHA-256");
            var shown = tail(open, "web qr", "valid until");

            assertAll(
                                () -> assertNotSame(open.console(), second),
                                () -> assertTrue(shown.contains("valid until 10:35"),
                                                    "the first console holds the code of the opening: " + shown)
            );
        }

        @Test
        @DisplayName("a code a device has redeemed is not offered again when no new one could be issued")
        void aRedeemedCodeIsNotHeldOn() throws Exception {
            var open = start();
            var from = run(open, "web pair", VALID_UNTIL);
            var redeemed = first(PAIRING_URL, open.virtual().rawOutput().substring(from));
            open.runtime().close();

            open.console().applyConsoleEvent("device.paired", Map.of("event", "device.paired",
                                "device_id", "dev-1", "label", Generators.letterStrings(6, 12).next()), open.eventReader());
            open.awaitRaw("Failed to issue a fresh pairing code");
            var copied = tail(open, "web copy", COPY_DONE);

            assertFalse(copied.contains(redeemed), "the redeemed code was offered again: " + copied);
        }

        @Test
        @DisplayName("the fresh code after a pairing carries the time it was issued with")
        void theFreshCodeCarriesTheValidityOfItsIssue() throws Exception {
            var open = start();
            var device = Generators.letterStrings(6, 12).next();

            var from = open.virtual().rawOutput().length();
            open.console().applyConsoleEvent("device.paired", Map.of("event", "device.paired",
                                "device_id", "dev-1", "label", device), open.eventReader());
            open.awaitRaw("The previous code no longer works.");
            var fresh = open.virtual().rawOutput().substring(from);
            clock.advance(Duration.ofMinutes(9));
            var shown = tail(open, "web qr", VALID_UNTIL);

            assertAll(
                                () -> assertTrue(fresh.contains(VALID_UNTIL), fresh),
                                () -> assertEquals(first(PAIRING_URL, fresh), first(PAIRING_URL, shown))
            );
        }

        private ConsoleSession start() throws IOException {
            var open = ConsoleSession.start(StandardScenarios.FULLY_ONBOARDED, clock);
            session = open;
            open.run();
            open.awaitPrompt();
            return open;
        }

        /**
         * Runs the command and waits for the text in what it wrote and for the prompt after it: a
         * command may go on printing below the text, as {@code web pair} prints the QR code with the
         * URL, and what it prints then would count as the next command's.
         *
         * @return where in the raw output the command began
         */
        private static int run(ConsoleSession open, String command, String awaited) {
            var from = open.virtual().rawOutput().length();
            open.virtual().type(command + "\n");
            open.awaitRawSince(from, awaited);
            open.awaitPrompt();
            return from;
        }

        /** @return what the console wrote for the command, up to its next prompt */
        private static String tail(ConsoleSession open, String command, String awaited) {
            var from = run(open, command, awaited);
            return open.virtual().rawOutput().substring(from);
        }
    }

    @Nested
    @DisplayName("on a plain terminal")
    class OnAPlainTerminal {

        private static final Clock CLOCK = Clock.fixed(ISSUED, ZoneOffset.UTC);

        @TempDir
        Path home;

        private @Nullable RuntimeFixture fixture;
        private @Nullable FakeRuntimeServer server;
        /** What the runtime's pairing URL carries behind the code, as the text of a JSON string. */
        private String urlTail = "";
        private String base = "http://127.0.0.1:7420/pair#code=";
        private boolean closed;
        /** The width {@code COLUMNS} names to the console, or empty where it names none. */
        private String columns = "";
        /** The size the console's terminal reports, or {@code null} where it reports none. */
        private @Nullable Size window;
        /** The port the runtime's loopback listener serves, which {@code PUT /api/v1/web} moves. */
        private final AtomicInteger listening = new AtomicInteger(7420);

        @AfterEach
        void close() throws IOException {
            if (fixture != null) {
                fixture.close();
            }
        }

        @Test
        @DisplayName("web copy ssh prints the command on one line also where the terminal is narrower than it (CRB-3)")
        void theCopiedCommandIsNeverBroken() throws Exception {
            columns = "30";

            var output = console("web copy ssh\nexit\n");

            assertTrue(SSH_COMMAND.matcher(output).find(), output);
        }

        @Test
        @DisplayName("a QR code wider than the terminal is left out with its line, and the URL remains, in web pair and web qr")
        void theCodeThatDoesNotFitIsLeftOut() throws Exception {
            columns = "30";

            var output = console("web pair\nweb qr\nexit\n");

            var url = first(PAIRING_URL, output);
            assertAll(
                                () -> assertTrue(output.lines().noneMatch(OnAPlainTerminal::drawn), "no row of a code: " + output),
                                () -> assertEquals(2, ConsoleSession.count(TestText.unwrapped(output), "it is left out."),
                                                    "the line that names the window, once for each verb: " + output),
                                () -> assertEquals(2, output.lines().filter(row -> row.strip().equals(url)).count(),
                                                    "the URL stands whole on a row of its own, once for each verb: " + output)
            );
        }

        @Test
        @DisplayName("a QR code that fits keeps its rows: without a code web qr draws the app's address beside them")
        void theCodeThatFitsKeepsItsRows() throws Exception {
            columns = "100";

            var output = console("web qr\nexit\n");

            assertAll(
                                () -> assertTrue(output.lines().map(TestText::plain)
                                                                        .anyMatch(row -> row.endsWith("      http://127.0.0.1:7420") && drawn(row)),
                                                    "the address stands beside a row of the code: " + output),
                                () -> assertFalse(output.contains("it is left out."), output)
            );
        }

        @Test
        @DisplayName("web copy and web copy ssh print the text and claim no copy")
        void withoutTheSequenceNothingIsClaimed() throws Exception {
            var output = console("web copy ssh\nweb copy\nexit\n");

            assertAll(
                                () -> assertTrue(SSH_COMMAND.matcher(output).find(), output),
                                () -> assertTrue(output.contains("http://127.0.0.1:7420"), output),
                                () -> assertEquals(2, ConsoleSession.count(output, NOT_COPIED), output),
                                () -> assertFalse(output.contains(OSC_52), output),
                                () -> assertFalse(output.contains("Copied, if your terminal allows it"), output)
            );
        }

        @Test
        @DisplayName("a pairing URL of the runtime reaches the terminal without its control sequences")
        void thePairingUrlIsPrintedWithoutItsControlSequences() throws Exception {
            urlTail = "\\u001b[2J\\u001b]52;c;" + base64(Generators.letterStrings(4, 8).next()) + "\\u0007";

            var output = console("web pair\nweb copy\nweb qr\nexit\n");

            assertAll(
                                () -> assertEquals(3, ConsoleSession.count(output, "http://127.0.0.1:7420/pair#code="),
                                                    "web pair and web qr show the URL beside the code, web copy prints it: "
                                                                        + output),
                                () -> assertFalse(output.contains("\u001b[2J"), output),
                                // The terminal takes no clipboard sequence, so any OSC 52 would be the runtime's.
                                () -> assertFalse(output.contains(OSC_52), output)
            );
        }

        @ParameterizedTest(name = "web pair {0}")
        @ValueSource(strings = {"--label \"%s\"", "--label=\"%s\"", "--label %s"})
        @DisplayName("web pair sends the label, quoted words included, and prints the QR code with the runtime's validity")
        void webPairSendsTheLabelAndPrintsTheQrCode(String form) throws Exception {
            var quoted = form.contains("\"");
            var label = Generators.letterStrings(3, 8).next()
                                + (quoted ? " " + Generators.letterStrings(3, 8).next() : "");

            var output = console("web pair " + form.formatted(label) + "\nexit\n");

            var issue = server().requests().stream()
                                .filter(request -> "POST".equals(request.method())
                                                    && "/api/v1/web/pairings".equals(request.target()))
                                .toList();
            assertAll(
                                () -> assertEquals(1, issue.size(), "one code is issued"),
                                () -> assertEquals(label, labelOf(issue.getFirst())),
                                () -> assertTrue(output.contains("\u2588"), "the QR code is printed: " + output),
                                // The runtime named two minutes: the time shown is its time, not ten minutes.
                                () -> assertTrue(output.contains("valid until 10:22"), output),
                                () -> assertFalse(output.contains("valid until 10:30"), output)
            );
        }

        @Test
        @DisplayName("web shows the way in as the entry did, the open code, and the commands as a list")
        void webShowsTheWaysIn() throws Exception {
            var output = console("web pair\nweb\nexit\n");

            var ways = output.substring(output.lastIndexOf("Web app: "));
            assertAll(
                                () -> assertTrue(Pattern.compile("\u2713 Web app: http://127\\.0\\.0\\.1:7420   \\(paired: \\w+\\)")
                                                    .matcher(TestText.plain(output)).find(), output),
                                () -> assertEquals(2, ConsoleSession.count(output, "Web app: "),
                                                    "the entry and web each show the address: " + output),
                                () -> assertTrue(ways.contains("    Code "), "the open code is named: " + ways),
                                () -> assertTrue(ways.contains("valid until 10:22"), ways),
                                () -> assertTrue(ways.contains("  web open            open the web app in the browser"), ways),
                                () -> assertTrue(ways.contains("  web pair            issue a pairing code and print its QR code"),
                                                    ways),
                                () -> assertTrue(ways.contains("  web qr              the QR code of the open code again"), ways),
                                () -> assertFalse(ways.contains("The ways into the web app:"), ways)
            );
        }

        @Test
        @DisplayName("web shows the address the listener serves now, after web enable moved it to another port")
        void webShowsTheAddressTheListenerServesNow() throws Exception {
            var moved = Generators.integers(8_000, 9_999).next();

            var output = console("web enable --port " + moved + "\nweb\nexit\n");

            var plain = TestText.plain(output);
            var ways = plain.substring(plain.lastIndexOf("Web app: "));
            assertAll(
                                () -> assertEquals(moved, listening.get(), "the listener was moved: " + output),
                                () -> assertTrue(ways.startsWith("Web app: http://127.0.0.1:" + moved + " "), ways)
            );
        }

        @Test
        @DisplayName("web pair and web qr fit the code to the size the console's terminal has now, not to what the"
                            + " environment named at the start")
        void theCodeIsFittedToTheTerminalOfTheConsole() throws Exception {
            columns = "100";
            window = Size.of(30, 24);

            var output = console("web pair\nweb qr\nexit\n");

            assertAll(
                                () -> assertTrue(output.lines().noneMatch(OnAPlainTerminal::drawn), "no row of a code: " + output),
                                () -> assertEquals(2, ConsoleSession.count(TestText.unwrapped(output), "it is left out."),
                                                    "the line that names the window, once for each verb: " + output)
            );
        }

        /** @return whether the row carries modules of a code drawn with the half blocks */
        private static boolean drawn(String row) {
            return row.contains("\u2588") || row.contains("\u2580") || row.contains("\u2584");
        }

        private static @Nullable String labelOf(FakeRuntimeServer.Request request) throws IOException {
            var body = JsonTree.asObject(JsonTree.parse(request.bodyText()));
            return body == null ? null : JsonTree.string(body, "label");
        }

        @ParameterizedTest(name = "web {0}")
        @ValueSource(strings = {"copy", "qr", "pair"})
        @DisplayName("an address that is no web address is neither copied nor drawn")
        void aRefusedAddressIsNotHandedOut(String verb) throws Exception {
            base = "file:///" + Generators.letterStrings(4, 9).next();

            var text = console("web pair\nweb " + verb + "\nexit\n");

            var printed = TestText.unwrapped(TestText.plain(text));
            var refusals = printed.split(Pattern.quote("The runtime served an address that is no web address: " + base), -1).length - 1;
            assertAll(
                                () -> assertEquals(2, refusals, "each of the two commands refuses it: " + printed),
                                () -> assertFalse(text.contains("\u2588"), text),
                                () -> assertFalse(text.contains(base64(base)), text));
        }

        @Test
        @DisplayName("web over a closed listener claims no web access")
        void webOverAClosedListenerClaimsNothing() throws Exception {
            closed = true;

            var text = TestText.plain(console("web\nexit\n"));

            assertTrue(text.contains("\u2013 Web access is closed."), text);
        }

        private FakeRuntimeServer server() {
            return Objects.requireNonNull(server, "the runtime was started");
        }

        /** Runs the console on a terminal of the type {@code dumb} with the typed lines. */
        private String console(String typed) throws IOException {
            var runtime = RuntimeFixture.create();
            fixture = runtime;
            var code = Generators.letterStrings(8, 8).next().toUpperCase(Locale.ROOT);
            var device = Generators.letterStrings(5, 10).next();
            var version = "0.%d.%d".formatted(Generators.integers(1, 99).next(), Generators.integers(0, 99).next());
            server = runtime.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"%s\","
                                        .formatted(version) + "\"web\":{\"enabled\":%s,\"port\":%d}}".formatted(!closed, listening.get()));
                } else if ("/api/v1/web".equals(request.target()) && "PUT".equals(request.method())) {
                    var asked = JsonTree.number(Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(request.bodyText()))),
                                        "port");
                    listening.set(Objects.requireNonNull(asked).intValue());
                    response.json(200, "{\"enabled\":true,\"lan\":false,\"port\":%d,\"open\":true}".formatted(listening.get()));
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[{\"label\":\"%s\",\"paired_by\":\"open\"}]".formatted(device));
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"%s\",\"url\":\"%s%s%s\",\"expires_in_seconds\":120}"
                                        .formatted(code, base, code, urlTail));
                } else {
                    response.send(404, null, "");
                }
            });
            var environment = new HashMap<>(runtime.environment());
            environment.put("LANG", "en_US.UTF-8");
            if (!columns.isEmpty()) {
                environment.put("COLUMNS", columns);
            }
            var written = new ByteArrayOutputStream();
            var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
            var context = new OperatorContext(environment, home, true, ClientEnvironment.capture(environment),
                                () -> sized(new DumbTerminal(input, written)), null, CLOCK);

            new PmConsole(context).run();

            return written.toString(StandardCharsets.UTF_8);
        }

        private Terminal sized(Terminal terminal) {
            if (window != null) {
                terminal.setSize(window);
            }
            return terminal;
        }
    }

    private static String first(Pattern pattern, String text) {
        var matcher = pattern.matcher(text);
        assertTrue(matcher.find(), "no " + pattern + " in: " + text);
        return matcher.group();
    }

    private static String base64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}
