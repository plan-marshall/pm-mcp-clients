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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.cuioss.test.juli.LogAsserts;
import de.cuioss.test.juli.TestLogLevel;
import de.cuioss.test.juli.junit5.EnableTestLogger;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

/**
 * The record these tests read is the one the module's registered extension opened for them: without
 * the registration there is none, and the first test fails.
 */
@DisplayName("ThreadFailures")
@EnableGeneratorController
@EnableTestLogger
@ResourceLock("jul-root-logger")
class ThreadFailuresTest {

    @Test
    @DisplayName("a thread that ended with an exception fails the test that started it")
    void failedThreadFailsTheTest() throws Exception {
        var broken = new IllegalStateException(Generators.letterStrings(8, 16).next());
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

    @Test
    @DisplayName("a failure that belongs to no running test is logged when no other handler takes it")
    void failureOfNoTestIsLogged() {
        var name = Generators.letterStrings(8, 16).next();
        ThreadFailures.report();

        ThreadFailures.keep(new Thread(name), new IllegalStateException(name), null);

        LogAsserts.assertLogMessagePresentContaining(TestLogLevel.ERROR,
                            OperatorTestLogMessages.ERROR.THREAD_FAILED.format(name));
    }

    @Test
    @DisplayName("a failure that belongs to no running test goes to the handler that was set before")
    void failureOfNoTestIsPassedOn() {
        var broken = new IllegalStateException(Generators.letterStrings(8, 16).next());
        var passedOn = new AtomicReference<Throwable>();
        ThreadFailures.report();

        ThreadFailures.keep(Thread.currentThread(), broken, (_, thrown) -> passedOn.set(thrown));

        assertSame(broken, passedOn.get());
    }

    @Test
    @DisplayName("a failure that arrives after its test was reported is passed on")
    void lateFailureIsPassedOn() throws Exception {
        var broken = new IllegalStateException(Generators.letterStrings(8, 16).next());
        var passedOn = new AtomicReference<Throwable>();
        var reported = new CountDownLatch(1);
        var thread = new Thread(() -> {
            try {
                reported.await();
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
            ThreadFailures.keep(Thread.currentThread(), broken, (_, thrown) -> passedOn.set(thrown));
        });
        thread.start();

        ThreadFailures.report();
        reported.countDown();
        thread.join();

        assertSame(broken, passedOn.get());
    }

    private static void run(Runnable task) throws InterruptedException {
        var thread = new Thread(task);
        thread.start();
        thread.join();
    }
}
