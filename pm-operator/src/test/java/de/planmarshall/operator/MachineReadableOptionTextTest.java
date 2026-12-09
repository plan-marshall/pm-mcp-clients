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

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine;

/**
 * Every verb that declares {@code --json} names its option text by the one scheme
 * ({@code operator.json.option.<verb>}) and the operator's catalogue answers it in both languages.
 * The keys are read from the command line the operator itself builds, never from a second list.
 */
@DisplayName("the --json option's description text")
@EnableGeneratorController
class MachineReadableOptionTextTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (fixture != null) {
            fixture.close();
        }
    }

    @ParameterizedTest(name = "locale {0}")
    @ValueSource(strings = {"en_US.UTF-8", "de_DE.UTF-8"})
    @DisplayName("every verb's --json option declares the one scheme's key, and the catalogue resolves it")
    void everyJsonOptionDeclaresACatalogueKey(String language) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", language);
        var context = new OperatorContext(environment, tempDir, true);
        var commandLine = PmOperator.rootCommandLine(context, new PrintWriter(new StringWriter()),
                            new PrintWriter(new StringWriter()));

        var verbs = new ArrayList<CommandLine>();
        collectJsonVerbs(commandLine, verbs);
        assertFalse(verbs.isEmpty(), "no verb declares a --json option");

        List<Executable> checks = new ArrayList<>();
        for (var verb : verbs) {
            var name = verb.getCommandName();
            var option = verb.getCommandSpec().findOption("--json");
            var bundle = verb.getCommandSpec().resourceBundle();
            checks.add(() -> {
                assertNotNull(option, name + " carries no --json option");
                assertEquals("operator.json.option." + name, option.descriptionKey(),
                                    name + " names its option text outside the one scheme");
                assertNotNull(bundle, name + " carries no catalogue bundle");
                assertTrue(bundle.containsKey(option.descriptionKey()),
                                    name + " names a key the catalogue does not answer: "
                                                        + option.descriptionKey());
            });
        }
        assertAll(checks);
    }

    private static void collectJsonVerbs(CommandLine commandLine, List<CommandLine> verbs) {
        if (commandLine.getCommandSpec().findOption("--json") != null) {
            verbs.add(commandLine);
        }
        for (var subcommand : commandLine.getSubcommands().values()) {
            collectJsonVerbs(subcommand, verbs);
        }
    }
}
