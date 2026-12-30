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

import java.util.regex.Pattern;

/**
 * Reads the visible text of a rendered line without its SGR styling.
 */
public final class TestText {

    private static final Pattern SGR = Pattern.compile("\u001b\\[[0-9;]*m");

    /** The opening and the closing sequence of a terminal hyperlink (OSC 8). */
    private static final Pattern LINK = Pattern.compile("\u001b]8;;[^\u001b\u0007]*(?:\u001b\\\\|\u0007)");

    private TestText() {
    }

    /**
     * @param text the rendered text
     * @return the visible text with every SGR sequence removed
     */
    public static String plain(String text) {
        return SGR.matcher(text).replaceAll("");
    }

    /**
     * @param text a printed text, possibly wrapped between its words at the terminal's width
     * @return the text on one line: every run of blanks and line ends is one blank, so an expected
     *         sentence is found wherever the writer of printed lines broke it
     */
    public static String unwrapped(String text) {
        return text.replaceAll("\\s+", " ");
    }

    /**
     * @param text the rendered text
     * @return the text with every terminal hyperlink (OSC 8) reduced to its label
     */
    public static String unlinked(String text) {
        return LINK.matcher(text).replaceAll("");
    }

    /**
     * @param text printed text with its escape sequences
     * @return whether an SGR sequence in it sets a foreground or background colour
     */
    public static boolean coloured(String text) {
        var sequences = SGR.matcher(text);
        while (sequences.find()) {
            var sequence = sequences.group();
            for (var parameter : sequence.substring(2, sequence.length() - 1).split(";")) {
                if (isColour(parameter)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isColour(String parameter) {
        if (parameter.isEmpty() || parameter.length() > 3) {
            return false;
        }
        int code = Integer.parseInt(parameter);
        return code >= 30 && code <= 38 || code >= 40 && code <= 48 || code >= 90 && code <= 97
                            || code >= 100 && code <= 107;
    }
}
