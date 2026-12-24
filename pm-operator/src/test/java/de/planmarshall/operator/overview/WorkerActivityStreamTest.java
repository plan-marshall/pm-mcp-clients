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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.planview.ActivityKindsFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The live stream of a task's activity: what it reports, when it asks again, and that a close ends
 * it ({@code doc/design/terminal-client/16-plan-view.adoc#activity}).
 */
@DisplayName("WorkerActivityStream")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
class WorkerActivityStreamTest {

    private static final String PATH = "/api/v1/plans/fix-relay/tasks/TASK-003/activity/events";

    private RuntimeFixture fixture;
    private final AtomicInteger connects = new AtomicInteger();
    private final List<ActivityEntry> entries = new CopyOnWriteArrayList<>();
    private final AtomicInteger losses = new AtomicInteger();
    private WorkerActivityStream stream;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (stream != null) {
            stream.close();
        }
        fixture.close();
    }

    private HttpExchange connect() throws IOException {
        connects.incrementAndGet();
        return new UnixSocketHttpClient(fixture.paths().socket())
                            .open(HttpRequest.get(PATH).withHeader("Authorization", "Bearer " + fixture.token()));
    }

    private void follow(FakeRuntimeServer.Handler handler) throws IOException {
        fixture.start(handler);
        stream = new WorkerActivityStream(this::connect, new WorkerActivityStream.Listener() {
            @Override
            public void entry(ActivityEntry entry) {
                entries.add(entry);
            }

            @Override
            public void lost() {
                losses.incrementAndGet();
            }
        });
        stream.start();
    }

    private static void await(String what, BooleanSupplier condition) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(10));
        }
        assertTrue(condition.getAsBoolean(), "timed out waiting for " + what);
    }

    @ParameterizedTest(name = "status {0}")
    @ValueSource(ints = {404, 503, 200})
    @DisplayName("a runtime that answers with no event stream is asked once")
    void asksOnceWhereNoStreamIsServed(int status) throws Exception {
        follow((_, response) -> response.json(status, "{\"error\":\"not_found\"}"));

        await("the end of the stream", () -> !stream.isOpen());

        assertAll(
                            () -> assertEquals(1, connects.get()),
                            () -> assertTrue(entries.isEmpty()),
                            () -> assertEquals(0, losses.get()));
    }

    @Test
    @DisplayName("reports the connection, each entry and a loss on reset, and nothing for other events or data that is no entry")
    void reportsEntriesAndLosses() throws Exception {
        var words = Generators.letterStrings(6, 12).next();
        var held = new CountDownLatch(1);
        follow((_, response) -> {
            try (var events = response.events(200)) {
                events.send("activity", ActivityKindsFixture.entry(4, "14:02:11", "harness", "text",
                                    "\"text\":\"" + words + "\""));
                events.send("activity", "[1,2]");
                events.send("activity", "{broken");
                events.send("phase.changed", "{}");
                events.send("reset", "{\"event\":\"reset\"}");
                held.await();
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
        });

        await("the connection and the reset", () -> losses.get() == 2);
        held.countDown();

        assertAll(
                            () -> assertEquals(1, entries.size()),
                            () -> assertEquals(4L, entries.getFirst().seq()),
                            () -> assertEquals(words, entries.getFirst().text()));
    }

    @Test
    @DisplayName("a stream that ended is opened again and each connection is reported; after a close none follows")
    void opensAgainAfterTheEnd() throws Exception {
        var release = new CountDownLatch(1);
        follow((_, response) -> {
            try (var events = response.events(200)) {
                if (connects.get() > 1) {
                    events.send("activity", ActivityKindsFixture.entry(1, "14:02:11", "harness", "text", ""));
                    release.await();
                }
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
        });

        await("the entry of the second connection", () -> entries.size() == 1);
        stream.close();
        release.countDown();

        assertAll(
                            () -> assertEquals(2, connects.get()),
                            () -> assertEquals(2, losses.get(), "each connection is reported once"),
                            () -> assertFalse(stream.isOpen()));
    }

    @Test
    @DisplayName("a runtime that cannot be reached is asked again until the stream is closed")
    void asksAgainWhileUnreachable() {
        stream = new WorkerActivityStream(() -> {
            connects.incrementAndGet();
            throw new IOException("unreachable");
        }, new WorkerActivityStream.Listener() {
            @Override
            public void entry(ActivityEntry entry) {
                entries.add(entry);
            }

            @Override
            public void lost() {
                losses.incrementAndGet();
            }
        });
        stream.start();

        await("the second connect", () -> connects.get() >= 2);
        assertTrue(stream.isOpen());
        stream.close();

        assertAll(
                            () -> assertFalse(stream.isOpen()),
                            () -> assertEquals(0, losses.get()));
    }

    @ParameterizedTest(name = "[{index}]")
    @NullSource
    @ValueSource(strings = {"", "   ", "{broken", "[1]", "\"text\""})
    @DisplayName("data that is no JSON object carries no entry")
    void readsNoEntry(String data) {
        assertNull(WorkerActivityStream.entryOf(data));
    }

    @Test
    @DisplayName("an object is read as an entry, with a member of the wrong type dropped")
    void readsAnEntry() {
        var seq = Generators.integers(1, 9999).next();

        var entry = WorkerActivityStream.entryOf("{\"seq\":" + seq + ",\"kind\":\"text\",\"text\":7}");

        assertNotNull(entry);
        assertAll(
                            () -> assertEquals(seq.longValue(), entry.seq()),
                            () -> assertEquals("text", entry.kind()),
                            () -> assertNull(entry.text()));
    }
}
