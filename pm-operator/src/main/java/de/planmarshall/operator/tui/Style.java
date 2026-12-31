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

import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The client's colour roles and weights (CLI-VD-P-01): five roles on the 16 ANSI colours and two
 * weights, with no background colour except the reverse of the selection. A colour role is drawn
 * on a leading one- or two-cell glyph only; its text stays in the terminal's default foreground at
 * full strength, and no text is faint (faint is the layout's rule {@code ─} alone).
 *
 * <p>The switch-off rules: no colour or SGR without a TTY, with {@code TERM=dumb} or
 * {@code TERM=dumb-color}, or on a pipe; {@code NO_COLOR} switches the colours off and keeps bold,
 * reverse and the faint rule {@code ─}. {@code console.colour} is not consulted (the operator's
 * decision of 2026-12-03).
 */
public record Style(boolean colourEnabled, boolean attributesEnabled) {

    /** The escape sequence introducer of the SGR sequences. */
    private static final String CSI = "\u001b[";

    /** The SGR reset. */
    private static final String RESET = CSI + "0m";

    /** The roles and weights of the design and the SGR code each one sets. */
    public enum Role {
        /** The attention colour, yellow. */
        ATTENTION(33),
        /** The running colour, cyan. */
        RUNNING(36),
        /** The done colour, green. */
        DONE(32),
        /** The danger colour, red. */
        DANGER(31),
        /** The muted role: draws plain text (no faint text). */
        MUTED(2),
        /** The place weight, bold. */
        PLACE(1),
        /** The selection weight, reverse. */
        SELECTION(7);

        private final int sgr;

        Role(int sgr) {
            this.sgr = sgr;
        }

        /**
         * @return whether the role is a colour, which the colour switch-off rules govern
         */
        boolean coloured() {
            return this == ATTENTION || this == RUNNING || this == DONE || this == DANGER;
        }
    }

    /**
     * @param tty           whether the process is attached to a terminal
     * @param environment   the process environment
     * @param terminalType  the terminal type ({@code TERM}), or {@code null}
     * @return the style those conditions allow
     */
    public static Style forEnvironment(boolean tty, Map<String, String> environment,
                        @Nullable String terminalType) {
        Objects.requireNonNull(environment, "environment");
        var capability = TerminalCapability.forEnvironment(tty, environment, terminalType);
        return new Style(capability.colourEnabled(), capability.attributesEnabled());
    }

    /**
     * @param tty         whether the process is attached to a terminal
     * @param environment the process environment, whose {@code TERM} names the terminal type
     * @return the style those conditions allow
     */
    public static Style forEnvironment(boolean tty, Map<String, String> environment) {
        Objects.requireNonNull(environment, "environment");
        return forEnvironment(tty, environment, environment.get("TERM"));
    }

    /**
     * @return the SGR reset sequence
     */
    public static String reset() {
        return RESET;
    }

    /**
     * @return the CSI sequence that erases the current terminal line, for the console's own
     *         localized interactive prompts
     */
    public static String eraseLine() {
        return CSI + "2K";
    }

    /**
     * @return the style of a caller that passes no terminal conditions: colour and attributes on
     */
    public static Style enabled() {
        return new Style(true, true);
    }

    /**
     * The style of the process's own terminal: a console is a TTY, and the process environment
     * carries {@code NO_COLOR} and {@code TERM}. A dialogue that was handed a writer and no context
     * resolves its roles this way.
     *
     * @return the style the process's terminal allows
     */
    public static Style forProcess() {
        var capability = TerminalCapability.forProcess();
        return new Style(capability.colourEnabled(), capability.attributesEnabled());
    }

    /**
     * @param role the role or weight to apply
     * @param text the text to paint
     * @return for a colour role, the leading glyph alone wrapped in the role's SGR and a reset
     *         with the rest plain; for the muted role the text unchanged (no faint text); for
     *         bold or reverse the whole text wrapped when the terminal allows it; unchanged when
     *         the role is switched off
     */
    public String paint(Role role, String text) {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(text, "text");
        if (role == Role.MUTED) {
            return text;
        }
        if (role.coloured()) {
            if (!colourEnabled) {
                return text;
            }
            int end = Glyphs.leadingGlyphEnd(text);
            if (end < 0) {
                return text;
            }
            return CSI + role.sgr + "m" + text.substring(0, end) + RESET + text.substring(end);
        }
        if (!attributesEnabled) {
            return text;
        }
        return CSI + role.sgr + "m" + text + RESET;
    }

    /**
     * Draws a text black on white whatever the theme, as a QR code needs it: a camera reads dark
     * modules on a light ground, and on a dark theme the terminal's own colours would invert them
     * ({@code 01-cli-and-installer.adoc}, "forced black on white"). It is no role colour, so
     * {@code NO_COLOR} does not switch it off; a terminal that takes no SGR gets the text as it is.
     *
     * @param text the text, the row of a code
     * @return the text between the sequence that sets black on white and a reset, or unchanged
     */
    public String blackOnWhite(String text) {
        Objects.requireNonNull(text, "text");
        return attributesEnabled ? CSI + "30;47m" + text + RESET : text;
    }

    /**
     * @param text the text to keep plain
     * @return the text, unchanged
     */
    public String plain(String text) {
        return Objects.requireNonNull(text, "text");
    }
}
