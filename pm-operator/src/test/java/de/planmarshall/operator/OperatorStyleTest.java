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
    @DisplayName("paints the occurrence at or after the given index, not an earlier one")
    void paintsFromTheGivenIndex() {
        var line = "plan running work                      running·2 min";

        var painted = OperatorStyle.highlight(line, "running", Style.Role.RUNNING, style, 20);

        assertEquals("plan running work                      \u001b[36mrunning\u001b[0m·2 min", painted);
    }

    @Test
    @DisplayName("keeps the line as it is when the style switches the role off")
    void keepsTheLineWhenOff() {
        var line = "plan running";

        assertEquals(line, OperatorStyle.highlight(line, "running", Style.Role.RUNNING,
                            Style.forEnvironment(false, Map.of()), 0));
    }
}
