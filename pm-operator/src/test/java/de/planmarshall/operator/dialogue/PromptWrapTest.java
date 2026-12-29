/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A prompt is broken between its segments only, and the mark the operator types behind is never
 * left alone on a row ({@code doc/design/terminal-client/03-dialogues.adoc#frame}; TE-187). The
 * prompts of the catalogue are the expectation and stay literal; a segment that stands for any text
 * of its width is generated.
 */
@EnableGeneratorController
@DisplayName("PromptWrap breaks a prompt between its keys")
class PromptWrapTest {

    private static final String NL = System.lineSeparator();

    /** A segment of the given width whose text the wrap only measures. */
    private static String letters(int length) {
        return Generators.letterStrings(length, length).next();
    }

    @Test
    @DisplayName("a prompt that fits stays one row")
    void fittingPromptIsUnchanged() {
        var prompt = "Decide? [Enter]   b) back   ?   › ";

        assertEquals(prompt, PromptWrap.betweenKeys(prompt, 80));
    }

    @Test
    @DisplayName("a row that is too long breaks at a separator, never inside a key")
    void breaksBetweenSegments() {
        var prompt = "Rebase onto main? [Enter]   other: 1-3   w) in my own words   m) add a note   h) chat"
                            + "   x) none fits   l) later   ?   › ";

        var wrapped = PromptWrap.betweenKeys(prompt, 80);

        assertEquals("Rebase onto main? [Enter]   other: 1-3   w) in my own words   m) add a note" + NL
                            + "h) chat   x) none fits   l) later   ?   › ", wrapped);
    }

    @Test
    @DisplayName("the mark takes the segment before it along instead of standing alone")
    void markIsNeverAlone() {
        var first = letters(10);
        var second = letters(10);
        var last = letters(2);
        var prompt = first + "   " + second + "   " + last + "   › ";

        var wrapped = PromptWrap.betweenKeys(prompt, 30);

        assertEquals(first + "   " + second + NL + last + "   › ", wrapped);
    }

    @Test
    @DisplayName("a last row with no room left to type gives its last key and the mark a row of their own")
    void crowdedMarkMovesDown() {
        var first = letters(10);
        var second = letters(10);
        var last = letters(8);
        var prompt = first + "   " + second + "   " + last + "   › ";

        var wrapped = PromptWrap.betweenKeys(prompt, 40);

        assertEquals(first + "   " + second + NL + last + "   › ", wrapped);
    }

    @Test
    @DisplayName("a terminal that reports no width is wrapped at 80")
    void noWidthMeansEighty() {
        var segment = "k) " + letters(37);
        var prompt = segment + "   " + segment + "   › ";

        var wrapped = PromptWrap.betweenKeys(prompt, 0);

        assertEquals(segment + NL + segment + "   › ", wrapped);
    }

    @Test
    @DisplayName("a sentence breaks between its words, every row behind the indent of the first")
    void sentenceBreaksBetweenWords() {
        var first = letters(10);
        var second = letters(10);
        var third = letters(10);

        var wrapped = PromptWrap.betweenWords("  " + first + " " + second + " " + third, 24);

        assertEquals("  " + first + " " + second + NL + "  " + third, wrapped);
    }

    @Test
    @DisplayName("a row that fits keeps its columns, and a word wider than the terminal stays whole")
    void sentenceKeepsColumnsAndWideWords() {
        var column = letters(6) + "    " + letters(6);
        var wide = letters(30);

        assertEquals(column + NL + wide + NL + "k",
                            PromptWrap.betweenWords(column + "\n" + wide + " k", 20));
    }

    @Test
    @DisplayName("the width is measured in terminal cells: a label of wide characters wraps although its code points fit")
    void wideCharactersCountTheirCells() {
        var prompt = "\u754c".repeat(30) + "? [Enter]   l) later   ?   \u203a ";

        var wrapped = PromptWrap.betweenKeys(prompt, 80);

        assertEquals(2, wrapped.lines().count(), wrapped);
    }

    @Test
    @DisplayName("an indented prompt keeps every row with its indent within the width")
    void indentedRowsStayWithinTheWidth() {
        var prompt = "a) " + letters(30) + "   b) " + letters(30) + "   c) " + letters(30) + "   ?   \u203a ";

        var wrapped = PromptWrap.indented(prompt, 80, "  ");

        assertAll(
                            () -> assertTrue(wrapped.lines().count() > 1, wrapped),
                            () -> assertTrue(wrapped.lines().allMatch(row -> row.startsWith("  a) ")
                                                || row.startsWith("  b) ") || row.startsWith("  c) ")), wrapped),
                            () -> assertTrue(wrapped.lines().allMatch(row -> row.length() <= 80), wrapped));
    }

    @Test
    @DisplayName("a segment wider than the terminal is left whole")
    void wideSegmentIsLeftWhole() {
        var prompt = letters(40) + "   › ";

        assertEquals(prompt, PromptWrap.betweenKeys(prompt, 20));
    }
}
