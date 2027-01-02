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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.util.List;

import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * The machine onboarding dialogue on a real pseudo-terminal (CLI-CC-S-01, CLI-UC-S-06), entered as
 * the design has it: the bare {@code pm-operator} on a machine that is not set up, answered with
 * {@code h} (here, in the terminal). {@code q} leaves the dialogue with nothing sent, an unknown
 * input re-asks, and the guided path steps through every state to {@code onboard.completed}; the
 * console stays open after each, and {@code exit} leaves it with {@code 0}.
 */
@EnableGeneratorController
@DisplayName("pm-operator onboarding dialogue on a real PTY")
@EnabledOnOs({OS.MAC, OS.LINUX})
class OnboardingDialogueIT {

    private static final String WHERE = "Where do you want to set it up?";

    private static final String PROMPT = "Set up this machine for plan-marshall";

    private record GuidedStep(String title, String input) {
    }

    /**
     * The guided walk: each step types its input and waits for its title.
     *
     * @param token the token typed where SonarCloud needs one
     * @return the steps from the first state to the completed setup
     */
    private static List<GuidedStep> guidedPath(String token) {
        return List.of(
                            new GuidedStep("Choose your languages", "\n"),
                            // The choices stand there at once: 2 marks English, and Enter records it.
                            new GuidedStep("Look for harnesses on this machine?", "2\n\n"),
                            new GuidedStep("Choose the harnesses to enrol", "y\n"),
                            new GuidedStep("Check whether the 2 chosen harnesses are logged in?", "\n"),
                            new GuidedStep("Enrol 2 harnesses", "y\n"),
                            new GuidedStep("Ask the harnesses for their models, and a model for advice?", "\n"),
                            new GuidedStep("Choose the models plans may use", "y\ny\n"),
                            new GuidedStep("Give every role a harness and a model", "\n"),
                            // One role is open: it gets a harness, a model and an effort before Enter accepts the rest.
                            new GuidedStep("Where this machine keeps its tokens", "e\n\n1\n1\n2\n\n"),
                            new GuidedStep("Check the macOS Keychain with a test entry?", "\n"),
                            new GuidedStep("Look for CLI tools and stored tokens?", "y\n"),
                            new GuidedStep("Choose what this machine works with", "y\n"),
                            // Enter records the providers that stand marked: both available ones.
                            new GuidedStep("SonarCloud needs a token", "\n"),
                            // The state asks for the token at once, with the echo off, and then what to do with it.
                            new GuidedStep("Token (not shown while you type)", ""),
                            new GuidedStep("Store and check it?", token + "\n"),
                            new GuidedStep("Check the providers with their tokens?", "\n"),
                            new GuidedStep("Check the providers with their tokens?", "y\n"),
                            new GuidedStep("How plans run on this machine", "\n"),
                            new GuidedStep("Review the setup of this machine", "\n"),
                            new GuidedStep("This machine is ready", "\n"));
    }

    /**
     * Opens the bare {@code pm-operator} and answers the entry's choice with {@code h}, so the
     * onboarding dialogue runs here.
     *
     * @param session the running session
     * @throws Exception if the entry or the dialogue's first frame is never drawn
     */
    private static void enterHere(PtySession session) throws Exception {
        assertTrue(session.awaitText(WHERE, DialogueHarness.TIMEOUT), session.rawOutput());
        DialogueHarness.type(session, "h\n");
        assertTrue(session.awaitText(PROMPT, DialogueHarness.TIMEOUT), session.rawOutput());
        assertTrue(session.awaitText("Begin with step 1", DialogueHarness.TIMEOUT), session.rawOutput());
    }

    @Test
    @DisplayName("q first: the dialogue leaves and sends nothing")
    void qFirstSendsNothing() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING);
             var session = harness.open()) {
            enterHere(session);

            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitText("Nothing was sent.", DialogueHarness.TIMEOUT), session.rawOutput());
            assertTrue(session.leaveConsole(DialogueHarness.TIMEOUT), session.rawOutput());

            assertEquals(0, session.exitCode(), session.rawOutput());
            harness.assertNoAct();
        }
    }

    @Test
    @DisplayName("an unknown input re-asks and sends nothing")
    void unknownInputReAsks() throws Exception {
        var unknown = Generators.letterStrings(3, 8).next();
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING);
             var session = harness.open()) {
            enterHere(session);

            DialogueHarness.type(session, unknown + "\nq\n");
            assertTrue(session.awaitText("Nothing was sent.", DialogueHarness.TIMEOUT), session.rawOutput());
            assertTrue(session.leaveConsole(DialogueHarness.TIMEOUT), session.rawOutput());

            // The re-ask is the dialogue's answer to the input it did not offer, drawn once. A
            // title redraw can repeat the frame title; only a re-ask says the input was rejected.
            assertEquals(1, DialogueHarness.times(session.rawOutput(), unknown + " is not offered here"),
                                session.rawOutput());
            harness.assertNoAct();
        }
    }

    @Test
    @DisplayName("the guided path: every state is rendered and the run completes")
    void mainPathCompletes() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING);
             var session = harness.open()) {
            enterHere(session);

            var token = Generators.letterStrings(12, 24).next();
            for (var step : guidedPath(token)) {
                DialogueHarness.type(session, step.input());
                assertTrue(session.awaitText(step.title(), DialogueHarness.TIMEOUT),
                                    step.title() + " never reached:\n" + session.rawOutput());
            }
            // The token is read with the echo off: nothing of it is drawn.
            assertFalse(session.rawOutput().contains(token), "the token was drawn");

            DialogueHarness.type(session, "n\n");
            assertTrue(session.leaveConsole(DialogueHarness.TIMEOUT), session.rawOutput());
            harness.assertAct("POST", "/api/v1/onboarding/step");
            assertSent(harness, token);
        }
    }

    /** The token reached the runtime as it was typed; neither side is named by a failure. */
    private static void assertSent(DialogueHarness harness, String token) throws IOException {
        assertEquals(1, harness.acts().stream().filter(act -> act.body().contains("\"token\":\"" + token + "\"")).count(),
                            "the typed token is in one act");
    }

    @Test
    @DisplayName("the token of a provider is not drawn on a dumb terminal either")
    void tokenIsNotDrawnOnADumbTerminal() throws Exception {
        var token = Generators.letterStrings(12, 24).next();
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING).goTo("providers.credentials");
             var session = harness.openDumb()) {
            assertTrue(session.awaitText("Where do you want to go on?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "h\n");
            assertTrue(session.awaitText("SonarCloud needs a token", DialogueHarness.TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("not shown while you type", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, token + "\n");
            assertTrue(session.awaitText("Store and check it?", DialogueHarness.TIMEOUT),
                                session.rawOutput().replace(token, "<token>"));
            DialogueHarness.type(session, "\n");

            assertTrue(session.awaitText("Check the providers with their tokens?", DialogueHarness.TIMEOUT),
                                session.rawOutput().replace(token, "<token>"));
            assertFalse(session.rawOutput().contains(token), "the token was drawn");
            assertSent(harness, token);
        }
    }

    @Test
    @DisplayName("Ctrl+C at the web consent on a dumb terminal leaves to the console's prompt, as at the question before it")
    void interruptAtTheWebConsentOnADumbTerminal() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING).goTo("onboard.summary");
             var session = harness.openDumb()) {
            assertTrue(session.awaitText("Where do you want to go on?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "h\n");
            assertTrue(session.awaitText("Review the setup of this machine", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "\n");
            InterruptDialogueIT.awaitPrompt(session, "Connect the web app?");

            session.send("\u0003");

            assertTrue(session.awaitConsolePrompt(DialogueHarness.TIMEOUT), session.rawOutput());
            assertTrue(session.leaveConsole(DialogueHarness.TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertFalse(session.rawOutput().contains("Web access on"), session.rawOutput());
        }
    }

    @Test
    @DisplayName("Ctrl+C on a dumb terminal leaves the entry's question, a step of the setup, and nothing of the console")
    void interruptsOnADumbTerminalKeepTheConsole() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING);
             var session = harness.openDumb()) {
            InterruptDialogueIT.awaitPrompt(session, "Where do you want to set it up?");
            session.send("\u0003");
            assertTrue(session.awaitConsolePrompt(DialogueHarness.TIMEOUT), session.rawOutput());

            InterruptDialogueIT.awaitPrompt(session, "pm \u203a");
            session.send("\u0003");
            InterruptDialogueIT.awaitPrompt(session, "exit or Ctrl+D leaves the console");

            DialogueHarness.type(session, "\n");
            InterruptDialogueIT.awaitPrompt(session, "Begin with step 1?");
            session.send("\u0003");

            assertTrue(session.awaitConsolePrompt(DialogueHarness.TIMEOUT), session.rawOutput());
            assertTrue(session.leaveConsole(DialogueHarness.TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertFalse(session.rawOutput().contains("^CLeft"), "a line of its own: " + session.rawOutput());
            harness.assertNoAct();
        }
    }

    @Test
    @DisplayName("Ctrl+D while a step works on a dumb terminal leaves at the next question")
    void endOfInputDuringAWaitLeavesAtTheNextPrompt() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING).goTo("providers.verify-consent");
             var session = harness.openDumb()) {
            assertTrue(session.awaitText("Where do you want to go on?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "h\n");
            assertTrue(session.awaitText("Check the providers with their tokens?", DialogueHarness.TIMEOUT), session.rawOutput());

            // The end of the input is typed behind the answer, so it stands there while the check runs.
            DialogueHarness.type(session, "y\n\u0004");

            assertTrue(session.awaitText("How plans run on this machine", DialogueHarness.TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("Left ", DialogueHarness.TIMEOUT), session.rawOutput());
            assertEquals(1, harness.acts().size(), "only the consent was sent: " + harness.acts());
        }
    }

    @Test
    @DisplayName("onboard is no verb: the binary reports it as unknown with exit 2")
    void onboardIsUnknown() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.ONBOARDING);
             var session = harness.open("onboard")) {
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            assertEquals(2, session.exitCode(), session.rawOutput());
            harness.assertNoAct();
        }
    }
}
