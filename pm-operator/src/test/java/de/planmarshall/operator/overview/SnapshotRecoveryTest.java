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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("the reading again of a view after a loss")
class SnapshotRecoveryTest {

    @Test
    @DisplayName("nothing is read before it is asked for")
    void readsNothingUnasked() throws Exception {
        var reads = new Semaphore(0);
        try (var recovery = new SnapshotRecovery(() -> {
                 reads.release();
                 return true;
             })) {
            assertFalse(recovery.pending());

            recovery.request();

            assertTrue(recovery.pending(), "asked for and not read");
            assertEquals(0, reads.availablePermits());
            recovery.start();
            awaitDone(recovery);
            assertFalse(reads.tryAcquire(2, 100, TimeUnit.MILLISECONDS), "one read for one request");
        }
    }

    @Test
    @DisplayName("a reading that was not answered completely is pending and made again")
    void repeatsUntilAnswered() throws Exception {
        var answered = new AtomicBoolean();
        var reads = new Semaphore(0);
        try (var recovery = new SnapshotRecovery(() -> {
                 reads.release();
                 return answered.get();
             })) {
            recovery.start();
            recovery.request();

            assertTrue(reads.tryAcquire(2, 5, TimeUnit.SECONDS), "read a second time");
            assertTrue(recovery.pending());

            answered.set(true);
            awaitDone(recovery);
        }
    }

    @Test
    @DisplayName("a reading that waits for its next try is made at once when it is woken")
    void wakeEndsTheWait() throws Exception {
        var reads = new Semaphore(0);
        var reader = new AtomicReference<Thread>();
        var requested = new CountDownLatch(1);
        try (var recovery = new SnapshotRecovery(() -> {
                 awaitLatch(requested);
                 reader.set(Thread.currentThread());
                 reads.release();
                 return false;
             })) {
            recovery.start();
            recovery.request();
            requested.countDown();
            // The first read ends after the request returned, and the wait before the second one has used
            // up what the request left to wake it with: the reader that waits after it is woken by nothing
            // but its time or the call below.
            assertTrue(reads.tryAcquire(2, 5, TimeUnit.SECONDS));
            awaitWaiting(reader.get());

            recovery.wake();

            assertTrue(reads.tryAcquire(500, TimeUnit.MILLISECONDS), "the next try comes only after a second");
        }
    }

    @Test
    @DisplayName("a change that a reading overlaps is followed by another reading, also when that one ended first")
    void changeOverlappedByAReadingIsReadAfterIt() {
        var reads = new AtomicInteger();
        try (var recovery = new SnapshotRecovery(() -> reads.incrementAndGet() > 0)) {
            recovery.start();

            recovery.keep(() -> {
                recovery.request();
                awaitDone(recovery);
            });

            awaitDone(recovery);
            assertEquals(2, reads.get());
        }
    }

    @Test
    @DisplayName("a reading that only follows a change does not count as a loss while the runtime answers it")
    void readingAfterAChangeIsNoLoss() {
        var release = new CountDownLatch(1);
        var reads = new AtomicInteger();
        try (var recovery = new SnapshotRecovery(() -> {
                 if (reads.incrementAndGet() > 1) {
                     awaitLatch(release);
                 }
                 return true;
             })) {
            recovery.start();
            recovery.request();
            awaitDone(recovery);

            recovery.readAgain();

            assertTrue(recovery.pending());
            assertFalse(recovery.lost(), "the runtime left nothing unanswered");
            release.countDown();
            awaitDone(recovery);
        }
    }

    @Test
    @DisplayName("a reading the runtime does not answer counts as a loss until it is answered")
    void unansweredReadingIsALoss() {
        var answered = new AtomicBoolean();
        try (var recovery = new SnapshotRecovery(answered::get)) {
            recovery.start();

            recovery.readAgain();

            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (!recovery.lost() && System.nanoTime() < deadline) {
                Thread.onSpinWait();
            }
            assertTrue(recovery.lost());
            answered.set(true);
            awaitDone(recovery);
            assertFalse(recovery.lost());
        }
    }

    @Test
    @DisplayName("a change that no reading overlaps asks for none")
    void changeAloneAsksForNoReading() {
        var changes = new AtomicInteger();
        try (var recovery = new SnapshotRecovery(() -> true)) {
            recovery.start();

            recovery.keep(changes::incrementAndGet);

            assertEquals(1, changes.get());
            assertFalse(recovery.pending());
        }
    }

    @Test
    @DisplayName("a reading asked for during another one is made after it")
    void requestDuringAReadingIsMadeAfterIt() {
        var reads = new AtomicInteger();
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var recovery = new SnapshotRecovery(() -> {
                 started.countDown();
                 awaitLatch(release);
                 return reads.incrementAndGet() > 0;
             })) {
            recovery.start();
            recovery.request();
            awaitLatch(started);

            recovery.request();
            release.countDown();

            awaitDone(recovery);
            assertEquals(2, reads.get());
        }
    }

    private static void awaitWaiting(Thread thread) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (thread.getState() != Thread.State.TIMED_WAITING && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        assertEquals(Thread.State.TIMED_WAITING, thread.getState(), "the reader waits for its next try");
    }

    private static void awaitDone(SnapshotRecovery recovery) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (recovery.pending() && System.nanoTime() < deadline) {
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
        }
        assertFalse(recovery.pending(), "the reading was answered");
    }

    private static void awaitLatch(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }
}
