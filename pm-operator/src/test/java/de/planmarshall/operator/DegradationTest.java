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
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.TerminalCapability;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The dumb and piped degradation of the terminal client (PLAN-26 D2): an unknown plan is refused
 * on stderr without first announcing a full-screen fallback, and a piped output carries no SGR.
 */
@EnableGeneratorController
@DisplayName("dumb and piped terminal degradation")
class DegradationTest {

    @TempDir
    Path tempDir;

    private String runDumbConsole(RuntimeFixture fixture, Map<String, String> overrides, String input)
                        throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            var target = request.target();
            if ("/api/v1/status".equals(target)) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(target)) {
                response.json(200, "[]");
            } else if ("/api/v1/reports".equals(target)) {
                response.json(200, "{\"unread_count\":0,\"items\":[]}");
            } else if ("/api/v1/web/pairings".equals(target)) {
                response.json(201, "{\"code\":\"FRESH-CODE\",\"url\":\"http://127.0.0.1:7420/pair#code=FRESH-CODE\"}");
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("TERM", "dumb");
        environment.put("LANG", "en_US.UTF-8");
        environment.putAll(overrides);
        var rendered = new ByteArrayOutputStream();
        var inputStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(inputStream, rendered), null);
        assertEquals(0, new PmConsole(context).run());
        return rendered.toString(StandardCharsets.UTF_8);
    }

    private static long occurrences(String text, String part) {
        long count = 0;
        for (var at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + part.length())) {
            count++;
        }
        return count;
    }

    @Test
    @DisplayName("an unknown plan on a dumb terminal is refused without first announcing the fallback")
    void unknownPlanOnDumbTerminalRefusesWithoutFallbackFirst() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> response.send(404, null, ""));
            var environment = new HashMap<>(fixture.environment());
            environment.put("TERM", "dumb");
            environment.put("LANG", "en_US.UTF-8");
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                                    new ByteArrayOutputStream()), null);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                "plan", "nope");

            var fallback = MessageCatalogue.format("en", "operator.tui.unavailable.dumb_terminal", Map.of());
            assertAll(
                                () -> assertEquals(1, code, err.toString()),
                                () -> assertTrue(err.toString().contains("This runtime does not know the request"),
                                                    err.toString()),
                                () -> assertFalse(err.toString().contains(fallback), err.toString())
            );
        }
    }

    @Test
    @DisplayName("the one dumb rule switches OSC, the bell and SGR off on dumb, dumb-color and pipes")
    void dumbRuleCoversOscAndBell() {
        var dumb = TerminalCapability.forEnvironment(true, Map.of("TERM", "dumb"));
        var dumbColor = TerminalCapability.forEnvironment(true, Map.of("TERM", "dumb-color"));
        var piped = TerminalCapability.forEnvironment(false, Map.of("TERM", "xterm-256color"));
        assertAll(
                            () -> assertFalse(dumb.attributesEnabled(), dumb.toString()),
                            () -> assertFalse(dumb.oscEnabled(), dumb.toString()),
                            () -> assertFalse(dumb.bellEnabled(), dumb.toString()),
                            () -> assertFalse(dumbColor.attributesEnabled(), dumbColor.toString()),
                            () -> assertFalse(dumbColor.oscEnabled(), dumbColor.toString()),
                            () -> assertFalse(dumbColor.bellEnabled(), dumbColor.toString()),
                            () -> assertFalse(piped.attributesEnabled(), piped.toString()),
                            () -> assertFalse(piped.oscEnabled(), piped.toString()),
                            () -> assertFalse(piped.bellEnabled(), piped.toString())
        );
    }

    @Test
    @DisplayName("on TERM=dumb Tab completes a partial verb and an empty prompt inserts no tab")
    void dumbConsoleTabCompletes() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            var output = runDumbConsole(fixture, Map.of(), "\the\t\nexit\n");

            assertAll(
                                () -> assertTrue(output.contains("Commands:"), output),
                                () -> assertFalse(output.contains("is not a command here"), output));
        }
    }

    @Test
    @DisplayName("on TERM=dumb Up and Down walk the command history")
    void dumbConsoleHistoryUsesUpAndDown() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            var output = runDumbConsole(fixture, Map.of(),
                                "help\nstatus\n\u001b[A\u001b[A\nexit\n");

            assertEquals(2, occurrences(output, "Commands:"), output);
        }
    }

    @Test
    @DisplayName("on TERM=dumb web copy ssh prints the command instead of an OSC clipboard sequence")
    void dumbConsoleCopySshPrintsTheCommand() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            var user = Generators.letterStrings(4, 12).next();
            var host = Generators.letterStrings(4, 12).next();
            var output = runDumbConsole(fixture, Map.of("USER", user, "HOSTNAME", host),
                                "web copy ssh\nexit\n");

            assertAll(
                                () -> assertTrue(output.contains("ssh -L 7420:127.0.0.1:7420 " + user + "@" + host),
                                                    output),
                                () -> assertFalse(output.contains("\u001b]52;c;"), output),
                                () -> assertTrue(output.contains(
                                                                        "\u2713 Copied, if your terminal allows it; the text is above."),
                                                    output));
        }
    }

    @Test
    @DisplayName("on TERM=dumb the console reader silences JLine's audible bell")
    void dumbConsoleHasNoBell() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            var output = runDumbConsole(fixture, Map.of(), "\u0007exit\n");

            assertFalse(output.contains("\u0007"), output);
        }
    }

    @Test
    @DisplayName("a dumb terminal JLine built still disables OSC, bell, SGR notices and tab insertion when TERM names xterm")
    void dumbTerminalTypeWinsOverEnvironment() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            var user = Generators.letterStrings(4, 12).next();
            var host = Generators.letterStrings(4, 12).next();
            var output = runDumbConsole(fixture,
                                Map.of("TERM", "xterm-256color", "USER", user, "HOSTNAME", host),
                                "\u0007he\t\nweb copy ssh\nexit\n");
            var label = Generators.letterStrings(4, 12).next();
            var notices = new ByteArrayOutputStream();
            try (var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), notices)) {
                var reader = LineReaderBuilder.builder().terminal(terminal).build();
                var environment = new HashMap<>(fixture.environment());
                environment.put("TERM", "xterm-256color");
                environment.put("LANG", "en_US.UTF-8");
                var context = new OperatorContext(environment, tempDir, true,
                                    ClientEnvironment.capture(environment), () -> terminal, null);
                var console = new PmConsole(context);
                console.applyConsoleEvent(null, Map.of("type", "paired", "label", label), reader);
                console.applyConsoleEvent("device.paired", Map.of("type", "paired", "label", label), reader);
            }
            var noticeText = notices.toString(StandardCharsets.UTF_8);

            assertAll(
                                () -> assertTrue(output.contains("Commands:"), output),
                                () -> assertFalse(output.contains("\u0007"), output),
                                () -> assertTrue(output.contains("ssh -L 7420:127.0.0.1:7420 " + user + "@" + host),
                                                    output),
                                () -> assertFalse(output.contains("\u001b]52;c;"), output),
                                () -> assertTrue(noticeText.contains("Paired: " + label), noticeText),
                                () -> assertFalse(noticeText.contains("\u001b["), noticeText));
        }
    }

    @Test
    @DisplayName("piped output without a terminal carries no SGR sequence")
    void pipedOutputCarriesNoSgr() throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0)
                                 .scenario(StandardScenarios.RUNNING_WORK)
                                 .timing(MockTiming.ORDERED)
                                 .build())) {
            var environment = new HashMap<String, String>();
            environment.put(MachinePaths.ENV_BASE, runtime.base().toString());
            environment.put("LANG", "en_US.UTF-8");
            environment.put("TERM", "xterm-256color");
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(environment, tempDir, false,
                                ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                                    new ByteArrayOutputStream()), null);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "status");
            var output = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains("pm-mcp-clients"), output),
                                () -> assertFalse(output.contains("\u001b"), output)
            );
        }
    }
}
