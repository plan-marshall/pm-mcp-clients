/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.process.NodeState;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The glyph tables of {@link Glyphs}: the UTF-8 table and its ASCII fallback, the locale that
 * selects the fallback, and the property that the fallback carries no byte above {@code 0x7F}.
 */
@DisplayName("glyph tables and the ASCII fallback")
class GlyphsTest {

    @Test
    @DisplayName("the hourglass of a catalogue text has a plain form and never turns into '?'")
    void hourglassHasItsPlainForm() {
        assertEquals("~ Qualification", Glyphs.ascii("\u23f3 Qualification"));
    }

    @Test
    @DisplayName("each documented glyph has its ASCII fallback; the child arrow is -> (CR2-333)")
    void documentedFallbacks() {
        assertEquals(">", Glyphs.ascii("\u25b8"));
        assertEquals("v", Glyphs.ascii("\u25be"));
        assertEquals("<>", Glyphs.ascii("\u25c7"));
        assertEquals(">>", Glyphs.ascii("\u25b6"));
        assertEquals("o", Glyphs.ascii("\u25cb"));
        assertEquals("+", Glyphs.ascii("\u2713"));
        assertEquals("x", Glyphs.ascii("\u2717"));
        assertEquals("*", Glyphs.ascii("\u2605"));
        assertEquals("!", Glyphs.ascii("\u26a0"));
        assertEquals(">=", Glyphs.ascii("\u2265"));
        assertEquals("-", Glyphs.ascii("\u00b7"));
        assertEquals("...", Glyphs.ascii("\u2026"));
        assertEquals("->", Glyphs.ascii("\u21b3"));
        assertEquals("*", Glyphs.ascii("\u25cf"));
        assertEquals(">", Glyphs.ascii("\u203a"));
        assertEquals("<-", Glyphs.ascii("\u2190"));
        assertEquals("~", Glyphs.ascii("\u25d0"));
        assertFalse(Glyphs.ascii("\u25d0 ").contains("?"));
    }

    @Test
    @DisplayName("German umlauts and the sharp s are transliterated in ASCII mode")
    void umlautsAreTransliterated() {
        assertEquals("Die Runtime laeuft nicht. Ueberpruefung fuer Groesse.",
                            Glyphs.ascii("Die Runtime l\u00e4uft nicht. \u00dcberpr\u00fcfung f\u00fcr Gr\u00f6\u00dfe."));
        assertEquals("aeoeueAeOeUess", Glyphs.ascii("\u00e4\u00f6\u00fc\u00c4\u00d6\u00dc\u00df"));
    }

    @Test
    @DisplayName("the line set and the box set fall back to ASCII")
    void lineAndBox() {
        assertEquals("-", Glyphs.ascii("\u2500"));
        assertEquals("|", Glyphs.ascii("\u2502"));
        assertEquals("+", Glyphs.ascii("\u250c"));
        assertEquals("+", Glyphs.ascii("\u2510"));
        assertEquals("+", Glyphs.ascii("\u2514"));
        assertEquals("+", Glyphs.ascii("\u2518"));
    }

    @Test
    @DisplayName("the ASCII table carries no byte above 0x7F for the whole glyph set")
    void asciiHasNoHighByte() {
        var all = Glyphs.utf8Table();

        var down = Glyphs.ascii(all);
        down.chars().forEach(c -> assertTrue(c <= 0x7F, "ASCII rendering carries U+" + Integer.toHexString(c)));
    }

    @Test
    @DisplayName("a locale that is not UTF-8 selects the ASCII table")
    void localeSelectsAscii() {
        assertTrue(Glyphs.asciiMode(Map.of("LANG", "C")), "LANG=C is not UTF-8");
        assertTrue(Glyphs.asciiMode(Map.of("LANG", "POSIX")), "POSIX is not UTF-8");
        assertTrue(Glyphs.asciiMode(Map.of("LANG", "en_US.ISO-8859-1")), "ISO-8859-1 is not UTF-8");
        assertTrue(Glyphs.asciiMode(Map.of("LC_CTYPE", "C", "LANG", "en_US.UTF-8")),
                            "LC_CTYPE wins over LANG for the charset");
        assertFalse(Glyphs.asciiMode(Map.of("LANG", "en_US.UTF-8")));
        assertFalse(Glyphs.asciiMode(Map.of("LANG", "de_DE.utf8")));
        assertFalse(Glyphs.asciiMode(Map.of()), "an unset locale is the JVM's UTF-8 default");
    }

    @Test
    @DisplayName("ASCII text is left unchanged")
    void asciiTextUnchanged() {
        assertEquals("abc 123", Glyphs.ascii("abc 123"));
    }

    @Test
    @DisplayName("a non-ASCII character with no mapping is replaced, so no high byte survives")
    void unknownHighByteIsReplaced() {
        assertTrue(Glyphs.ascii("caf\u00e9").chars().allMatch(c -> c <= 0x7F));
    }

    @Test
    @DisplayName("every node state keeps its UTF-8 glyph and has an ASCII glyph no other state shares")
    void nodeStatesHaveDistinctAsciiGlyphs() {
        var utf8 = new LinkedHashMap<NodeState, String>();
        var ascii = new LinkedHashMap<NodeState, String>();
        for (var state : NodeState.values()) {
            utf8.put(state, Glyphs.stateGlyph(state));
            ascii.put(state, Glyphs.stateGlyph(state, true));
            assertTrue(Glyphs.stateGlyph(state, true).chars().allMatch(c -> c <= 0x7F),
                                state + " carries a high byte");
        }

        assertAll(
                            () -> assertEquals("\u2713", utf8.get(NodeState.DONE)),
                            () -> assertEquals("\u25b6", utf8.get(NodeState.RUNNING)),
                            () -> assertEquals("!", utf8.get(NodeState.WAITING_FOR_OPERATOR)),
                            () -> assertEquals("\u2717", utf8.get(NodeState.FAILED)),
                            () -> assertEquals("\u25cb", utf8.get(NodeState.PLANNED)),
                            () -> assertEquals("\u2013", utf8.get(NodeState.NOT_TAKEN)),
                            () -> assertEquals("\u00b7", utf8.get(NodeState.NOT_IN_PLAN)),
                            () -> assertEquals("+", ascii.get(NodeState.DONE)),
                            () -> assertEquals(">>", ascii.get(NodeState.RUNNING)),
                            () -> assertEquals("!", ascii.get(NodeState.WAITING_FOR_OPERATOR)),
                            () -> assertEquals("x", ascii.get(NodeState.FAILED)),
                            () -> assertEquals("o", ascii.get(NodeState.PLANNED)),
                            () -> assertEquals("-", ascii.get(NodeState.NOT_TAKEN)),
                            () -> assertEquals(".", ascii.get(NodeState.NOT_IN_PLAN)),
                            () -> assertEquals(ascii.size(), new HashSet<>(ascii.values()).size(),
                                                "two states share an ASCII glyph: " + ascii)
        );
    }

    @Test
    @DisplayName("the separator's dot and the state's dot keep their own ASCII fallbacks")
    void separatorAndStateDotsDiffer() {
        assertAll(
                            () -> assertEquals(" - ", Glyphs.ascii(Glyphs.SEP)),
                            () -> assertEquals(".", Glyphs.stateGlyph(NodeState.NOT_IN_PLAN, true))
        );
    }

    @Test
    @DisplayName("the marks around a name and the sign of a repeated run have a plain form (CR2-045)")
    void quotationMarksAndTimesHaveAFallback() {
        assertAll(
                            () -> assertEquals("Nothing matches \"nothing-here\".",
                                                Glyphs.ascii("Nothing matches \u201cnothing-here\u201d.")),
                            () -> assertEquals("\"Plan\"", Glyphs.ascii("\u201ePlan\u201c")),
                            () -> assertEquals("'it'", Glyphs.ascii("\u2018it\u2019")),
                            () -> assertEquals("x2", Glyphs.ascii("\u00d72")),
                            () -> assertEquals("= @ & # .", Glyphs.ascii("\u2261 \u2197 \u00bb \u2588 \u2591"))
        );
    }

    @Test
    @DisplayName("the plain signs for done, a closed branch, a plan, running and paused stand for one thing each (CR2-101, CR2-393, CR2-394)")
    void plainSignsAreDistinct() {
        var signs = List.of(Glyphs.ascii(Glyphs.CHECK), Glyphs.ascii(Glyphs.COLLAPSED), Glyphs.ascii(Glyphs.PLAN),
                            Glyphs.ascii(Glyphs.RUNNING), Glyphs.ascii(Glyphs.PAUSED));

        assertAll(
                            () -> assertEquals(List.of("+", ">", "[]", ">>", "||"), signs),
                            () -> assertFalse(Glyphs.ascii(Glyphs.PAUSED).contains(Glyphs.ascii(Glyphs.RUNNING)),
                                                "running is a part of paused"),
                            () -> assertFalse(Glyphs.ascii(Glyphs.RUNNING).contains("|"), "running is a stroke of paused")
        );
    }

    @Test
    @DisplayName("the arrow keys are named by words, the scroll marks stay signs (CR2-347)")
    void arrowKeysAreWords() {
        assertAll(
                            () -> assertEquals("Up/Down move   Enter open",
                                                Glyphs.ascii("\u2191\u2193 move   Enter open")),
                            () -> assertEquals("^ 3 more", Glyphs.ascii("\u2191 3 more")),
                            () -> assertEquals("v 3 more", Glyphs.ascii("\u2193 3 more"))
        );
    }
}
