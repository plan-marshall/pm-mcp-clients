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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;

import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * End-to-end PTY integration test for the decision's chat
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc#t-decision-chat}): the key opens
 * the chat with the decision as its scope in both languages, and leaving it while a proposal is open
 * holds the decision's answers under {@code operator.decision.chat_wait}.
 */
@EnableGeneratorController
@DisplayName("pm-operator decision chat on a real PTY")
@EnabledOnOs({OS.MAC, OS.LINUX})
class DecisionChatIT {

    @Test
    @DisplayName("h opens the decision's chat with the decision as its scope, in en and de")
    void decisionChatInEnglishAndGerman() throws Exception {
        // The mock routes Q-007's chat to replan (fix-relay/Q-007, C-0005); the client shows the role
        // the runtime routed, never one it invents.
        try (var harness = DialogueHarness.start(StandardScenarios.FULLY_ONBOARDED);
             var session = harness.open("answer", "Q-007")) {
            assertTrue(session.awaitText("h) chat", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "h\n");
            assertTrue(session.awaitText("Chat \u00b7 fix-relay \u00b7 with replan \u00b7 decision Q-007",
                                DialogueHarness.TIMEOUT), session.rawOutput());
            // A key typed before the read-back is complete is held and answers nothing.
            assertTrue(session.awaitText("r) reject   q) leave   ?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitText("Answer once the proposal is accepted or rejected.",
                                DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "l\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());
        }
        try (var harness = DialogueHarness.start(StandardScenarios.FULLY_ONBOARDED);
             var session = harness.openWithLocale("de_DE.UTF-8", "answer", "Q-007")) {
            assertTrue(session.awaitText("t) Chat", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "t\n");
            assertTrue(session.awaitText("Chat \u00b7 fix-relay \u00b7 mit replan \u00b7 Entscheidung Q-007",
                                DialogueHarness.TIMEOUT), session.rawOutput());
            // A key typed before the read-back is complete is held and answers nothing.
            assertTrue(session.awaitText("l) lehne ab   v) verlassen   ?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "v\n");
            assertTrue(session.awaitText("Antworte, sobald der Vorschlag angenommen oder abgelehnt ist.",
                                DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "s\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());
        }
    }

    @Test
    @DisplayName("leaving the chat with its proposal open holds the decision's answers")
    void decisionHeldWhileTheProposalIsOpen() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.FULLY_ONBOARDED);
             var session = harness.open("answer", "Q-007")) {
            assertTrue(session.awaitText("h) chat", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "h\n");
            assertTrue(session.awaitText("Proposed change", DialogueHarness.TIMEOUT), session.rawOutput());
            // A key typed before the read-back is complete is held and answers nothing.
            assertTrue(session.awaitText("r) reject   q) leave   ?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitText("Answer once the proposal is accepted or rejected.",
                                DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "l\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
    }
}
