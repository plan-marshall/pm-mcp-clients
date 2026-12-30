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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * {@code --no-input} in {@code config} never asks: a choice the line does not answer ends the run with
 * exit code 3 and one line that names the option, a confirmation among them, which only {@code --yes}
 * answers ({@code doc/design/terminal-client/01-commands.adoc}, common options;
 * {@code 03-dialogues.adoc#no-input}). The terminal of every case holds answers typed ahead, so a
 * question that is asked all the same is answered and the run goes on.
 */
@DisplayName("config --no-input asks nothing and stops at the choice the line does not answer")
@EnableGeneratorController
class ConfigNoInputTest {

    private static final String MACHINE_SETTINGS = "/api/v1/machine/settings";
    private static final String SETTINGS = """
                        {"revision":4,
                         "aspects":[{"aspect":"language","step":1,"summary":"Deutsch, models English"}],
                         "language_interface":"en","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,"reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first","asking":"ask.key-points"},
                         "consents":[{"kind":"scan_harnesses","status":"remembered","remember":true,"channel":"terminal"}],
                         "credentials":[]}
                        """;
    private static final String APPLIED = "{\"applied\":true,\"conflict\":false,\"revision\":6}";
    private static final String CONFLICT = "{\"applied\":false,\"conflict\":true,\"revision\":5,\"current_value\":\"copy\"}";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    /** What the terminal shows: the questions, which the verb's own output does not hold. */
    private final ByteArrayOutputStream asked = new ByteArrayOutputStream();
    /** The bodies of the writes the runtime received. */
    private final List<String> writes = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    /** Serves the machine settings and answers each write with the next of the given bodies, the last one repeated. */
    private void machineSettings(String... answers) throws IOException {
        fixture.start((request, response) -> {
            if (!MACHINE_SETTINGS.equals(request.target())) {
                response.send(404, null, "");
            } else if ("GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else {
                var answer = answers[Math.min(writes.size(), answers.length - 1)];
                writes.add(request.bodyText());
                response.json(answer.equals(CONFLICT) ? 409 : 200, answer);
            }
        });
    }

    /** Runs the verb at an interactive terminal on which the given keys were typed ahead. */
    private int run(String typed, String... args) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()), () -> new DumbTerminal(input, asked), null);
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private String text() {
        return TestText.plain(out.toString());
    }

    private String questions() {
        return TestText.plain(asked.toString(StandardCharsets.UTF_8));
    }

    private boolean says(String line) {
        return text().lines().anyMatch(line::equals);
    }

    @Test
    @DisplayName("--no-input before the aspect holds for the aspect: config --no-input documents stops at --mode")
    void flagBeforeTheAspectHoldsForTheAspect() throws Exception {
        machineSettings(APPLIED);

        var code = run("2\n\n", "config", "--no-input", "documents");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Needs a choice: --mode copy|move|ask"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @ParameterizedTest(name = "config {0} --plan <id> --no-input")
    @CsvSource(delimiter = '|', textBlock = """
                        roles         | role.implement
                        providers     | provider.github
                        plan-defaults | landing
                        """)
    @DisplayName("the settings of a plan stop at their choice: nothing is asked and nothing is written")
    void planSettingsStopAtTheirChoice(String aspect, String setting) throws Exception {
        var plan = Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);
        var first = Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var second = Generators.letterStrings(9, 12).next().toLowerCase(Locale.ROOT);
        fixture.start((request, response) -> {
            if (!request.target().endsWith("/settings")) {
                response.send(404, null, "");
            } else if ("GET".equals(request.method())) {
                response.json(200, """
                                    {"plan_id":"%s","revision":7,"values":[
                                      {"aspect":"%s","value":"%s","origin":"project","choices":["%s","%s"]}]}
                                    """.formatted(plan, setting, first, first, second));
            } else {
                writes.add(request.bodyText());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":8}");
            }
        });

        var code = run("1\n2\n", "config", aspect, "--plan", plan, "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("The settings of " + plan + " need a choice; --no-input stops here."), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @Test
    @DisplayName("a withdrawal without --yes stops at its confirmation and names --yes")
    void withdrawalWithoutYesStopsAtItsConfirmation() throws Exception {
        machineSettings(APPLIED);

        var code = run("\n", "config", "consents", "--withdraw", "scan_harnesses", "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Withdraw \"look for harnesses\"?"), text()),
                            () -> assertTrue(says("Needs a choice: --yes"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @Test
    @DisplayName("a withdrawal with --yes is carried out without a question")
    void withdrawalWithYesIsCarriedOut() throws Exception {
        machineSettings(APPLIED);

        var code = run("", "config", "consents", "--withdraw", "scan_harnesses", "--no-input", "--yes");

        assertAll(
                            () -> assertEquals(0, code, text() + err),
                            () -> assertTrue(says("1 consent withdrawn; it is asked again the next time."), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(1, writes.size(), writes.toString()));
    }

    @Test
    @DisplayName("the list of the consents owes no choice: it is printed, nothing is asked, exit 0")
    void listOfConsentsOwesNoChoice() throws Exception {
        machineSettings(APPLIED);

        var code = run("1\n\n", "config", "consents", "--no-input");

        assertAll(
                            () -> assertEquals(0, code, text() + err),
                            () -> assertTrue(text().contains("look for harnesses"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @Test
    @DisplayName("a documents mode without --yes stops at its confirmation and names --yes: --mode answers the mode only")
    void modeWithoutYesStopsAtItsConfirmation() throws Exception {
        machineSettings(APPLIED);

        var code = run("\n", "config", "documents", "--mode", "move", "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Needs a choice: --yes"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @Test
    @DisplayName("a documents mode with --yes is applied again over a change made meanwhile, without a question")
    void modeWithYesIsAppliedAgainOverAConflict() throws Exception {
        machineSettings(CONFLICT, APPLIED);

        var code = run("k\n", "config", "documents", "--mode", "move", "--no-input", "--yes");

        assertAll(
                            () -> assertEquals(0, code, text() + err),
                            () -> assertTrue(text().contains("Changed meanwhile: it is now copy"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(2, writes.size(), writes.toString()));
    }
}
