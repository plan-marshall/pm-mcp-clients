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
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The validity of a pairing code as the entry and the shell's verbs show it: the time that follows
 * from the {@code expires_in_seconds} the runtime answered when it issued the code
 * ({@code 05-transcripts-entry.adoc}, <em>Onboarded</em>), never a lifetime the client assumes. The
 * shell's {@code web qr} issues no code ({@code 01-commands.adoc}, <em>In the console only</em>).
 */
@EnableGeneratorController
@DisplayName("The validity of a pairing code")
class PairingValidityTest {

    /** The moment the code is issued; the runtime of these cases names two minutes of validity. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-14T10:20:00Z"), ZoneOffset.UTC);
    private static final String VALID_UNTIL = "valid until 10:22";
    private static final String ISSUE = "POST /api/v1/web/pairings";

    @TempDir
    Path home;

    private RuntimeFixture fixture;
    private @Nullable FakeRuntimeServer server;
    private String code;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        code = Generators.letterStrings(8, 8).next().toUpperCase(Locale.ROOT);
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    @Test
    @DisplayName("the desktop entry shows the runtime's validity where it opened the browser")
    void desktopEntryShowsTheRuntimesValidity() throws Exception {
        serve("[]");
        var opened = new AtomicReference<URI>();

        var text = entry(fixture.environment(), opened::set);

        assertAll(
                            () -> assertTrue(TestText.plain(text).contains("\u2713 Browser opened with a pairing code, valid for 2 minutes"),
                                                text),
                            () -> assertTrue(text.contains("Code   " + code + "   " + VALID_UNTIL), text),
                            () -> assertEquals(URI.create(pairingUrl()), opened.get())
        );
    }

    @ParameterizedTest(name = "{0} ms before the end are {1} minutes")
    @CsvSource({"600000, 10", "60500, 2", "60000, 1", "500, 1", "0, 0"})
    @DisplayName("the minutes a code stays valid are rounded up from what is left, to the millisecond")
    void theMinutesLeftAreRoundedUp(long millisLeft, long minutes) {
        var pairing = EntryFlow.PairingCode.issued(code, pairingUrl(), 600, CLOCK);
        var now = Clock.fixed(CLOCK.instant().plusSeconds(600).minusMillis(millisLeft), ZoneOffset.UTC);

        assertEquals(minutes, pairing.validMinutes(now));
    }

    @Test
    @DisplayName("the desktop entry shows it in the ways in where no browser could be opened")
    void desktopEntryWithoutABrowserShowsTheRuntimesValidity() throws Exception {
        serve("[]");
        var reason = Generators.letterStrings(6, 12).next();

        var text = entry(fixture.environment(), _ -> {
            throw new IOException(reason);
        });

        assertAll(
                            () -> assertTrue(text.contains("No browser opened: " + reason), text),
                            () -> assertTrue(text.contains("Code " + code + ", " + VALID_UNTIL), text)
        );
    }

    @Test
    @DisplayName("the entry over SSH shows it in the ways in")
    void sshEntryShowsTheRuntimesValidity() throws Exception {
        serve("[]");
        var environment = new HashMap<>(fixture.environment());
        environment.put("SSH_CONNECTION", "192.168.1.1 50000 192.168.1.2 22");

        var text = entry(environment, _ -> {
        });

        assertAll(
                            () -> assertTrue(text.contains("SSH session: no browser opened here"), text),
                            () -> assertTrue(text.contains("Code " + code + ", " + VALID_UNTIL), text)
        );
    }

    @Test
    @DisplayName("the shell's web pair shows it beside the code and beside the QR code")
    void shellWebPairShowsTheRuntimesValidity() throws Exception {
        serve("[]");

        var result = shell("web", "pair");

        assertAll(
                            () -> assertEquals(0, result.code(), result.err()),
                            () -> assertTrue(result.out().contains("Pairing code: " + code + " (" + VALID_UNTIL + ")"),
                                                result.out()),
                            () -> assertTrue(result.out().contains("Code " + code + ", " + VALID_UNTIL), result.out()),
                            () -> assertFalse(result.out().contains("valid until 10:30"), result.out())
        );
    }

    @Test
    @DisplayName("the shell's web qr issues no code and names web pair and the console")
    void shellWebQrIssuesNoCode() throws Exception {
        serve("[]");

        var result = shell("web", "qr");

        var requests = Objects.requireNonNull(server).requests().stream()
                            .map(request -> request.method() + " " + request.target()).toList();
        assertAll(
                            () -> assertFalse(requests.contains(ISSUE), "a code was issued: " + requests),
                            () -> assertEquals(PmOperator.EXIT_FAILURE, result.code()),
                            () -> assertTrue(result.out().isEmpty(), result.out()),
                            () -> assertTrue(result.err().contains("web qr shows no code here"), result.err()),
                            () -> assertTrue(result.err().contains("The runtime keeps only the digest of an open pairing"
                                                + " code, so no later command of the shell can show it again."), result.err()),
                            () -> assertTrue(result.err().contains("Issue a new code with pm-operator web pair, which"
                                                + " prints its QR code, or type web qr in the console (pm-operator), which"
                                                + " shows the code it holds."), result.err())
        );
    }

    @Test
    @DisplayName("the ways in name web qr and web copy as verbs of the console, in en and de")
    void theWaysInNameWebQrForTheConsoleOnly() {
        var english = MessageCatalogue.format("en", "operator.web.ways.qr", Map.of());
        var german = MessageCatalogue.format("de", "operator.web.ways.qr", Map.of());
        var shell = MessageCatalogue.format("en", "operator.web.ways.pair", Map.of("program", "pm-operator "));

        assertAll(
                            () -> assertEquals("  web qr              the QR code of the open code again", english),
                            () -> assertTrue(german.startsWith("  web qr  "), german),
                            () -> assertEquals("  web copy [ssh]      copy the URL, or the ssh command",
                                                MessageCatalogue.format("en", "operator.web.ways.copy", Map.of())),
                            () -> assertEquals("  pm-operator web pair            issue a pairing code and print its QR code",
                                                shell)
        );
    }

    @Test
    @DisplayName("a pairing code holds its code and URL without the control sequences the runtime's answer carried")
    void aPairingCodeHoldsNoControlSequence() {
        var word = Generators.letterStrings(4, 8).next().toUpperCase(Locale.ROOT);

        var issued = EntryFlow.PairingCode.issued(word + "\u001b[2J", "http://127.0.0.1:7420/pair#code=" + word
                            + "\u001b]52;c;" + word + "\u0007", 120, CLOCK);

        assertAll(
                            () -> assertFalse(issued.code().contains("\u001b"), issued.code()),
                            () -> assertTrue(issued.code().startsWith(word), issued.code()),
                            () -> assertFalse(issued.url().contains("\u001b"), issued.url()),
                            () -> assertFalse(issued.url().contains("\u0007"), issued.url()),
                            () -> assertTrue(issued.url().startsWith("http://127.0.0.1:7420/pair#code=" + word),
                                                issued.url())
        );
    }

    private String pairingUrl() {
        return "http://127.0.0.1:7420/pair#code=" + code;
    }

    /** Serves an onboarded runtime with the devices given, which names two minutes for a code. */
    private void serve(String devices) throws IOException {
        server = fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web".equals(request.target()) && "PUT".equals(request.method())) {
                response.json(200, "{\"enabled\":true,\"port\":7420}");
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, devices);
            } else if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                response.json(201, "{\"code\":\"%s\",\"url\":\"%s\",\"expires_in_seconds\":120}"
                                    .formatted(code, pairingUrl()));
            } else {
                response.send(404, null, "");
            }
        });
    }

    private String entry(Map<String, String> environment, OperatorContext.BrowserOpener browser) throws IOException {
        var context = new OperatorContext(environment, home, true, ClientEnvironment.capture(environment), null,
                            browser, CLOCK);
        var writer = new StringWriter();
        try (var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream())) {
            new EntryFlow(context).run(new PrintWriter(writer), LineReaderBuilder.builder().terminal(terminal).build());
        }
        return writer.toString();
    }

    private Result shell(String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("TERM", "dumb");
        environment.put("LANG", "en_US.UTF-8");
        var context = new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment), null, _ -> {
                            }, CLOCK);
        var out = new StringWriter();
        var err = new StringWriter();
        var exit = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        return new Result(exit, out.toString(), TestText.plain(err.toString()));
    }

    private record Result(int code, String out, String err) {
    }
}
