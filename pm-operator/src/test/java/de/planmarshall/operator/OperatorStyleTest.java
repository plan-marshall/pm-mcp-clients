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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("painting one part of a laid-out line")
class OperatorStyleTest {

    private final Style style = Style.forEnvironment(true, Map.of("TERM", "xterm-256color"));

    @Test
    @DisplayName("leaves a text word in the default foreground and paints only a glyph")
    void paintsOnlyAGlyph() {
        var line = "plan running work                      running·2 min";

        var painted = OperatorStyle.highlight(line, "running", Style.Role.RUNNING, style, 20);
        var glyph = OperatorStyle.highlight("! waits for you", "!", Style.Role.ATTENTION, style, 0);

        assertEquals(line, painted);
        assertEquals("\u001b[33m!\u001b[0m waits for you", glyph);
    }

    @Test
    @DisplayName("keeps the line as it is when the style switches the role off")
    void keepsTheLineWhenOff() {
        var line = "plan ! running";

        assertEquals(line, OperatorStyle.highlight(line, "!", Style.Role.ATTENTION,
                            Style.forEnvironment(false, Map.of()), 0));
    }
}
