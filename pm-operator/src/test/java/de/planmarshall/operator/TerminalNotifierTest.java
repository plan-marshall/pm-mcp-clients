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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The console's desktop notification ({@code 04-console.adoc#notifications}), seen through the
 * console's own event handling: OSC 9 on the three terminals that show one, nothing anywhere else,
 * and nothing where {@code console.notify} is {@code false}.
 */
@EnableGeneratorController
@DisplayName("The console's desktop notification")
class TerminalNotifierTest {

    private static final String OSC_9 = "\u001B]9;";
    private static final String BEL = "\u0007";
    private static final String XTERM = "xterm-256color";
    private static final String ALLOWED_TERMINAL = "iTerm.app";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private String plan;

    @BeforeEach
    void setUp() throws Exception {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"needs_operator\":{}}");
            } else {
                response.send(404, null, "");
            }
        });
        plan = Generators.letterStrings(4, 12).next();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    @ParameterizedTest(name = "TERM_PROGRAM={0}")
    @ValueSource(strings = {"iTerm.app", "WezTerm", "ghostty"})
    @DisplayName("a terminal that shows OSC 9 receives one notification with the scope and the kind, and no bell")
    void allowedTerminalReceivesOneNotification(String program) throws Exception {
        var written = questionArrives(program, XTERM, true);

        var start = written.indexOf(OSC_9);
        assertTrue(start >= 0, written);
        var notification = written.substring(start + OSC_9.length(), written.indexOf(BEL, start));
        assertAll(
                            () -> assertEquals(1, count(written, OSC_9), written),
                            () -> assertEquals("plan " + plan + " asks a question", notification),
                            () -> assertFalse(withoutOsc(written).contains(BEL), written)
        );
    }

    @ParameterizedTest(name = "TERM_PROGRAM={0}, TERM={1}, terminal={2}")
    @CsvSource(nullValues = "-", value = {
                        "tmux, xterm-256color, true",
                        "vscode, xterm-256color, true",
                        "Apple_Terminal, xterm-256color, true",
                        "-, xterm-256color, true",
                        "iTerm.app, dumb, true",
                        "iTerm.app, dumb-color, true",
                        "iTerm.app, xterm-256color, false"})
    @DisplayName("every other terminal, the dumb rule and a pipe receive neither a notification nor a bell")
    void otherTerminalReceivesNothing(String program, String term, boolean tty) throws Exception {
        var written = questionArrives(program, term, tty);

        assertAll(
                            () -> assertFalse(written.contains(OSC_9), written),
                            () -> assertFalse(withoutOsc(written).contains(BEL), written)
        );
    }

    @Test
    @DisplayName("console.notify=false sends nothing on a terminal that shows notifications")
    void configuredOffSendsNothing() throws Exception {
        writeMachineConfig("{\"console\":{\"notify\":false}}");

        var written = questionArrives(ALLOWED_TERMINAL, XTERM, true);

        assertAll(
                            () -> assertFalse(written.contains(OSC_9), written),
                            () -> assertFalse(withoutOsc(written).contains(BEL), written),
                            () -> assertTrue(written.contains(plan), "the notice itself is still printed: " + written)
        );
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
                        "{\"console\":{\"notify\":true}}",
                        "{\"console\":{}}",
                        "{\"web\":{\"port\":7420}}",
                        "{\"console\":{\"notify\":\"false\"}}",
                        "{\"console\":[false]}",
                        "[false]",
                        "{\"console\":{\"notify\":fal"})
    @DisplayName("a configuration that sets the key to true, leaves it out or cannot be read keeps the default true")
    void otherConfigurationKeepsTheDefault(String config) throws Exception {
        writeMachineConfig(config);

        var written = questionArrives(ALLOWED_TERMINAL, XTERM, true);

        assertEquals(1, count(written, OSC_9), written);
    }

    @Test
    @DisplayName("a missing configuration file keeps the default true")
    void missingConfigurationKeepsTheDefault() throws Exception {
        var written = questionArrives(ALLOWED_TERMINAL, XTERM, true);

        assertEquals(1, count(written, OSC_9), written);
    }

    /**
     * Lets one question arrive at a console on the given terminal, through the console's event
     * handling, and answers every byte the terminal received.
     */
    private String questionArrives(String program, String term, boolean tty) throws IOException {
        var environment = environment(program);
        var rendered = new ByteArrayOutputStream();
        try (var terminal = new DumbTerminal("test", term, new ByteArrayInputStream(new byte[0]), rendered,
                                 StandardCharsets.UTF_8)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var context = new OperatorContext(environment, tempDir, tty, ClientEnvironment.capture(environment),
                                () -> terminal, null);
            var decision = "Q-" + Generators.integers(100, 999).next();

            new PmConsole(context).applyConsoleEvent("decision.opened", Map.of(
                                                    "event", "decision.opened",
                                                    "scope", Map.of("kind", "plan", "id", plan),
                                                    "data", Map.of("decision", Map.of(
                                                                        "id", decision, "subject", "plan " + plan, "blocks", "plan"))),
                                reader);
            terminal.writer().flush();
        }
        return rendered.toString(StandardCharsets.UTF_8);
    }

    private Map<String, String> environment(String program) {
        var environment = new HashMap<>(fixture.environment());
        if (program != null) {
            environment.put("TERM_PROGRAM", program);
        }
        return environment;
    }

    private void writeMachineConfig(String config) throws IOException {
        var path = new OperatorContext(fixture.environment(), tempDir).directFiles().machineConfigPath();
        Files.createDirectories(path.getParent());
        Files.writeString(path, config);
    }

    /** The text with every OSC sequence removed, so a bell that only ends a sequence is not counted. */
    private static String withoutOsc(String text) {
        return text.replaceAll("\u001B\\][^\u0007]*\u0007", "");
    }

    private static int count(String text, String needle) {
        int found = 0;
        int at = text.indexOf(needle);
        while (at >= 0) {
            found++;
            at = text.indexOf(needle, at + needle.length());
        }
        return found;
    }
}
