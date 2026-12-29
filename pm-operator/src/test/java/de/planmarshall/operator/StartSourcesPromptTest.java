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

import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * PLAN-24 D5: the sources step of a start. Its prompt names every key it takes (TE-193), the keys
 * are the catalogue's letters of the interface language (TE-185), and the lesson source lists the
 * unclaimed lessons to choose from (TE-161).
 */
@EnableGeneratorController
@DisplayName("starting dialogue: the sources prompt, its keys and the lesson list")
class StartSourcesPromptTest {

    private static final String PROJECT = "pm-mcp-clients";
    private static final String GERMAN = "de_DE.UTF-8";
    private static final String NEWEST_LESSON = "Retire lessons when a plan lands";
    private static final String OLDER_LESSON = "Keep the lesson store append-only";

    private static String plan(String lang, String input) throws Exception {
        return StartTestSupport.runIn(lang, StandardScenarios.START_SOURCES, input, "plan", "add", "--project",
                            PROJECT).rendered();
    }

    private static String plan(String input) throws Exception {
        return plan("en_US.UTF-8", input);
    }

    /** The rendered text without its colours and with every wrap of the prompt taken back, so a row can be matched at any width. */
    private static String unwrapped(String rendered) {
        return rendered.replaceAll("\\u001B\\[[0-9;]*m", "").replaceAll("\\R(?=\\S\\) |\\? {3}\u203a)", "   ");
    }

    @Nested
    @DisplayName("the prompt")
    class Prompt {

        @Test
        @DisplayName("names the keys of the sources before any source exists, and offers no Continue (TE-193)")
        void namesItsKeysBeforeASource() throws Exception {
            var rendered = plan("q\n");

            assertAll(
                                () -> assertTrue(unwrapped(rendered).contains("d) Description   f) Documents   i) Issue"
                                                    + "   l) Lesson   c) Local changes   p) Pull request   q) leave   ?   › "), unwrapped(rendered)),
                                () -> assertFalse(rendered.contains("Continue"), rendered),
                                () -> assertFalse(rendered.contains("\n?  ›"), rendered));
        }

        @Test
        @DisplayName("names chat, Enter and remove with their keys once a source is stored")
        void namesItsKeysAfterASource() throws Exception {
            var description = Generators.letterStrings(8, 16).next();

            var rendered = plan("d\n" + description + "\n\nq\n");

            assertTrue(unwrapped(rendered).contains("Continue? [Enter]   d) Description   f) Documents   i) Issue   l) Lesson"
                                + "   c) Local changes   p) Pull request   h) Chat   x) remove one   q) leave   ?   › "), unwrapped(rendered));
        }

        @Test
        @DisplayName("offers the German letters, and each opens its own source (TE-185)")
        void germanLetters() throws Exception {
            var description = Generators.letterStrings(8, 16).next();

            var rendered = plan(GERMAN, "b\n" + description + "\n\nv\n");

            assertAll(
                                () -> assertTrue(unwrapped(rendered).contains("Weiter? [Enter]   b) Beschreibung   d) Dokumente   i) Issue"
                                                    + "   l) Lesson   a) Lokale Änderungen   p) Pull Request"
                                                    + "   t) Chat   x) entferne eine   v) verlassen   ?   › "), unwrapped(rendered)),
                                () -> assertTrue(rendered.contains(description), rendered),
                                () -> assertFalse(rendered.contains("nicht angeboten"), rendered));
        }

        @Test
        @DisplayName("the English letter of another source is no German key")
        void englishLetterIsNotGerman() throws Exception {
            var rendered = plan(GERMAN, "f\nv\n");

            assertTrue(rendered.contains("f wird hier nicht angeboten: b, d, i, l, a, p, v, ?"), rendered);
        }

        @Test
        @DisplayName("a source that waits for the operator offers the German letters of its acts")
        void germanPendingLetters() throws Exception {
            var rendered = StartTestSupport.runIn(GERMAN, StandardScenarios.START_ISSUE_FAILED, "e\nv\n", "plan",
                                "add", "--project", PROJECT, "--entry", "ent-3f9a2c41").rendered();

            assertAll(
                                () -> assertTrue(rendered.contains("e) entferne sie"), rendered),
                                () -> assertFalse(rendered.contains("r) entferne"), rendered),
                                () -> assertFalse(rendered.contains("e wird hier nicht angeboten"), rendered));
        }
    }

    @Nested
    @DisplayName("the lesson source")
    class LessonList {

        @Test
        @DisplayName("lists the unclaimed lessons, newest first, and a number adds that lesson (TE-161)")
        void listsAndAdds() throws Exception {
            var rendered = plan("l\n1\nq\n");

            var list = rendered.indexOf("Unclaimed lessons of pm-mcp-clients, newest first");
            assertAll(
                                () -> assertTrue(list >= 0, rendered),
                                () -> assertTrue(rendered.indexOf("1) " + NEWEST_LESSON) > list, rendered),
                                () -> assertTrue(rendered.indexOf("2) " + OLDER_LESSON)
                                                    > rendered.indexOf("1) " + NEWEST_LESSON), rendered),
                                () -> assertFalse(rendered.contains("Wire the cache with an ETag"),
                                                    "a claimed lesson is not listed: " + rendered),
                                () -> assertTrue(rendered.split(NEWEST_LESSON, -1).length - 1 >= 2,
                                                    "the chosen lesson is named again as the source: " + rendered));
        }

        @Test
        @DisplayName("an answer that is no number of the list is answered with what is offered, and b adds nothing")
        void notOfferedAndBack() throws Exception {
            var rendered = plan("l\n7\nb\nq\n");

            assertAll(
                                () -> assertTrue(rendered.contains("7 is not offered here: 1-2, b, q"), rendered),
                                () -> assertEquals(1, rendered.split(NEWEST_LESSON, -1).length - 1, rendered));
        }
    }
}
