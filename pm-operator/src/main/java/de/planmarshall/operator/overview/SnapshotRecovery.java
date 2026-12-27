/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

/**
 * Reads what a view shows again, on a thread of its own, until the runtime answered all of it
 * ({@code 15-overview.adoc#full-screen-connection}). It does not depend on the event stream: a read
 * that keeps failing holds back no live event.
 */
final class SnapshotRecovery implements AutoCloseable {

    private static final Duration RETRY = Duration.ofSeconds(1);

    private final BooleanSupplier reading;
    private final AtomicInteger requested = new AtomicInteger();
    private final AtomicInteger answered = new AtomicInteger();
    /** The last request made because a read was left unanswered. */
    private final AtomicInteger unanswered = new AtomicInteger();
    private final AtomicBoolean open = new AtomicBoolean(true);
    private final Thread thread = Thread.ofPlatform().daemon().name("pm-overview-recovery").unstarted(this::run);

    /**
     * @param reading reads what is shown, and says whether the runtime answered every read
     */
    SnapshotRecovery(BooleanSupplier reading) {
        this.reading = Objects.requireNonNull(reading, "reading");
    }

    void start() {
        thread.start();
    }

    /**
     * Asks for the reading because what is shown was not read, or not answered; one asked for while
     * another runs is made after it.
     */
    void request() {
        loseUntil(requested.incrementAndGet());
        LockSupport.unpark(thread);
    }

    /** Asks for one more reading of what the runtime has answered: nothing is lost meanwhile. */
    void readAgain() {
        requested.incrementAndGet();
        LockSupport.unpark(thread);
    }

    private void loseUntil(int request) {
        unanswered.accumulateAndGet(request, Math::max);
    }

    /**
     * Makes a change of what is shown, and has it read once more when a reading overlapped the change:
     * its answer may be older than the change and would replace it.
     *
     * @param change the change
     */
    void keep(Runnable change) {
        var before = answered.get();
        change.run();
        if (pending() || answered.get() != before) {
            readAgain();
        }
    }

    /** Makes the next try of a reading that waits for it now. */
    void wake() {
        LockSupport.unpark(thread);
    }

    /**
     * @return whether the runtime has left something unanswered since it last answered a whole reading,
     *         so that what is shown may be old
     */
    boolean lost() {
        return unanswered.get() > answered.get();
    }

    /** @return whether a reading that was asked for has not been answered completely yet */
    boolean pending() {
        return requested.get() != answered.get();
    }

    private void run() {
        while (open.get()) {
            var request = requested.get();
            if (request == answered.get()) {
                LockSupport.park(this);
            } else if (reading.getAsBoolean()) {
                answered.set(request);
            } else {
                loseUntil(request);
                LockSupport.parkNanos(this, RETRY.toNanos());
            }
        }
    }

    /** Ends the thread, also out of a read the runtime does not answer. */
    @Override
    public void close() {
        open.set(false);
        thread.interrupt();
    }
}
