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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@EnableGeneratorController
@DisplayName("pm-operator completion")
class CompletionCommandTest {

    @TempDir
    Path tempDir;

    private record Run(int exitCode, String out, String err) {
    }

    private Run run(String... args) {
        var environment = Map.<String, String>of("LANG", "en_US.UTF-8");
        var context = new OperatorContext(environment, tempDir, false,
                            ClientEnvironment.capture(environment));
        var out = new StringWriter();
        var err = new StringWriter();
        var code = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
        return new Run(code, out.toString(), err.toString());
    }

    @Test
    @DisplayName("prints a bash completion script that passes bash -n")
    void bashScript() throws Exception {
        var run = run("completion", "bash");

        assertEquals(0, run.exitCode(), run.err());
        assertTrue(run.out().contains("pm-operator"), run.out());
        assertTrue(run.out().contains("_complete_pm-operator"), run.out());
        assertTrue(run.out().contains("complete -F _complete_pm-operator"), run.out());

        var syntax = syntaxCheck("bash", run.out());
        assertEquals(0, syntax, "bash -n refused the generated script");
    }

    @Test
    @DisplayName("prints the zsh preamble and the script; zsh -n when zsh is installed")
    void zshScript() throws Exception {
        var run = run("completion", "zsh");

        assertEquals(0, run.exitCode(), run.err());
        assertTrue(run.out().startsWith("#compdef pm-operator\nautoload -U +X bashcompinit && bashcompinit\n"),
                            run.out());
        assertTrue(run.out().contains("_complete_pm-operator"), run.out());
        var bash = run("completion", "bash");
        assertNotEquals(bash.out(), run.out());
        assertTrue(run.out().endsWith(bash.out()), "the zsh script is the bash script plus the preamble");

        if (zshAvailable()) {
            assertEquals(0, syntaxCheck("zsh", run.out()), "zsh -n refused the generated script");
        }
    }

    @Test
    @DisplayName("refuses a shell it does not know")
    void unknownShell() {
        var run = run("completion", "fish");

        assertNotEquals(0, run.exitCode());
        assertFalse(run.err().isBlank());
        assertTrue(TestText.plain(run.err()).contains("fish"), run.err());
    }

    private static boolean zshAvailable() {
        try {
            var process = new ProcessBuilder("zsh", "--version").redirectErrorStream(true).start();
            process.getInputStream().readAllBytes();
            return process.waitFor() == 0;
        } catch (IOException _) {
            return false;
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static int syntaxCheck(String shell, String script) throws Exception {
        assumeTrue("bash".equals(shell) || zshAvailable(), "zsh is not installed");
        var process = new ProcessBuilder(List.of(shell, "-n")).redirectErrorStream(true).start();
        try (var in = process.getOutputStream()) {
            in.write(script.getBytes(StandardCharsets.UTF_8));
        }
        process.getInputStream().readAllBytes();
        return process.waitFor();
    }
}
