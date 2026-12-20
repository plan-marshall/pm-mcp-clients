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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("PmConsole reconnect backoff")
class PmConsoleReconnectDelayTest {

    @Test
    @DisplayName("starts at one second with at most a quarter jitter and doubles to the cap")
    void exponentialBackoffWithJitter() {
        var zeroJitter = new Random(0) {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };
        var maxJitter = new Random(0) {
            @Override
            public double nextDouble() {
                return 0.999999;
            }
        };

        assertEquals(1000L, PmConsole.reconnectDelayMillis(1, 0, zeroJitter));
        assertEquals(2000L, PmConsole.reconnectDelayMillis(2, 0, zeroJitter));
        assertEquals(30_000L, PmConsole.reconnectDelayMillis(10, 0, zeroJitter));
        var jittered = PmConsole.reconnectDelayMillis(1, 0, maxJitter);
        assertTrue(jittered >= 1000L && jittered <= 1250L, "jitter within a quarter: " + jittered);
        var named = PmConsole.reconnectDelayMillis(1, 5000L, zeroJitter);
        assertEquals(5000L, named);
    }

    @Test
    @DisplayName("the window title takes whole badges that fit and never cuts one mid-word")
    void titleFitsWholeBadges() {
        var badges = List.of("1 question", "2 waiver requests", "setup repo 2/10");

        assertEquals("pm-operator [1 question \u00b7 2 waiver requests \u00b7 setup repo 2/10]",
                            PmConsole.fitTitle(badges, 120));
        var atSixty = PmConsole.fitTitle(badges, 60);
        assertTrue(atSixty.endsWith("]"), atSixty);
        assertTrue(atSixty.length() <= 60, atSixty);
        assertTrue(atSixty.contains("2 waiver requests"), atSixty);
        assertTrue(badges.stream().anyMatch(badge -> atSixty.contains(badge)), atSixty);
        assertEquals("pm-operator", PmConsole.fitTitle(badges, 12));
    }
}
