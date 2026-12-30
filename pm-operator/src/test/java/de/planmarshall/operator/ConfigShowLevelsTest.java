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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine;

/**
 * {@code config show} names, below each block, a command its verb takes: the level of the block
 * where the aspect's command has it, otherwise the nearest level it has, which the line then names
 * ({@code 02-levels.adoc#origins}). A machine read that fails beside the block leaves the rows
 * without the replaced value, never the verb without its output.
 */
@EnableGeneratorController
@DisplayName("config show: the command of a block, and the machine's values beside it")
class ConfigShowLevelsTest {

    /** One key of every aspect, and one key no aspect owns. */
    private static final String EVERY_ASPECT = """
                        [{"key":"language.interface","value":"en","origin":"machine","revision":1},
                         {"key":"harness.default","value":"claude","origin":"machine","revision":1},
                         {"key":"models.allowed","value":"claude:sonnet","origin":"machine","revision":1},
                         {"key":"credentials.store","value":"file","origin":"machine","revision":1},
                         {"key":"providers.ci","value":"github","origin":"machine","revision":1},
                         {"key":"plan_defaults.method","value":"method.test-first","origin":"machine","revision":1},
                         {"key":"roles","value":"architect","origin":"machine","revision":1},
                         {"key":"sources.documents_mode","value":"ask","origin":"machine","revision":1},
                         {"key":"cleanup.plans_after_days","value":30,"origin":"machine","revision":1},
                         {"key":"web.port","value":7420,"origin":"machine","revision":4}]
                        """;

    private static final String OVERRIDING = """
                        [{"key":"plan_defaults.landing","value":"landing.pull-request","origin":"project",
                          "overrides":"machine","revision":2}]
                        """;

    @TempDir
    Path tempDir;

    private final String id = "id-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        fixture.close();
    }

    private OperatorContext context() {
        return new OperatorContext(fixture.environment(), tempDir, true);
    }

    private int execute(String... args) {
        return PmOperator.execute(context(), new PrintWriter(out), new PrintWriter(err), args);
    }

    private FakeRuntimeServer serveEveryAspect() throws IOException {
        return fixture.start((request, response) -> {
            if (request.target().startsWith("/api/v1/config")) {
                response.json(200, EVERY_ASPECT);
            } else {
                response.send(404, null, "");
            }
        });
    }

    /** @return the lines that name a command, in the order of the blocks */
    private List<String> changeLines() {
        return out.toString().lines().filter(line -> line.startsWith("Change")).toList();
    }

    @ParameterizedTest(name = "config show {0} {1} <id>")
    @CsvSource(delimiter = '|', value = {
                        "documents|--project|Change at the machine level: pm-operator config documents",
                        "harnesses|--project|Change at the machine level: pm-operator config harnesses",
                        "credentials|--plan|Change at the machine level: pm-operator config credentials",
                        "documents|--plan|Change at the machine level: pm-operator config documents",
                        "language|--plan|Change at the project level: pm-operator config language --project <project_id>",
                        "models|--plan|Change at the project level: pm-operator config models --project <project_id>",
                        "cleanup|--plan|Change at the project level: pm-operator config cleanup --project <project_id>"})
    @DisplayName("an aspect whose command has no such level names the nearest level it has, and the command for that")
    void namesTheLevelTheCommandHas(String aspect, String level, String expected) throws Exception {
        serveEveryAspect();

        int code = execute("config", "show", aspect, level, id);

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertEquals(List.of(expected), changeLines(), out.toString()));
    }

    @ParameterizedTest(name = "config show {0} {1} <id>")
    @CsvSource(delimiter = '|', value = {
                        "language|--project|config language --project",
                        "cleanup|--project|config cleanup --project",
                        "roles|--plan|config roles --plan",
                        "providers|--plan|config providers --plan",
                        "plan-defaults|--plan|config plan-defaults --plan"})
    @DisplayName("an aspect whose command has the level names it with the id, as before")
    void keepsTheLevelTheCommandHas(String aspect, String level, String command) throws Exception {
        serveEveryAspect();

        int code = execute("config", "show", aspect, level, id);

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertEquals(List.of("Change: pm-operator " + command + " " + id), changeLines(), out.toString()));
    }

    @ParameterizedTest(name = "config show {0} <id>")
    @ValueSource(strings = {"--project", "--plan"})
    @DisplayName("every command a block names is one its verb takes: no option it does not have, and none it hides")
    void everyNamedCommandIsTaken(String level) throws Exception {
        serveEveryAspect();

        int code = execute("config", "show", level, id);

        var refused = new ArrayList<String>();
        for (var line : changeLines()) {
            var words = line.substring(line.indexOf("pm-operator ") + "pm-operator ".length())
                                .replace("<project_id>", id).replace("<key> <value>", "web.port 7421").split(" ");
            var root = PmOperator.rootCommandLine(context(), new PrintWriter(new StringWriter()),
                                new PrintWriter(new StringWriter()));
            try {
                var parsed = root.parseArgs(words);
                while (parsed.hasSubcommand()) {
                    parsed = parsed.subcommand();
                }
                parsed.matchedOptions().stream().filter(CommandLine.Model.OptionSpec::hidden)
                                    .forEach(option -> refused.add(line + ": " + option.longestName() + " is hidden"));
            } catch (CommandLine.ParameterException e) {
                refused.add(line + ": " + e.getMessage());
            }
        }
        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertEquals(10, changeLines().size(), out.toString()),
                            () -> assertEquals(List.of(), refused));
    }

    @Test
    @DisplayName("at the machine level no line names a level: each command is the aspect's own")
    void machineLevelNamesNoLevel() throws Exception {
        serveEveryAspect();

        int code = execute("config", "show");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertEquals(10, changeLines().size(), out.toString()),
                            () -> assertTrue(changeLines().stream().allMatch(line -> line.startsWith("Change: pm-operator config ")),
                                                out.toString()),
                            () -> assertFalse(out.toString().contains("--p"), out.toString()));
    }

    @Test
    @DisplayName("the German line names the level too")
    void germanLineNamesTheLevel() throws Exception {
        serveEveryAspect();
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de_DE.UTF-8");
        var german = new OperatorContext(environment, tempDir, true);

        int code = PmOperator.execute(german, new PrintWriter(out), new PrintWriter(err), "config", "show", "documents",
                            "--project", id);

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(out.toString().lines().toList().contains(
                                                "\u00c4ndern auf der Ebene der Maschine: pm-operator config documents"), out.toString()));
    }

    @Test
    @DisplayName("a machine read that breaks off beside a project's values leaves the row with the level alone")
    void brokenMachineReadKeepsTheOutput() throws Exception {
        var server = fixture.start((request, response) -> {
            if (("/api/v1/config?project=" + id).equals(request.target())) {
                response.json(200, OVERRIDING);
            } else {
                // The connection ends without an answer: the transport of the second read fails.
                throw new IOException("closed before the answer");
            }
        });

        int code = execute("config", "show", "plan-defaults", "--project", id);

        var row = out.toString().lines().filter(line -> line.startsWith("  Landing")).findFirst().orElse(null);
        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertEquals(2, server.requests().size(), server.requests().toString()),
                            () -> assertNotNull(row, out.toString() + err),
                            () -> assertTrue(row != null && row.endsWith("project   overrides machine"), out.toString()),
                            () -> assertEquals(List.of("Change: pm-operator config plan-defaults --project " + id),
                                                changeLines(), out.toString()));
    }
}
