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

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@EnableGeneratorController
@DisplayName("usage hints and refusals per context")
class UsageHintsTest {

    @TempDir
    Path tempDir;

    private record Run(int code, String out, String err) {
    }

    private Run run(String input, String... args) throws Exception {
        var fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"needs_operator\":{},\"web\":{\"enabled\":false,\"port\":7420}}");
            } else if ("/api/v1/reports".equals(request.target())) {
                response.json(200, "{\"unread_count\":0}");
            } else if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "{\"error\":\"scope_not_found\"}");
            }
        });
        try (fixture) {
            var rendered = new ByteArrayOutputStream();
            var terminal = new DumbTerminal("xterm", "xterm-256color",
                                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), rendered,
                                StandardCharsets.UTF_8);
            var environment = new HashMap<>(fixture.environment());
            environment.put("LANG", "en_US.UTF-8");
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), () -> terminal, null);
            var out = new StringWriter();
            var err = new StringWriter();
            var code = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
            terminal.writer().flush();
            return new Run(code, out + rendered.toString(StandardCharsets.UTF_8), err.toString());
        }
    }

    @Test
    @DisplayName("the shell unknown option names the verb and its working --help")
    void shellUnknownOptionNamesTheVerb() throws Exception {
        var result = run("", "status", "--no-such-option");
        var err = TestText.plain(result.err());
        var verbHelp = run("", "status", "--help");
        var verbHelpText = TestText.plain(verbHelp.out() + verbHelp.err());
        var rootHelp = run("", "--help");

        assertAll(
                            () -> assertEquals(2, result.code()),
                            () -> assertTrue(err.contains("--no-such-option is not an option for status"), err),
                            () -> assertTrue(err.contains("pm-operator status --help lists them"), err),
                            () -> assertFalse(err.contains("\u2192 help lists them."), err),
                            () -> assertEquals(0, verbHelp.code(), "the suggested help works: " + verbHelpText),
                            () -> assertTrue(verbHelpText.contains("--watch"), verbHelpText),
                            () -> assertEquals(0, rootHelp.code(), "the root help works: " + rootHelp.err())
        );
    }

    @Test
    @DisplayName("the shell nested unknown option names the qualified command and its help")
    void nestedUnknownOptionNamesQualifiedHelp() throws Exception {
        var result = run("", "runtime", "upgrade", "--no-such-option");
        var err = TestText.plain(result.err());
        var help = run("", "runtime", "upgrade", "--help");
        var helpText = TestText.plain(help.out() + help.err());

        assertAll(
                            () -> assertEquals(2, result.code()),
                            () -> assertTrue(err.contains("--no-such-option is not an option for runtime upgrade"), err),
                            () -> assertTrue(err.contains("pm-operator runtime upgrade --help lists them"), err),
                            () -> assertEquals(0, help.code(), "the qualified help works: " + helpText)
        );
    }

    @Test
    @DisplayName("the console unknown verb says help lists them, not the shell form")
    void consoleUnknownVerbSaysHelp() throws Exception {
        var result = run("bogus\nexit\n");
        var text = TestText.plain(result.out());

        assertAll(
                            () -> assertTrue(text.contains("bogus is not a verb. \u2192 help lists them."), text),
                            () -> assertFalse(text.contains("pm-operator --help lists them."), text)
        );
    }

    @Test
    @DisplayName("help exit and help tui answer instead of refusing")
    void helpAnswersForConsoleCommands() throws Exception {
        var result = run("help exit\nhelp tui\nexit\n");
        var text = TestText.plain(result.out());

        assertAll(
                            () -> assertTrue(text.contains("exit leaves the console (as Ctrl+D)"), text),
                            () -> assertTrue(text.contains("tui is the alias of plans"), text),
                            () -> assertFalse(text.contains("exit is not a command here"), text),
                            () -> assertFalse(text.contains("tui is not a command here"), text)
        );
    }

    @Test
    @DisplayName("the shell help says the bare command opens the console")
    void shellHelpNamesTheConsoleEntry() throws Exception {
        var result = run("", "--help");
        var text = TestText.plain(result.out() + result.err());

        assertAll(
                            () -> assertEquals(0, result.code(), text),
                            () -> assertTrue(text.contains("Without a verb, it opens the console."), text)
        );
    }

    @Test
    @DisplayName("bare web in the console prints the ways into the web app")
    void consoleBareWebPrintsWaysIn() throws Exception {
        var result = run("web\nexit\n");
        var text = TestText.plain(result.out());

        assertAll(
                            () -> assertTrue(text.contains("Web access on http://127.0.0.1:") || text.contains("Web app: http://127.0.0.1:"),
                                                text),
                            () -> assertTrue(text.contains("  web open            open the web app in the browser"), text),
                            () -> assertTrue(text.contains("  web copy [ssh]      copy the URL, or the ssh command"), text));
    }

    @Test
    @DisplayName("the onboarding refusal names the console and the web app in both languages")
    void onboardingRefusalNamesBothWays() throws Exception {
        for (var locale : MessageCatalogue.SUPPORTED_LOCALES) {
            var fix = MessageCatalogue.format(locale, "error.onboarding_incomplete.fix", Map.of());
            assertAll(locale,
                                () -> assertTrue(fix.contains("pm-operator"), fix),
                                () -> assertTrue(fix.toLowerCase(Locale.ROOT).contains("web"), fix));
        }
        var fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.json(409, "{\"error\":\"onboarding_incomplete\"}"));
        try (fixture) {
            var environment = new HashMap<>(fixture.environment());
            environment.put("LANG", "en_US.UTF-8");
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                                    new ByteArrayOutputStream()), null);
            var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                "web", "disable");
            var text = TestText.plain(err.toString());
            assertAll(
                                () -> assertEquals(1, code, text),
                                () -> assertTrue(text.contains("A setup step is still missing"), text),
                                () -> assertTrue(text.contains("Finish the missing setup step in the console (pm-operator),"
                                                    + " or in the web app, and repeat the act."), text));
        }
    }

    @Test
    @DisplayName("answer of an unknown id names the id and the questions listing verb")
    void answerNotFoundNamesIdAndListingVerb() throws Exception {
        var result = run("", "answer", "Q-999");
        var err = TestText.plain(result.err());

        assertAll(
                            () -> assertEquals(1, result.code()),
                            () -> assertTrue(err.contains("No decision or waiver request called Q-999"), err),
                            () -> assertTrue(err.contains("Q-999"), err),
                            () -> assertTrue(err.contains("questions"), err)
        );
    }
}
