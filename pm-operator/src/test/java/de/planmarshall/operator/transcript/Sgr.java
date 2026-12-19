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

import java.util.regex.Pattern;

/** The one compiled SGR sequence matcher shared by the terminal integration tests. */
final class Sgr {

    static final Pattern PATTERN = Pattern.compile("\u001b\\[[0-9;]*m");

    private Sgr() {
    }

    /**
     * @param text rendered terminal output
     * @return the text with SGR styling removed
     */
    static String strip(String text) {
        return PATTERN.matcher(text).replaceAll("");
    }
}
