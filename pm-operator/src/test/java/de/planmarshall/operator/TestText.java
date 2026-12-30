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
}
