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

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Stream;

import de.planmarshall.operator.AsciiOutput;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The colour roles of {@link Style} and every switch-off rule of the design: each colour role's
 * glyph-only SGR, the rules that switch colour and SGR off without a TTY, with
 * {@code TERM=dumb}/dumb-color, on a pipe and with {@code NO_COLOR}, and the weights that survive
 * {@code NO_COLOR}.
 */
@DisplayName("colour roles and switch-off rules")
class StyleTest {

    private static final String ESC = "\u001b[";

    static Stream<Style.Role> colourRoles() {
        return Arrays.stream(Style.Role.values()).filter(Style.Role::coloured);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("colourRoles")
    @DisplayName("a colour role colours only a leading glyph and leaves its text in the default foreground")
    void aColourRoleColoursOnlyItsGlyph(Style.Role role) {
        var style = Style.forEnvironment(true, Map.of(), "xterm-256color");

        assertEquals(ESC + sgr(role) + "m\u2713" + ESC + "0m text", style.paint(role, "\u2713 text"));
        assertEquals("text", style.paint(role, "text"));
        assertEquals(ESC + sgr(role) + "m!" + ESC + "0m waits", style.paint(role, "! waits"));
    }

    @Test
    @DisplayName("the muted role draws no faint text")
    void mutedDrawsNoFaintText() {
        var style = Style.forEnvironment(true, Map.of(), "xterm-256color");

        assertEquals("text", style.paint(Style.Role.MUTED, "text"));
        assertEquals("\u2500\u2500", style.paint(Style.Role.MUTED, "\u2500\u2500"));
    }

    @Test
    @DisplayName("the place role bolds its whole text and the selection inverts its whole text")
    void theWeightRolesWrapTheirWholeText() {
        var style = Style.forEnvironment(true, Map.of(), "xterm-256color");

        assertEquals(ESC + "1mtext" + ESC + "0m", style.paint(Style.Role.PLACE, "text"));
        assertEquals(ESC + "7mtext" + ESC + "0m", style.paint(Style.Role.SELECTION, "text"));
    }

    /**
     * @param role a role of the style
     * @return the SGR code the design gives it
     */
    private static int sgr(Style.Role role) {
        return switch (role) {
            case ATTENTION -> 33;
            case RUNNING -> 36;
            case DONE -> 32;
            case DANGER -> 31;
            case MUTED -> 2;
            case PLACE -> 1;
            case SELECTION -> 7;
        };
    }

    @Test
    @DisplayName("no TTY violates the dumb rule: no colour and no attribute weight is drawn")
    void noTtySwitchesAllOff() {
        var style = Style.forEnvironment(false, Map.of(), "xterm-256color");

        assertFalse(style.colourEnabled(), "no colour without a TTY");
        assertFalse(style.attributesEnabled(), "no SGR attribute without a TTY");
        assertEquals("text", style.paint(Style.Role.DANGER, "text"));
        assertEquals("! text", style.paint(Style.Role.ATTENTION, "! text"));
        assertEquals("text", style.paint(Style.Role.PLACE, "text"));
    }

    @Test
    @DisplayName("NO_COLOR switches the colours off and leaves the weights")
    void noColorDisablesColourOnly() {
        var style = Style.forEnvironment(true, Map.of("NO_COLOR", "1"), "xterm-256color");

        assertFalse(style.colourEnabled());
        assertTrue(style.attributesEnabled(), "NO_COLOR switches colour off, not the weights");
        assertEquals("text", style.paint(Style.Role.ATTENTION, "text"));
        assertEquals("text", style.paint(Style.Role.MUTED, "text"));
    }

    @Test
    @DisplayName("an empty NO_COLOR keeps the colours")
    void emptyNoColorKeepsColour() {
        var style = Style.forEnvironment(true, Map.of("NO_COLOR", ""), "xterm-256color");

        assertTrue(style.colourEnabled(), "NO_COLOR set to the empty string is not a switch-off");
    }

    @Test
    @DisplayName("TERM=dumb switches colours and attributes off")
    void dumbTerminalSwitchesAllOff() {
        var style = Style.forEnvironment(true, Map.of(), "dumb");

        assertFalse(style.colourEnabled());
        assertFalse(style.attributesEnabled());
        assertEquals("text", style.paint(Style.Role.PLACE, "text"));
        assertEquals("text", style.paint(Style.Role.RUNNING, "text"));
    }

    @Test
    @DisplayName("TERM=dumb-color obeys the dumb rule: no colour and no attribute weight")
    void dumbColorSwitchesAllOff() {
        var style = Style.forEnvironment(true, Map.of(), "dumb-color");

        assertFalse(style.colourEnabled());
        assertFalse(style.attributesEnabled());
        assertEquals("text", style.paint(Style.Role.PLACE, "text"));
        assertEquals("! text", style.paint(Style.Role.ATTENTION, "! text"));
    }

    @Test
    @DisplayName("in a non-UTF-8 locale the SGR sequences stay unchanged while the glyph becomes ASCII")
    void sgrUnchangedInNonUtf8Locale() {
        var style = Style.forEnvironment(true, Map.of(), "xterm-256color");
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), Map.of("LANG", "C"));

        out.print(style.paint(Style.Role.ATTENTION, "\u2713 text"));
        out.flush();

        assertEquals(ESC + "33m+" + ESC + "0m text", buffer.toString());
    }

    @Test
    @DisplayName("no background colour is emitted, only the selection's reverse")
    void noBackgroundColour() {
        var style = Style.forEnvironment(true, Map.of(), "xterm");

        for (var role : Style.Role.values()) {
            var painted = style.paint(role, "x");
            assertFalse(painted.contains(ESC + "4"), role + " emits a background: " + painted);
        }
        assertTrue(style.paint(Style.Role.SELECTION, "x").contains(ESC + "7m"));
    }

    @Test
    @DisplayName("plain text is unchanged")
    void plainTextIsUnchanged() {
        var style = Style.forEnvironment(true, Map.of(), "xterm");

        assertEquals("plain", style.plain("plain"));
    }

    @Test
    @DisplayName("console.colour is not a switch-off rule")
    void consoleColourIsNotConsulted() {
        var style = Style.forEnvironment(true, Map.of("console.colour", "false"), "xterm");

        assertTrue(style.colourEnabled(), "colour is switched off by NO_COLOR, TERM=dumb or no TTY only");
    }
}
