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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.stream.IntStream;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * What a real terminal shows at an open prompt when something else happens there: a line of the
 * stream arrives, a text of several lines is pasted, or a line with wide characters passes the right
 * edge ({@code doc/design/terminal-client/04-console.adoc#line-editor}).
 */
@EnableGeneratorController
@DisplayName("pm-operator open prompt on a real PTY")
@EnabledOnOs({OS.MAC, OS.LINUX})
class OpenPromptIT {

    private static final String PLAN = "fix-relay";
    private static final String PASTE_START = "\u001B[200~";
    private static final String PASTE_END = "\u001B[201~";

    @Test
    @DisplayName("a notice stands above the open question, and the question is drawn again below it")
    void noticeStandsAboveTheOpenQuestion() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK);
             var session = harness.open("plan", "chat", PLAN)) {
            assertTrue(session.awaitText("Accept?", DialogueHarness.TIMEOUT), session.rawOutput());

            var broadcast = harness.send(HttpRequest.json("POST", "/mock/broadcast",
                                "{\"event\":\"instance.changed\",\"data\":{\"instance_version\":9},\"mock\":{\"plan_id\":\""
                                                    + PLAN + "\",\"cause\":\"replan\"}}"));
            assertEquals(200, broadcast.status(), broadcast.bodyText());

            var drawn = session.awaitScreen(screen -> {
                var lines = screen.lines();
                var notice = rowOf(lines, "version 9: re-planned");
                var question = rowOf(lines, "Accept? [Enter]");
                return notice >= 0 && lines.get(notice).startsWith("  – ") && question > notice;
            }, DialogueHarness.TIMEOUT);
            assertTrue(drawn.isPresent(), session.screenText());
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());
        }
    }

    @Test
    @DisplayName("each line of a pasted text stands whole behind its prompt mark")
    void pastedLinesStandWhole() throws Exception {
        var word = Generators.letterStrings(8, 14);
        var lines = List.of(word.next(), word.next(), word.next());
        try (var harness = DialogueHarness.start(StandardScenarios.PROJECTS_AND_START);
             var session = openPlanAdd(harness)) {
            toDescription(session);

            DialogueHarness.type(session, PASTE_START + String.join("\r", lines) + PASTE_END);
            assertTrue(session.awaitText(lines.getLast(), DialogueHarness.TIMEOUT), session.rawOutput());
            var pasted = session.screenText();
            DialogueHarness.type(session, "\n\n");

            assertTrue(session.awaitText("Continue?", DialogueHarness.TIMEOUT), session.rawOutput());
            var screen = session.screen().lines();
            assertAll(lines.stream().map(line -> () -> assertTrue(
                                screen.stream().anyMatch(row -> row.stripTrailing().equals("Description   q) leave   ?   › " + line)
                                                    || row.stripTrailing().equals("   › " + line)),
                                line + " in\n" + session.screenText() + "\nafter the paste:\n" + pasted + session.rawOutput())));
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());
        }
    }

    @Test
    @DisplayName("a line with wide characters is broken where the row is full, with nothing torn or lost")
    void wideCharactersTakeTwoCells() throws Exception {
        // Each of them takes two cells of the row, the last as a surrogate pair.
        var wide = Generators.fixedValues("日", "本", "語", "漢", "字", "中", "文", "🙂");
        var typed = wide.next() + wide.next() + wide.next() + wide.next() + " " + IntStream.range(0, 24).mapToObj(_ -> Generators.letterStrings(4, 6).next())
                            .reduce((left, right) -> left + " " + right).orElseThrow();
        try (var harness = DialogueHarness.start(StandardScenarios.PROJECTS_AND_START);
             var session = openPlanAdd(harness)) {
            toDescription(session);

            DialogueHarness.type(session, typed);

            var shown = session.awaitScreen(screen -> withoutSpaces(String.join("", screen.lines())).contains(withoutSpaces(typed)),
                                DialogueHarness.TIMEOUT);
            assertTrue(shown.isPresent(), session.screenText() + "\n" + session.rawOutput());
            DialogueHarness.type(session, "\n\n");
            assertTrue(session.awaitText("Continue?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());
        }
    }

    private static PtySession openPlanAdd(DialogueHarness harness) throws Exception {
        return harness.open("plan", "add", "--project", "pm-mcp-clients");
    }

    /** Goes to the description of the new plan; the caller holds the session, and closes it when this fails. */
    private static void toDescription(PtySession session) throws Exception {
        assertTrue(session.awaitText("d) Description", DialogueHarness.TIMEOUT), session.rawOutput());
        DialogueHarness.type(session, "d\n");
        awaitRow(session, "Description (an empty line ends it)", "Description   q) leave   ?   ›");
    }

    /** Waits until the reader has drawn its prompt below the given text: what is typed earlier is echoed by the terminal itself. */
    private static void awaitRow(PtySession session, String above, String last) throws InterruptedException {
        var drawn = session.awaitScreen(screen -> {
            var text = String.join("\n", screen.lines()).stripTrailing();
            return text.contains(above) && text.lines().toList().getLast().strip().equals(last);
        }, DialogueHarness.TIMEOUT);
        assertTrue(drawn.isPresent(), session.rawOutput());
    }

    /** What stands on the screen without its spaces: a row that ends in one, or is broken at one, reads the same. */
    private static String withoutSpaces(String text) {
        return text.replaceAll("\\s", "");
    }

    private static int rowOf(List<String> rows, String text) {
        for (int row = rows.size() - 1; row >= 0; row--) {
            if (rows.get(row).contains(text)) {
                return row;
            }
        }
        return -1;
    }
}
