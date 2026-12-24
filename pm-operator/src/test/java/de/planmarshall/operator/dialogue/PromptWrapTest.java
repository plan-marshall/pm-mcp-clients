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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A prompt is broken between its segments only, and the mark the operator types behind is never
 * left alone on a row ({@code doc/design/terminal-client/03-dialogues.adoc#frame}; TE-187). The
 * prompts are the catalogue's shapes, so they are the expectation and stay literal.
 */
@DisplayName("PromptWrap breaks a prompt between its keys")
class PromptWrapTest {

    private static final String NL = System.lineSeparator();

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
        var prompt = "aaaaaaaaaa   bbbbbbbbbb   cc   › ";

        var wrapped = PromptWrap.betweenKeys(prompt, 30);

        assertEquals("aaaaaaaaaa   bbbbbbbbbb" + NL + "cc   › ", wrapped);
    }

    @Test
    @DisplayName("a last row with no room left to type gives its last key and the mark a row of their own")
    void crowdedMarkMovesDown() {
        var prompt = "aaaaaaaaaa   bbbbbbbbbb   cccccccc   › ";

        var wrapped = PromptWrap.betweenKeys(prompt, 40);

        assertEquals("aaaaaaaaaa   bbbbbbbbbb" + NL + "cccccccc   › ", wrapped);
    }

    @Test
    @DisplayName("a terminal that reports no width is wrapped at 80")
    void noWidthMeansEighty() {
        var segment = "k) " + "x".repeat(37);
        var prompt = segment + "   " + segment + "   › ";

        var wrapped = PromptWrap.betweenKeys(prompt, 0);

        assertEquals(segment + NL + segment + "   › ", wrapped);
    }

    @Test
    @DisplayName("a segment wider than the terminal is left whole")
    void wideSegmentIsLeftWhole() {
        var prompt = "x".repeat(40) + "   › ";

        assertEquals(prompt, PromptWrap.betweenKeys(prompt, 20));
    }
}
