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

import org.jspecify.annotations.Nullable;

import de.cuioss.test.generator.junit.EnableGeneratorController;

import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.AfterEach;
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
 * Leaving the console ({@code 04-console.adoc}, <em>Keys of the Console</em>;
 * {@code 05-transcripts-entry.adoc}, <em>Leaving with Open Questions</em>) and one {@code Ctrl+C}
 * for one reader ({@code 03-dialogues.adoc}, the keys of a dialogue), with the console running
 * against the mock runtime on a virtual terminal.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 120, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@DisplayName("Leaving the console")
class ConsoleLeavingTest {

    private static final String CTRL_C = "\u0003";
    private static final String STAYS_OPEN = "3 questions stay open; you can answer them in the web app."
                        + " exit or Ctrl+D again leaves.";
    /** The last line of the console's own commands in {@code help}: the command has run when it stands. */
    private static final String HELP_RAN = "leave the console (as Ctrl+D)";
    private static final String CTRL_C_HINT = "exit or Ctrl+D leaves the console";

    private @Nullable ConsoleSession session;

    @AfterEach
    void closeSession() throws Exception {
        if (session != null) {
            session.close();
        }
    }

    @Nested
    @DisplayName("with an open question")
    class WithAnOpenQuestion {

        @ParameterizedTest(name = "{0}, then {1}")
        @CsvSource({"exit, exit", "exit, Ctrl+D", "Ctrl+D, exit", "Ctrl+D, Ctrl+D"})
        @DisplayName("the first exit or Ctrl+D names what stays open and stays, the second leaves")
        void warnsOnceThenLeaves(String first, String second) throws Exception {
            var console = atThePrompt(StandardScenarios.FULLY_ONBOARDED);

            console.virtual().type(keys(first));
            console.awaitRaw(STAYS_OPEN);
            console.awaitPrompt();
            var stayed = !console.ended();
            console.virtual().type(keys(second));
            console.awaitEnd();

            assertAll(
                                () -> assertTrue(stayed, "the first one left the console"),
                                () -> assertEquals(1, ConsoleSession.count(console.virtual().rawOutput(), STAYS_OPEN)),
                                () -> assertEquals(0, console.exitCode())
            );
        }

        @Test
        @DisplayName("a command run in between starts the count again")
        void aCommandStartsTheCountAgain() throws Exception {
            var console = atThePrompt(StandardScenarios.FULLY_ONBOARDED);

            console.virtual().type(keys("exit"));
            console.awaitRaw(STAYS_OPEN);
            console.awaitPrompt();
            console.virtual().type("help\n");
            console.awaitRaw(HELP_RAN);
            console.awaitPrompt();
            console.virtual().type(keys("Ctrl+D"));
            console.awaitRaw(STAYS_OPEN, 2);
            console.awaitPrompt();
            var stayed = !console.ended();
            console.virtual().type(keys("exit"));
            console.awaitEnd();

            assertAll(
                                () -> assertTrue(stayed, "the exit after a command left without its warning"),
                                () -> assertEquals(2, ConsoleSession.count(console.virtual().rawOutput(), STAYS_OPEN)),
                                () -> assertEquals(0, console.exitCode())
            );
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"exit", "Ctrl+D"})
    @DisplayName("without an open question the console is left at once")
    void leavesAtOnceWithoutAnOpenQuestion(String key) throws Exception {
        var console = start(StandardScenarios.ONBOARDING);
        console.run();
        console.awaitScreen("Where do you want to set it up?");
        console.virtual().type("q\n");
        console.awaitPrompt();

        console.virtual().type(keys(key));
        console.awaitEnd();

        assertAll(
                            () -> assertFalse(console.virtual().rawOutput().contains("open; you can answer"),
                                                console.virtual().rawOutput()),
                            () -> assertEquals(0, console.exitCode())
        );
    }

    @Nested
    @DisplayName("one Ctrl+C is handled by one reader")
    class OneInterruptForOneReader {

        @Test
        @DisplayName("out of a dialogue it returns to the console's prompt, which prints no hint of its own")
        void dialogueInterruptLeavesThePromptAlone() throws Exception {
            var console = atThePrompt(StandardScenarios.FULLY_ONBOARDED);
            console.virtual().type("answer Q-007\n");
            console.awaitScreen("Rebase onto main? [Enter]");

            console.virtual().type(CTRL_C);
            console.awaitPrompt();
            console.virtual().type("help\n");
            console.awaitRaw(HELP_RAN);
            console.awaitPrompt();

            assertFalse(console.virtual().rawOutput().contains(CTRL_C_HINT),
                                "the prompt was interrupted too: " + console.virtual().rawOutput());
        }

        @Test
        @DisplayName("a Ctrl+C typed behind the one that left the dialogue reaches the prompt")
        void aSecondInterruptReachesThePrompt() throws Exception {
            var console = atThePrompt(StandardScenarios.FULLY_ONBOARDED);
            console.virtual().type("answer Q-007\n");
            console.awaitScreen("Rebase onto main? [Enter]");

            // The first ends the dialogue, the second is the copy of it a terminal hands on, and the
            // third is the operator's next key.
            console.virtual().type(CTRL_C + CTRL_C + CTRL_C);
            console.awaitRaw(CTRL_C_HINT);
            console.awaitPrompt();
            console.virtual().type("help\n");
            console.awaitRaw(HELP_RAN);
            console.awaitPrompt();

            var raw = console.virtual().rawOutput();
            assertEquals(1, ConsoleSession.count(raw, CTRL_C_HINT), raw);
        }

        @Test
        @DisplayName("at the empty prompt it prints the hint once")
        void promptInterruptPrintsTheHintOnce() throws Exception {
            var console = atThePrompt(StandardScenarios.FULLY_ONBOARDED);

            console.virtual().type(CTRL_C);
            console.awaitRaw(CTRL_C_HINT);
            console.awaitPrompt();
            console.virtual().type("help\n");
            console.awaitRaw(HELP_RAN);
            console.awaitPrompt();

            assertEquals(1, ConsoleSession.count(console.virtual().rawOutput(), CTRL_C_HINT),
                                console.virtual().rawOutput());
        }
    }

    private static String keys(String name) {
        return "Ctrl+D".equals(name) ? "\u0004" : name + "\n";
    }

    private ConsoleSession atThePrompt(String scenario) throws Exception {
        var console = start(scenario);
        console.run();
        console.awaitPrompt();
        return console;
    }

    private ConsoleSession start(String scenario) throws Exception {
        session = ConsoleSession.start(scenario);
        return session;
    }
}
