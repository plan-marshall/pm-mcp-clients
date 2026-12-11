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
import java.util.LinkedHashMap;
import java.util.Map;

import de.planmarshall.api.chat.ChatSubject;
import de.planmarshall.api.chat.ChatSubjectKind;
import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.chat.QueuedRevision;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@EnableGeneratorController
@DisplayName("ChatRevisionText")
class ChatRevisionTextTest {

    private static final String AFTER_TASK = "chat.applies.after_task";
    private static final String ON_START = "chat.applies.on_start";

    private static QueuedRevision revision(ChatSubjectKind kind, String id, boolean open, String applies) {
        var subject = new ChatSubject(kind, id);
        var chatId = "chat-" + Generators.letterStrings(4, 8).next();
        var turnId = "T-" + Generators.letterStrings(4, 8).next();
        var point = new MessageText(applies, "after_task".equals(applies.substring(applies.lastIndexOf('.') + 1))
                            ? Map.of("task_id", "TASK-4") : Map.of());
        return new QueuedRevision(chatId, turnId, subject, open, point);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
                        "en, Revision from the chat queued \u00b7 applies after TASK-4, h) chat",
                        "de, Revision aus dem Chat vorgemerkt \u00b7 gilt nach TASK-4, t) Chat"})
    @DisplayName("an open chat gives the way to it")
    void openChatGivesTheWay(String locale, String line, String way) {
        var text = ChatRevisionText.line(locale, revision(ChatSubjectKind.PLAN, "fix-relay", true, AFTER_TASK),
                            "fix-relay", "running");
        assertAll(
                            () -> assertTrue(text.contains(line), text),
                            () -> assertTrue(text.contains(way), text));
    }

    @Test
    @DisplayName("a revision that names no point keeps the unscheduled wording")
    void unscheduled() {
        var applies = new MessageText("chat.applies.unknown", Map.of());
        var text = ChatRevisionText.line("en",
                            new QueuedRevision("chat-1", "turn-3",
                                                new ChatSubject(ChatSubjectKind.PLAN, "fix-relay"), true, applies),
                            "fix-relay", "running");
        assertAll(
                            () -> assertTrue(text.contains("Revision from the chat queued"), text),
                            () -> assertFalse(text.contains("applies after"), text),
                            () -> assertFalse(text.contains("task_id"), text));
    }

    @Test
    @DisplayName("a task id that is present but null keeps the unscheduled wording")
    void nullTaskId() {
        var args = new LinkedHashMap<String, Object>();
        args.put("task_id", null);
        var planId = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
        var text = ChatRevisionText.line("en",
                            new QueuedRevision("chat-" + Generators.integers(1, 99).next(),
                                                "T-" + Generators.integers(1, 99).next(),
                                                new ChatSubject(ChatSubjectKind.PLAN, planId), true,
                                                new MessageText(AFTER_TASK, args)),
                            planId, "running");
        assertAll(
                            () -> assertTrue(text.contains("Revision from the chat queued"), text),
                            () -> assertFalse(text.contains("applies after"), text),
                            () -> assertFalse(text.contains("task_id"), text));
    }

    @Test
    @DisplayName("a revision the chat queued for the start keeps that point on a running plan")
    void queuedForTheStart() {
        var onStart = ChatRevisionText.line("en",
                            revision(ChatSubjectKind.PLAN, "fix-relay", true, ON_START), "fix-relay", "running");
        assertAll(
                            () -> assertTrue(onStart.contains("applies when fix-relay starts again"), onStart),
                            () -> assertFalse(onStart.contains("after TASK-4"), onStart));
    }

    @ParameterizedTest(name = "{0} -> on start: {1}")
    @CsvSource({
                        "running, false",
                        "pausing, false",
                        "paused, true",
                        "waiting, false",
                        "waiting_for_you, false",
                        "held, false"})
    @DisplayName("every plan state the runtime sends names when a task-bound revision applies")
    void appliesForEveryPlanState(String phaseState, boolean onStart) {
        var text = ChatRevisionText.line("en",
                            revision(ChatSubjectKind.PLAN, "fix-relay", true, AFTER_TASK), "fix-relay", phaseState);

        assertAll(
                            () -> assertEquals(onStart, text.contains("applies when fix-relay starts again"), text),
                            () -> assertEquals(!onStart, text.contains("applies after TASK-4"), text));
    }

    @Test
    @DisplayName("a plan whose state was not read keeps the revision's own point")
    void unreadStateKeepsThePoint() {
        var text = ChatRevisionText.line("en",
                            revision(ChatSubjectKind.PLAN, "fix-relay", true, AFTER_TASK), "fix-relay", null);

        assertAll(
                            () -> assertTrue(text.contains("applies after TASK-4"), text),
                            () -> assertFalse(text.contains("starts again"), text));
    }

    @Test
    @DisplayName("a state the runtime spells with other case is the state it names")
    void stateIsCaseInsensitive() {
        var paused = ChatRevisionText.line("en",
                            revision(ChatSubjectKind.PLAN, "fix-relay", true, AFTER_TASK), "fix-relay", "Paused");
        var spaced = ChatRevisionText.line("en",
                            revision(ChatSubjectKind.PLAN, "fix-relay", true, AFTER_TASK), "fix-relay", " paused ");

        assertAll(
                            () -> assertTrue(paused.contains("applies when fix-relay starts again"), paused),
                            () -> assertTrue(spaced.contains("applies when fix-relay starts again"), spaced));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"en, from the chat of Q-007", "de, aus dem Chat von Q-007"})
    @DisplayName("a decision's chat that ended names where the revision came from")
    void decisionOrigin(String locale, String origin) {
        var text = ChatRevisionText.line(locale,
                            revision(ChatSubjectKind.DECISION, "plans/fix-relay/decisions/Q-007", false, AFTER_TASK),
                            "fix-relay", "running");
        assertAll(
                            () -> assertTrue(text.contains(origin), text),
                            () -> assertFalse(text.contains("h) chat"), text));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"en, from an earlier chat", "de, aus einem fr\u00fcheren Chat"})
    @DisplayName("the plan's own chat that ended says it is from an earlier chat")
    void earlierChatOrigin(String locale, String origin) {
        var text = ChatRevisionText.line(locale, revision(ChatSubjectKind.PLAN, "fix-relay", false, AFTER_TASK),
                            "fix-relay", "running");
        assertAll(
                            () -> assertTrue(text.contains(origin), text),
                            () -> assertFalse(text.contains("h) chat"), text));
    }
}
