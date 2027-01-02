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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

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
 * What the web verbs print when they are done ({@code 05-transcripts-entry.adoc}, <em>Another
 * Device</em>; {@code 01-commands.adoc}): the QR code whole or left out, the reach of a loopback
 * address, the result of {@code web enable} and {@code web disable}, the list of {@code web}, and
 * the question of {@code web open}.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@DisplayName("What the web verbs print")
class WebVerbsResultTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-14T10:20:00Z"), ZoneOffset.UTC);
    private static final String BLACK_ON_WHITE = "\u001b[30;47m";
    private static final String PUT_WEB = "PUT /api/v1/web";
    private static final String ISSUE = "POST /api/v1/web/pairings";
    private static final String LOOPBACK_ONLY =
                        "Reachable on this machine only; pm-operator web enable --lan opens it for a phone.";

    private RuntimeFixture fixture;
    private @Nullable FakeRuntimeServer server;
    private StringWriter out;
    private StringWriter err;
    private String code;
    private int port;
    private final Map<String, String> extra = new HashMap<>();
    private final List<URI> opened = new CopyOnWriteArrayList<>();
    private @Nullable String servedUrl;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        code = Generators.letterStrings(8, 8).next().toUpperCase(Locale.ROOT);
        port = Generators.integers(10_000, 65_535).next();
        extra.put("LANG", "en_US.UTF-8");
        extra.put("TERM", "xterm-256color");
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private int run(String typed, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.putAll(extra);
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(input, new ByteArrayOutputStream()), opened::add, CLOCK);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private List<String> requests() {
        return Objects.requireNonNull(server).requests().stream()
                            .map(request -> request.method() + " " + request.target())
                            .toList();
    }

    private String pairingUrl() {
        return "http://127.0.0.1:" + port + "/pair#code=" + code;
    }

    /** Serves a runtime that issues the code of this test with the loopback address. */
    private void servePairing() throws IOException {
        server = fixture.start((request, response) -> {
            if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                response.json(201, "{\"code\":\"%s\",\"url\":\"%s\",\"expires_in_seconds\":120}"
                                    .formatted(code, servedUrl != null ? servedUrl : pairingUrl()));
            } else {
                response.send(404, null, "");
            }
        });
    }

    private static boolean drawn(String line) {
        return line.chars().anyMatch(character -> character == '\u2588' || character == '\u2580'
                            || character == '\u2584');
    }

    @Nested
    @DisplayName("the QR code of web pair")
    class TheQrCode {

        @Test
        @DisplayName("at 80 columns the address stands below the code, which stays whole, black on white")
        void atEightyColumnsTheAddressStandsBelowTheCode() throws Exception {
            servePairing();
            extra.put("COLUMNS", "80");

            var exit = run("", "web", "pair");

            var raw = out.toString().lines().toList();
            var lines = raw.stream().map(TestText::plain).toList();
            var lastRow = lastIndex(lines);
            var firstRow = firstIndex(lines);
            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertTrue(lines.stream().allMatch(line -> line.length() <= 80),
                                                    "a line is wider than the terminal: " + lines),
                                () -> assertTrue(lines.indexOf("      " + pairingUrl()) > lastRow,
                                                    "the address stands below the code: " + lines),
                                () -> assertTrue(lines.subList(firstRow, lastRow + 1).stream()
                                                    .noneMatch(line -> line.contains("http")), lines.toString()),
                                () -> assertTrue(raw.get(firstRow).startsWith("  " + BLACK_ON_WHITE),
                                                    "the code is black on white: " + raw.get(firstRow)),
                                () -> assertTrue(raw.get(firstRow).endsWith("\u001b[0m"), raw.get(firstRow))
            );
        }

        @Test
        @DisplayName("on a wide terminal the address stands beside the code")
        void onAWideTerminalTheAddressStandsBesideTheCode() throws Exception {
            servePairing();
            extra.put("COLUMNS", "120");

            run("", "web", "pair");

            var lines = out.toString().lines().map(TestText::plain).toList();
            assertTrue(lines.stream().anyMatch(line -> drawn(line) && line.endsWith("      " + pairingUrl())),
                                lines.toString());
        }

        @Test
        @DisplayName("an ASCII code that is taller than the screen is left out, with the address and the code to type")
        void anAsciiCodeTallerThanTheScreenIsLeftOut() throws Exception {
            servePairing();
            extra.put("LANG", "C");
            extra.put("COLUMNS", "80");
            extra.put("LINES", "24");

            var exit = run("", "web", "pair");

            var text = TestText.plain(out.toString());
            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertFalse(text.contains("##"), text),
                                // 29 modules and the zone, two characters each, behind two blanks; 37 rows, the
                                // lines below them, of which the note on the loopback address takes two rows
                                // at 80 columns, and the line of the prompt.
                                () -> assertTrue(text.contains("- The QR code needs a window of 76 columns and 42 rows;"
                                                    + " it is left out."), text),
                                () -> assertTrue(text.contains("  " + pairingUrl()), text),
                                () -> assertTrue(text.contains("  Code " + code + ", valid until 10:22"), text)
            );
        }

        @ParameterizedTest(name = "{0} rows")
        @CsvSource({"41, false", "42, true"})
        @DisplayName("a line below the code counts the rows it takes as it is written: in ASCII the German note is"
                            + " two cells longer and takes two rows at 102 columns")
        void aLineBelowCountsItsRowsAsWritten(int rows, boolean fits) throws Exception {
            servePairing();
            extra.put("LANG", "de_DE.ISO-8859-1");
            extra.put("COLUMNS", "102");
            extra.put("LINES", String.valueOf(rows));

            run("", "web", "pair");

            var text = TestText.plain(out.toString());
            assertEquals(fits, text.contains("##"), text);
        }

        @Test
        @DisplayName("an ASCII code that fits the screen is drawn")
        void anAsciiCodeThatFitsIsDrawn() throws Exception {
            servePairing();
            extra.put("LANG", "C");
            extra.put("COLUMNS", "80");
            extra.put("LINES", "50");

            run("", "web", "pair");

            var text = TestText.plain(out.toString());
            assertAll(
                                () -> assertTrue(text.contains("##"), text),
                                () -> assertFalse(text.contains("left out"), text)
            );
        }

        @ParameterizedTest(name = "{0} rows")
        @CsvSource({"23, false", "24, true"})
        @DisplayName("a line below the code that takes two rows counts as two: the code is drawn where the screen"
                            + " holds every row (R3-m2)")
        void aLineBelowThatWrapsCountsItsRows(int rows, boolean fits) throws Exception {
            servePairing();
            extra.put("COLUMNS", "80");
            extra.put("LINES", String.valueOf(rows));

            run("", "web", "pair");

            var text = TestText.plain(out.toString());
            assertEquals(fits, text.lines().anyMatch(WebVerbsResultTest::drawn), text);
        }

        @Test
        @DisplayName("the code and the address are printed without the control sequences the answer carries (R3-m1)")
        void theServedCodeAndAddressArePrintedClean() throws Exception {
            servedUrl = pairingUrl() + "\\u001b]52;c;AAAA\\u0007";
            servePairing();
            extra.put("COLUMNS", "200");

            var exit = run("", "web", "pair");

            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertFalse(out.toString().contains("\u001b]52"), out.toString()),
                                () -> assertFalse(out.toString().contains("\u0007"), out.toString()),
                                () -> assertTrue(TestText.plain(out.toString()).contains("URL: " + pairingUrl()), out.toString())
            );
        }

        @Test
        @DisplayName("an address that is no web address is refused, and no QR code carries it")
        void anAddressThatIsNoWebAddressIsNotHandedOut() throws Exception {
            servedUrl = "file:///" + Generators.letterStrings(4, 9).next();
            servePairing();
            extra.put("COLUMNS", "200");

            var exit = run("", "web", "pair");

            assertAll(
                                () -> assertEquals(1, exit, out + err.toString()),
                                () -> assertTrue(TestText.plain(err.toString()).contains(
                                                                        "The runtime served an address that is no web address: " + servedUrl), err.toString()),
                                () -> assertFalse(out.toString().contains("URL:"), out.toString()),
                                () -> assertFalse(out.toString().lines().anyMatch(WebVerbsResultTest::drawn), out.toString())
            );
        }

        @Test
        @DisplayName("an answer without a code says so, and exits 1")
        void anAnswerWithoutACodeSaysSo() throws Exception {
            server = fixture.start((_, response) -> response.json(201, "{}"));

            var exit = run("", "web", "pair");

            assertAll(
                                () -> assertEquals(1, exit, out + err.toString()),
                                () -> assertTrue(TestText.plain(err.toString()).contains("\u2717 The runtime issued no code"),
                                                    err.toString()));
        }

        @Test
        @DisplayName("a code wider than the terminal is left out")
        void aCodeWiderThanTheTerminalIsLeftOut() throws Exception {
            servePairing();
            extra.put("LANG", "C");
            extra.put("COLUMNS", "70");

            run("", "web", "pair");

            var text = TestText.plain(out.toString());
            assertAll(
                                () -> assertFalse(text.contains("##"), text),
                                () -> assertTrue(text.contains("The QR code needs a window of 76 columns"), text)
            );
        }

        @Test
        @DisplayName("a loopback address is said to reach this machine only, and the label is named")
        void aLoopbackAddressIsSaidToReachThisMachineOnly() throws Exception {
            servePairing();
            var label = Generators.letterStrings(4, 10).next();

            run("", "web", "pair", "--label", label);

            var text = TestText.plain(out.toString());
            assertAll(
                                () -> assertTrue(text.contains(LOOPBACK_ONLY), text),
                                () -> assertTrue(text.contains("\u2713 Pairing code for " + label + ": " + code
                                                    + " (valid until 10:22)"), text)
            );
        }

        private static int firstIndex(List<String> lines) {
            for (int index = 0; index < lines.size(); index++) {
                if (drawn(lines.get(index))) {
                    return index;
                }
            }
            throw new AssertionError("no code was drawn: " + lines);
        }

        private static int lastIndex(List<String> lines) {
            for (int index = lines.size() - 1; index >= 0; index--) {
                if (drawn(lines.get(index))) {
                    return index;
                }
            }
            throw new AssertionError("no code was drawn: " + lines);
        }
    }

    @Nested
    @DisplayName("web enable and web disable")
    class EnableAndDisable {

        @ParameterizedTest(name = "web {0} --port")
        @ValueSource(strings = {"enable", "disable"})
        @DisplayName("a port outside 1 to 65535 is refused before anything is sent")
        void aPortOutsideTheRangeIsRefused(String verb) throws Exception {
            serveWeb("{\"enabled\":true,\"lan\":false,\"port\":7420,\"open\":true}");
            var asked = Generators.integers(65_536, 999_999).next();

            var exit = run("", "web", verb, "--port", String.valueOf(asked));

            assertAll(
                                () -> assertEquals(2, exit, out + err.toString()),
                                () -> assertEquals(List.of(), requests()),
                                () -> assertTrue(err.toString().contains("--port takes a port from 1 to 65535, not "
                                                    + asked + "."), err.toString())
            );
        }

        @Test
        @DisplayName("web enable ends with the address that is open")
        void enableEndsWithTheAddress() throws Exception {
            serveWeb("{\"enabled\":true,\"lan\":false,\"port\":%d,\"open\":true}".formatted(port));

            var exit = run("", "web", "enable", "--port", String.valueOf(port));

            var lines = TestText.plain(out.toString()).lines().toList();
            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertEquals("\u2713 Web access on http://127.0.0.1:" + port, lines.getLast())
            );
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"{\"enabled\":true,\"lan\":false,\"port\":%d,\"open\":true}", "{\"open\":true,\"port\":%d}"})
        @DisplayName("web enable takes the member open of the answer as its proof, also where enabled is missing")
        void enableReadsTheAnswerAsTheEntryDoes(String answer) throws Exception {
            serveWeb(answer.formatted(port));

            var exit = run("", "web", "enable", "--port", String.valueOf(port));

            var lines = TestText.plain(out.toString()).lines().toList();
            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertEquals("\u2713 Web access on http://127.0.0.1:" + port, lines.getLast())
            );
        }

        @Test
        @DisplayName("web disable says it when the answer names web access open by either member (R3-M1)")
        void disableReadsOpenToo() throws Exception {
            serveWeb("{\"open\":true,\"port\":%d}".formatted(port));

            var exit = run("", "web", "disable");

            assertEquals(1, exit, out.toString());
        }

        @Test
        @DisplayName("web disable says it when the answer names web access closed but still open, and exits 1")
        void disableSaysWhenTheAnswerStillNamesItOpen() throws Exception {
            serveWeb("{\"enabled\":false,\"open\":true,\"port\":%d}".formatted(port));

            var exit = run("", "web", "disable");

            assertAll(
                                () -> assertEquals(1, exit, out.toString()),
                                () -> assertTrue(TestText.plain(err.toString()).contains(
                                                                        "\u2717 The runtime still reports web access open on port " + port + "."),
                                                    err.toString()),
                                () -> assertFalse(out.toString().contains("Web access closed"), out.toString())
            );
        }

        @Test
        @DisplayName("web enable says it when the runtime reports web access as not open, and exits 1")
        void enableSaysWhenNothingIsOpen() throws Exception {
            serveWeb("{\"enabled\":false,\"lan\":false,\"port\":7420,\"open\":false}");

            var exit = run("", "web", "enable");

            assertAll(
                                () -> assertEquals(1, exit, out.toString()),
                                () -> assertTrue(TestText.plain(err.toString())
                                                    .contains("\u2717 The runtime reports web access as not open."), err.toString()),
                                () -> assertFalse(out.toString().contains("Web access on"), out.toString())
            );
        }

        @Test
        @DisplayName("web disable ends with the word that web access is closed")
        void disableEndsWithClosed() throws Exception {
            serveWeb("{\"enabled\":false,\"lan\":false,\"port\":7420,\"open\":false}");

            var exit = run("", "web", "disable");

            var lines = TestText.plain(out.toString()).lines().toList();
            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertEquals("\u2713 Web access closed", lines.getLast())
            );
        }

        @Test
        @DisplayName("web disable says it when the runtime still reports web access open, and exits 1")
        void disableSaysWhenItIsStillOpen() throws Exception {
            serveWeb("{\"enabled\":true,\"lan\":false,\"port\":%d,\"open\":true}".formatted(port));

            var exit = run("", "web", "disable");

            assertAll(
                                () -> assertEquals(1, exit, out.toString()),
                                () -> assertTrue(TestText.plain(err.toString()).contains(
                                                                        "\u2717 The runtime still reports web access open on port " + port + "."),
                                                    err.toString()),
                                () -> assertFalse(out.toString().contains("Web access closed"), out.toString())
            );
        }

        @ParameterizedTest(name = "web {0}, the status {1}")
        @CsvSource({"enable, true, 0", "enable, false, 1", "enable, , 1", "disable, true, 1", "disable, false, 0", "disable, , 1"})
        @DisplayName("an answer that does not name open is unknown: the status decides, and without it the act is not confirmed")
        void anAnswerWithoutOpenIsReadFromTheStatus(String verb, String open, int expected) throws Exception {
            server = fixture.start((request, response) -> response.json(200, "PUT".equals(request.method())
                                ? "{\"port\":%d}".formatted(port)
                                : open == null ? "{}" : "{\"web\":{\"enabled\":%s,\"open\":%s}}".formatted(open, open)));

            var exit = run("", "web", verb);

            var refused = TestText.unwrapped(TestText.plain(err.toString()));
            assertAll(
                                () -> assertEquals(expected, exit, out + err.toString()),
                                () -> assertEquals(open == null, refused.contains("not confirmed"), refused),
                                () -> assertEquals(expected == 0, out.toString().contains("\u2713"), out.toString())
            );
        }

        @ParameterizedTest(name = "web {0}")
        @ValueSource(strings = {"enable", "open"})
        @DisplayName("an open network listener stays as it is: the act names the loopback listener only")
        void anOpenNetworkListenerStays(String verb) throws Exception {
            var sent = new CopyOnWriteArrayList<String>();
            server = fixture.start((request, response) -> {
                if ("PUT".equals(request.method())) {
                    sent.add(request.bodyText());
                    response.json(200, "{\"enabled\":true,\"lan\":true,\"port\":7420,\"open\":true}");
                } else if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"listeners":[{"listener":"loopback","state":"closed","port":7420},
                                          {"listener":"lan","state":"open","port":7421}]}""");
                } else if ("POST".equals(request.method())) {
                    response.json(201, "{\"code\":\"%s\",\"url\":\"%s\"}".formatted(code, pairingUrl()));
                } else {
                    response.json(200, "[]");
                }
            });

            var exit = "open".equals(verb) ? run("", "web", verb, "--yes") : run("", "web", verb);

            assertAll(
                                () -> assertEquals(0, exit, out + err.toString()),
                                () -> assertEquals(1, sent.size(), sent.toString()),
                                () -> assertTrue(sent.getFirst().contains("\"lan\":true"), sent.toString())
            );
        }

        private void serveWeb(String answer) throws IOException {
            server = fixture.start((_, response) -> response.json(200, answer));
        }
    }

    @Nested
    @DisplayName("web without a verb")
    class BareWeb {

        @Test
        @DisplayName("lists the verbs of the shell, one to a line, as they are typed there")
        void listsTheVerbsOfTheShell() {
            var exit = run("", "web");

            var lines = out.toString().lines().toList();
            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertTrue(lines.contains("  pm-operator web open            open the web app in the browser"),
                                                    lines.toString()),
                                () -> assertTrue(lines.contains("  pm-operator web pair            issue a pairing code and print"
                                                    + " its QR code"), lines.toString()),
                                () -> assertTrue(lines.contains("  pm-operator web devices         list the paired devices"),
                                                    lines.toString()),
                                () -> assertTrue(lines.stream().noneMatch(line -> line.contains("web qr")
                                                    || line.contains("web copy")), "the console's own are not listed: " + lines)
            );
        }
    }

    @Nested
    @DisplayName("the list of web and the verbs that are registered")
    class TheListAndTheVerbs {

        @Test
        @DisplayName("the list names every registered verb of web: in the shell all but qr, which is the console's,"
                            + " and in the console qr and copy beside them")
        void theListNamesEveryRegisteredVerb() {
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent());
            var registered = PmOperator.rootCommandLine(context, new PrintWriter(out), new PrintWriter(err))
                                .getSubcommands().get("web").getSubcommands().keySet();

            var shell = ConsoleWebVerbs.ways(registered, false);
            var console = ConsoleWebVerbs.ways(registered, true);
            assertAll(
                                () -> assertEquals(List.of("open", "pair", "enable", "disable", "devices"), shell,
                                                    "the shell lists every registered verb but qr, in the order of the list"),
                                () -> assertEquals(List.of("open", "pair", "enable", "disable", "devices", "qr", "copy"),
                                                    console, "the console adds its own commands the shell's list lacks"),
                                () -> assertEquals(List.of(), console.stream()
                                                    .filter(name -> !MessageCatalogue.hasKey("en", "operator.web.ways." + name)
                                                                        || !MessageCatalogue.hasKey("de", "operator.web.ways." + name))
                                                    .toList(), "every line has its text in both languages")
            );
        }
    }

    @Nested
    @DisplayName("web open as one shell command")
    class Open {

        private String paired = "[]";
        private boolean enabled;
        private boolean notOpen;
        private int openStatus = 200;

        @Test
        @DisplayName("asks before it opens a closed listener, and Enter opens nothing")
        void asksBeforeItOpensAClosedListener() throws Exception {
            serveOpen();

            var exit = run("\n", "web", "open");

            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertFalse(requests().contains(PUT_WEB), requests().toString()),
                                () -> assertFalse(requests().contains(ISSUE), requests().toString()),
                                () -> assertTrue(out.toString().contains("Web access is closed. web open opens it on this"
                                                    + " machine and issues a pairing code for this browser."), out.toString()),
                                () -> assertTrue(out.toString().contains("Nothing was opened."), out.toString())
            );
        }

        @Test
        @DisplayName("after a yes it opens the listener and pairs, also where a browser of this machine is paired")
        void afterAYesItOpensAndPairs() throws Exception {
            paired = "[{\"label\":\"%s\",\"paired_by\":\"open\"}]".formatted(Generators.letterStrings(4, 9).next());
            serveOpen();

            var exit = run("y\n", "web", "open");

            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertTrue(requests().contains(PUT_WEB), requests().toString()),
                                () -> assertTrue(requests().contains(ISSUE), "a closed listener pairs: " + requests()),
                                () -> assertTrue(out.toString().contains(pairingUrl()), out.toString())
            );
        }

        @Test
        @DisplayName("asks before it issues a code for an open listener without a paired browser")
        void asksBeforeItIssuesACode() throws Exception {
            enabled = true;
            serveOpen();

            var exit = run("\n", "web", "open");

            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertFalse(requests().contains(ISSUE), requests().toString()),
                                () -> assertTrue(out.toString().contains("web open issues a pairing code for this browser."),
                                                    out.toString())
            );
        }

        @Test
        @DisplayName("a listener the status names enabled but not open is opened, as a closed one is")
        void aListenerThatIsNotOpenIsOpened() throws Exception {
            paired = "[{\"label\":\"%s\",\"paired_by\":\"open\"}]".formatted(Generators.letterStrings(4, 9).next());
            enabled = true;
            notOpen = true;
            serveOpen();

            var exit = run("", "web", "open", "--yes");

            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertTrue(requests().contains(PUT_WEB), "the listener is opened: " + requests()),
                                () -> assertTrue(requests().contains(ISSUE), "a listener that was not open pairs: " + requests())
            );
        }

        @Test
        @DisplayName("a listener the runtime refuses to open stops the verb with that refusal: no code, no browser")
        void aListenerThatIsRefusedStopsTheVerb() throws Exception {
            paired = "[{\"label\":\"%s\",\"paired_by\":\"open\"}]".formatted(Generators.letterStrings(4, 9).next());
            openStatus = 409;
            serveOpen();

            var exit = run("", "web", "open", "--yes");

            assertAll(
                                () -> assertEquals(1, exit, out + err.toString()),
                                () -> assertTrue(requests().contains(PUT_WEB), requests().toString()),
                                () -> assertFalse(requests().contains(ISSUE), "no code for a listener that is closed: " + requests()),
                                () -> assertFalse(out.toString().contains(pairingUrl()), out.toString()),
                                () -> assertFalse(err.toString().isBlank(), "the refusal is said")
            );
        }

        @Test
        @DisplayName("--yes answers the question")
        void yesAnswersTheQuestion() throws Exception {
            serveOpen();

            var exit = run("", "web", "open", "--yes");

            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertTrue(requests().contains(PUT_WEB), requests().toString()),
                                () -> assertTrue(requests().contains(ISSUE), requests().toString()),
                                () -> assertFalse(out.toString().contains("?"), out.toString())
            );
        }

        @Test
        @DisplayName("the line that the browser was opened carries the mark of success in its colour (R3-m4)")
        void theOpenedLineIsPainted() throws Exception {
            serveOpen();

            var exit = run("", "web", "open", "--yes");

            assertAll(
                                () -> assertEquals(0, exit, err.toString()),
                                () -> assertEquals(List.of(URI.create(pairingUrl())), List.copyOf(opened)),
                                () -> assertTrue(out.toString().contains("\u001b[32m\u2713\u001b[0m Browser opened: " + pairingUrl()),
                                                    out.toString())
            );
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"file:///%s", "http://%s.example/a b", "-a%s", "ssh://%s.example/x", "https:///%s"})
        @DisplayName("an address the runtime serves that is no http or https address is refused, and nothing is"
                            + " opened (R3-M3)")
        void anAddressThatIsNoWebAddressIsRefused(String shape) throws Exception {
            var address = shape.formatted(Generators.letterStrings(4, 9).next().toLowerCase(Locale.ROOT));
            servedUrl = address;
            serveOpen();

            var exit = run("", "web", "open", "--yes");

            var refusal = TestText.unwrapped(TestText.plain(err.toString())).strip();
            assertAll(
                                () -> assertEquals(1, exit, out + err.toString()),
                                () -> assertEquals(List.of(), List.copyOf(opened)),
                                () -> assertEquals("\u2717 The runtime served an address that is no web address: " + address
                                                    + ". No browser was opened.", refusal),
                                () -> assertFalse(out.toString().contains("Browser opened"), out.toString())
            );
        }

        @Test
        @DisplayName("--no-input without --yes sends nothing and exits 3")
        void noInputWithoutYesExitsThree() throws Exception {
            serveOpen();

            var exit = run("", "web", "open", "--no-input");

            assertAll(
                                () -> assertEquals(3, exit, out + err.toString()),
                                () -> assertFalse(requests().contains(PUT_WEB), requests().toString()),
                                () -> assertFalse(requests().contains(ISSUE), requests().toString()),
                                () -> assertTrue(out.toString().contains("Needs a choice: --yes"), out.toString())
            );
        }

        private void serveOpen() throws IOException {
            server = fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, "{\"version\":\"0.1\",\"web\":{\"enabled\":%s,\"lan\":false,\"port\":%d,\"open\":%s}}"
                                        .formatted(enabled, port, enabled && !notOpen));
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, paired);
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"%s\",\"url\":\"%s\",\"expires_in_seconds\":120}"
                                        .formatted(code, servedUrl != null ? servedUrl : pairingUrl()));
                } else if (openStatus != 200) {
                    response.json(openStatus, "{\"error\":\"web_listener_conflict\"}");
                } else {
                    response.json(200, "{\"enabled\":true,\"lan\":false,\"port\":%d,\"open\":true}".formatted(port));
                }
            });
        }
    }
}
