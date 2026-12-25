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

import java.util.concurrent.atomic.AtomicReference;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Fails a test when a thread it started ended with an exception. A test runs a full-screen view on a
 * thread of its own and joins it; {@link Thread#join()} hides how the thread ended, so without this a
 * view that broke would pass for one the operator left.
 *
 * <p>The extension is registered for every test of the module ({@code META-INF/services},
 * {@code junit-platform.properties}). A thread inherits the record of the test that started it, so
 * test classes that run at the same time do not see each other's failures.
 */
public final class ThreadFailures implements BeforeEachCallback, AfterEachCallback {

    private static final InheritableThreadLocal<AtomicReference<Throwable>> FAILURE = new InheritableThreadLocal<>();

    static {
        // While Awaitility waits it would take the failure of any thread for its own.
        Awaitility.doNotCatchUncaughtExceptionsByDefault();
        var previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, thrown) -> {
            var failure = FAILURE.get();
            if (failure != null) {
                failure.compareAndSet(null, thrown);
            } else if (previous != null) {
                previous.uncaughtException(thread, thrown);
            } else {
                System.getLogger(ThreadFailures.class.getName()).log(System.Logger.Level.ERROR,
                                    "uncaught in " + thread, thrown);
            }
        });
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        FAILURE.set(new AtomicReference<>());
    }

    @Override
    public void afterEach(ExtensionContext context) {
        report();
    }

    /** Throws when a thread of the running test failed, and closes the test's record. */
    static void report() {
        var failures = FAILURE.get();
        FAILURE.remove();
        var failure = failures == null ? null : failures.get();
        if (failure != null) {
            throw new AssertionError("a thread of this test failed: " + failure, failure);
        }
    }
}
