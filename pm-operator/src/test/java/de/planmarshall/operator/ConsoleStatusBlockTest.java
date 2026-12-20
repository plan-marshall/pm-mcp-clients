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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.Map;

import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnableGeneratorController
@DisplayName("ConsoleStatusBlock")
class ConsoleStatusBlockTest {

    private static final Style PLAIN = new Style(false, false);

    private static Map<String, Object> status(String lifecycle) {
        return Map.of(
                            "version", "0.9.1",
                            "lifecycle_state", lifecycle,
                            "web", Map.of("enabled", true, "port", 7420),
                            "paired_devices_count", 1,
                            "needs_operator", Map.of(
                                                "decision", 8,
                                                "findings", 2,
                                                "held", 5,
                                                "setup", 3));
    }

    @Test
    @DisplayName("renders the two-line status block with the breakdown at 120 columns")
    void rendersStatusBlockAt120() {
        var block = ConsoleStatusBlock.format("en", status("running"), 3, 2, 7, 120, PLAIN);
        var lines = block.split("\n");

        assertEquals(2, lines.length, block);
        assertEquals("pm-mcpd 0.9.1 running · web paired · 7 unread reports", lines[0]);
        assertEquals("! 18 need you   ▶ 3 run   ‖ 2 paused   : 8 decide · 2 review · 5 unblock · 3 machine",
                            lines[1]);
    }

    @Test
    @DisplayName("omits the breakdown whole at 80 columns")
    void omitsBreakdownAt80() {
        var block = ConsoleStatusBlock.format("en", status("running"), 3, 2, 7, 80, PLAIN);
        var second = block.split("\n")[1];

        assertFalse(second.contains("decide"), block);
        assertTrue(second.length() <= 80, block);
    }

    @Test
    @DisplayName("renders the German block and the lifecycle state")
    void rendersGermanAndLifecycle() {
        var stopped = ConsoleStatusBlock.format("de", status("stopped"), 0, 0, 0, 120, PLAIN);
        var lines = stopped.split("\n");

        assertTrue(lines[0].startsWith("pm-mcpd 0.9.1 beendet · Web gekoppelt · 0 ungelesene Berichte"), stopped);
        assertTrue(lines[1].startsWith("! 18 brauchen dich   ▶ 0 laufen   ‖ 0 pausiert"), stopped);
        assertTrue(lines[1].contains("8 entscheiden · 2 prüfen · 5 lösen · 3 Maschine"), stopped);
    }

    @Test
    @DisplayName("counts all needs across the alias spellings")
    void countsNeeds() {
        var combined = Map.<String, Object>of("needs_operator", Map.of("waiver_request", 2, "decision", 3,
                            "cleanup_due", 1));

        assertEquals(6, ConsoleStatusBlock.needsCount(combined));
        assertEquals(0, ConsoleStatusBlock.needsCount(null));
    }

    @Test
    @DisplayName("reports the web state as paired, not paired or off")
    void webStates() {
        var unpaired = ConsoleStatusBlock.format("en", Map.of("version", "0.9.1",
                            "lifecycle_state", "running",
                            "web", Map.of("enabled", true), "paired_devices_count", 0), 0, 0, 0, 120, PLAIN);
        var off = ConsoleStatusBlock.format("en", Map.of("version", "0.9.1",
                            "lifecycle_state", "running",
                            "web", Map.of("enabled", false)), 0, 0, 0, 120, PLAIN);

        assertTrue(unpaired.contains("web not paired"), unpaired);
        assertTrue(off.contains("web off"), off);
    }
}
