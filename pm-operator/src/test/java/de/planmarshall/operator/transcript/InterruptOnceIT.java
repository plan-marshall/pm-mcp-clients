/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.transcript;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * One {@code Ctrl+C} is handled by one reader ({@code 03-dialogues.adoc}, the keys of a dialogue):
 * the read it was typed at is ended, and the reader behind it is not interrupted a second time.
 * A second reader takes over at once after the decision's chat, which returns to the decision
 * prompt, after a dialogue inside the console, which returns to the console's prompt, and at that
 * prompt itself.
 *
 * <p>The cases run on a real pseudo-terminal because the second handling needs the system terminal:
 * the line reader reads it in raw mode without the kernel's signal keys, so JLine's input stream
 * finds {@code Ctrl+C} itself, raises the interrupt and still hands the byte on. When the interrupt
 * ends the read before the byte is taken, the byte stays in the input and the next reader takes it
 * for a second {@code Ctrl+C}. Which of the two is first depends on timing, so each case is
 * repeated.
 */
@DisplayName("One Ctrl+C leaves one dialogue")
@EnabledOnOs({OS.MAC, OS.LINUX})
class InterruptOnceIT {

    private static final String INTERRUPT = "\u0003";
    private static final int REPETITIONS = 5;
    private static final String HELD_DECISION = "Answer once the proposal is accepted or rejected.";
    private static final String CONSOLE_HINT = "exit or Ctrl+D leaves the console";
    /** The last line the console prints before its first prompt. */
    private static final String CONSOLE_READY = "Type plans or tui to open the full-screen overview.";
    /** The last of the console's own commands in {@code help}: the command has run when it stands. */
    private static final String HELP_RAN = "leave the console (as Ctrl+D)";

    @RepeatedTest(REPETITIONS)
    @DisplayName("in a decision's chat it leaves the chat and stays at the held decision prompt")
    void chatInterruptStaysAtTheDecision() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.FULLY_ONBOARDED);
             var session = harness.open("answer", "Q-007")) {
            InterruptDialogueIT.awaitPrompt(session, "h) chat");
            DialogueHarness.type(session, "h\n");
            InterruptDialogueIT.awaitPrompt(session, "Proposed change");

            DialogueHarness.type(session, INTERRUPT);
            InterruptDialogueIT.awaitPrompt(session, HELD_DECISION);
            var exitAtTheDecision = session.exitCode();
            DialogueHarness.type(session, "l\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            assertAll(
                                () -> assertNull(exitAtTheDecision, "the decision prompt was interrupted too:\n"
                                                    + session.rawOutput()),
                                () -> assertEquals(0, session.exitCode(), session.rawOutput())
            );
            assertNoAnswer(harness);
        }
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("in the onboarding it returns to the console's prompt, which prints no hint of its own")
    void onboardingInterruptReturnsToThePromptOnly() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING);
             var session = harness.open()) {
            InterruptDialogueIT.awaitPrompt(session, "Where do you want to set it up?");
            DialogueHarness.type(session, "h\n");
            InterruptDialogueIT.awaitPrompt(session, "Set up this machine for plan-marshall");

            DialogueHarness.type(session, INTERRUPT);
            InterruptDialogueIT.awaitPrompt(session, "pm \u203a");
            var atThePrompt = session.rawOutput();
            assertTrue(session.leaveConsole(DialogueHarness.TIMEOUT), session.rawOutput());

            assertAll(
                                () -> assertFalse(atThePrompt.contains(CONSOLE_HINT),
                                                    "the console's prompt was interrupted too:\n" + atThePrompt),
                                () -> assertEquals(1, atThePrompt.split("Left ", -1).length - 1,
                                                    "one line says that a dialogue was left:\n" + atThePrompt),
                                () -> assertTrue(atThePrompt.contains("Left Set up this machine for plan-marshall. "
                                                                        + "Nothing was sent. Enter continues the setup."),
                                                    "the operator is told what was left:\n" + atThePrompt),
                                () -> assertFalse(atThePrompt.contains("Type plans or tui"),
                                                    "no hint about the full screen after a dialogue:\n" + atThePrompt),
                                () -> assertEquals(0, session.exitCode(), session.rawOutput())
            );
            harness.assertNoAct();
        }
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("in a decision the console opened it returns to the console's prompt, which prints no hint")
    void consoleDecisionInterruptReturnsToThePromptOnly() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.FULLY_ONBOARDED);
             var session = harness.open()) {
            InterruptDialogueIT.awaitPrompt(session, CONSOLE_READY);
            DialogueHarness.type(session, "answer Q-007\n");
            InterruptDialogueIT.awaitPrompt(session, "w) in my own words");

            DialogueHarness.type(session, INTERRUPT);
            InterruptDialogueIT.awaitPrompt(session, CONSOLE_READY);
            DialogueHarness.type(session, "help\n");
            InterruptDialogueIT.awaitPrompt(session, HELP_RAN);
            var afterHelp = session.rawOutput();
            leave(session);

            assertAll(
                                () -> assertFalse(afterHelp.contains(CONSOLE_HINT),
                                                    "the console's prompt was interrupted too:\n" + afterHelp),
                                () -> assertEquals(0, session.exitCode(), session.rawOutput())
            );
            assertNoAnswer(harness);
        }
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("at the console's empty prompt it prints the hint once")
    void promptInterruptPrintsTheHintOnce() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.FULLY_ONBOARDED);
             var session = harness.open()) {
            InterruptDialogueIT.awaitPrompt(session, CONSOLE_READY);

            DialogueHarness.type(session, INTERRUPT);
            InterruptDialogueIT.awaitPrompt(session, CONSOLE_HINT);
            DialogueHarness.type(session, "help\n");
            InterruptDialogueIT.awaitPrompt(session, HELP_RAN);
            var afterHelp = session.rawOutput();
            leave(session);

            assertAll(
                                () -> assertEquals(1, DialogueHarness.times(afterHelp, CONSOLE_HINT), afterHelp),
                                () -> assertEquals(0, session.exitCode(), session.rawOutput())
            );
        }
    }

    /**
     * The interrupt answered nothing: opening the chat and the console's own entry are acts of
     * their own, an answer to the decision is not among them.
     */
    private static void assertNoAnswer(DialogueHarness harness) throws Exception {
        var answers = harness.acts().stream().filter(act -> act.path().endsWith("/answer") || act.path().endsWith("/answers")).toList();
        assertTrue(answers.isEmpty(), "the interrupt sent an answer: " + answers);
    }

    /** Leaves the console: with questions open the first {@code exit} names them, the second leaves. */
    private static void leave(PtySession session) throws Exception {
        assertTrue(session.leaveConsole(DialogueHarness.TIMEOUT), session.rawOutput());
    }
}
