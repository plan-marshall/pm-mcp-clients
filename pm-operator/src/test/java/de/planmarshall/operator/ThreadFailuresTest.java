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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The record these tests read is the one the module's registered extension opened for them: without
 * the registration there is none, and the first test fails.
 */
@DisplayName("ThreadFailures")
class ThreadFailuresTest {

    @Test
    @DisplayName("a thread that ended with an exception fails the test that started it")
    void failedThreadFailsTheTest() throws Exception {
        var broken = new IllegalStateException("broken view");
        run(() -> {
            throw broken;
        });

        var failure = assertThrows(AssertionError.class, ThreadFailures::report);

        assertSame(broken, failure.getCause());
    }

    @Test
    @DisplayName("a thread that returned fails no test")
    void returnedThreadPasses() throws Exception {
        run(() -> {
        });

        assertDoesNotThrow(ThreadFailures::report);
    }

    private static void run(Runnable task) throws InterruptedException {
        var thread = new Thread(task);
        thread.start();
        thread.join();
    }
}
