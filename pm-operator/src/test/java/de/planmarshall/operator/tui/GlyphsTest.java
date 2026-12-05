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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The glyph tables of {@link Glyphs}: the UTF-8 table and its ASCII fallback, the locale that
 * selects the fallback, and the property that the fallback carries no byte above {@code 0x7F}.
 */
@DisplayName("glyph tables and the ASCII fallback")
class GlyphsTest {

    @Test
    @DisplayName("each documented glyph has its ASCII fallback")
    void documentedFallbacks() {
        assertEquals(">", Glyphs.ascii("\u25b8"));
        assertEquals("v", Glyphs.ascii("\u25be"));
        assertEquals("<>", Glyphs.ascii("\u25c7"));
        assertEquals(">", Glyphs.ascii("\u25b6"));
        assertEquals("o", Glyphs.ascii("\u25cb"));
        assertEquals("+", Glyphs.ascii("\u2713"));
        assertEquals("x", Glyphs.ascii("\u2717"));
        assertEquals("*", Glyphs.ascii("\u2605"));
        assertEquals("!", Glyphs.ascii("\u26a0"));
        assertEquals(">=", Glyphs.ascii("\u2265"));
        assertEquals("-", Glyphs.ascii("\u00b7"));
        assertEquals("...", Glyphs.ascii("\u2026"));
        assertEquals("\\->", Glyphs.ascii("\u21b3"));
        assertEquals("*", Glyphs.ascii("\u25cf"));
        assertEquals(">", Glyphs.ascii("\u203a"));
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
}
