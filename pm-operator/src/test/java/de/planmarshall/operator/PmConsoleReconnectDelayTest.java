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
}
