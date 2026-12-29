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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * End-to-end PTY tests for what the terminal chat knows and shows ({@code PLAN-139} D5) against the
 * mock runtime: the knows line and the starters at open, {@code older} at the newest page, and a
 * folded notice with {@code changes}. The status lines of an act the role names are the claim of
 * {@code WorkChatDialogueTest}, in memory.
 */
@DisplayName("pm-operator chat knows, older and folded notices")
@EnabledOnOs({OS.MAC, OS.LINUX})
class ChatKnowsIT {

    private static final String PLAN_SEEDED = "fix-relay";
    private static final String PLAN_EMPTY_CHAT = "relay-auth-v2";

    @Test
    @DisplayName("opens with the knows line and the starters for the scope")
    void knowsLineAndStarters() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK);
             var session = harness.open("plan", "chat", PLAN_EMPTY_CHAT)) {
            assertTrue(session.awaitText("replan knows:", DialogueHarness.TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("Ask replan about the whole plan.", DialogueHarness.TIMEOUT),
                                session.rawOutput());
            assertTrue(session.awaitText("1) What is the riskiest open task?", DialogueHarness.TIMEOUT),
                                session.rawOutput());
            assertTrue(session.awaitText("2) Propose an additional test.", DialogueHarness.TIMEOUT),
                                session.rawOutput());
            assertTrue(session.awaitText("3) Why is it in this phase?", DialogueHarness.TIMEOUT),
                                session.rawOutput());
            assertTrue(session.awaitText("you   \u203a", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                () -> assertTrue(harness.acts().stream()
                                                                        .noneMatch(act -> "POST".equals(act.method())
                                                                                            && act.path().endsWith("/chat/turns")),
                                                    harness.acts().toString()));
        }
    }

    @Test
    @DisplayName("older at the newest page says this is the beginning of the chat and sends nothing")
    void olderAtTheBeginning() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK);
             var session = harness.open("plan", "chat", PLAN_SEEDED)) {
            assertTrue(session.awaitText("Accept?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "r\n");
            assertTrue(session.awaitText("you   \u203a", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "older\n");
            assertTrue(session.awaitText("This is the beginning of the chat.", DialogueHarness.TIMEOUT),
                                session.rawOutput());
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                () -> assertTrue(harness.acts().stream()
                                                                        .noneMatch(act -> "POST".equals(act.method())
                                                                                            && act.path().endsWith("/chat/turns")),
                                                    harness.acts().toString()));
        }
    }

    @Test
    @DisplayName("the notices of the subject fold while the chat is open and changes prints them")
    void foldedNoticeAndChanges() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK);
             var session = harness.open("plan", "chat", PLAN_EMPTY_CHAT)) {
            assertTrue(session.awaitText("you   \u203a", DialogueHarness.TIMEOUT), session.rawOutput());
            for (int index = 1; index <= 4; index++) {
                assertEquals(200, harness.send(HttpRequest.json("POST", "/mock/broadcast",
                                    "{\"event\":\"task.ended\",\"data\":{},\"mock\":{\"plan_id\":\"" + PLAN_EMPTY_CHAT
                                                        + "\",\"task_id\":\"TASK-" + index
                                                        + "\",\"status\":\"done\"}}")).status());
            }
            assertTrue(session.awaitText("changes shows them", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "changes\n");
            assertTrue(session.awaitText("TASK-1 done", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
    }
}
