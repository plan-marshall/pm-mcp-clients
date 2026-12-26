/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.testsupport;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

/**
 * What a handler of {@link FakeRuntimeServer} throws reaches the test that started the server: the
 * handlers run on threads of their own, so without that an assertion in one can never fail a test.
 */
@DisplayName("FakeRuntimeServer hands on what its handlers throw")
@EnableGeneratorController
class FakeRuntimeServerTest {

    @Test
    @DisplayName("a failed assertion of a handler fails the close of the server, once")
    void failedAssertionReachesTheTest() throws Exception {
        var planted = new AssertionError(Generators.letterStrings(8, 20).next());
        var fixture = RuntimeFixture.create();
        var server = fixture.start((_, _) -> {
            throw planted;
        });

        exchange(fixture);

        assertAll(
                () -> assertSame(planted, assertThrows(AssertionError.class, server::close)),
                () -> assertDoesNotThrow(fixture::close, "a failure is reported once"));
    }

    @Test
    @DisplayName("an assertion that fails after the client left, while the server closes, still fails the test")
    void lateFailureReachesTheTest() throws Exception {
        var planted = new AssertionError(Generators.letterStrings(8, 20).next());
        var fixture = RuntimeFixture.create();
        var server = fixture.start((_, _) -> {
            // The close has begun once the socket is gone.
            while (Files.exists(fixture.paths().socket())) {
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(50));
            throw planted;
        });
        connect(fixture).close();
        assertNotNull(server.awaitRequest(Duration.ofSeconds(10)), "the handler has the request");

        assertSame(planted, assertThrows(AssertionError.class, server::close));
        fixture.close();
    }

    @Test
    @DisplayName("a runtime exception of a handler fails the test, and the fixture still removes its files")
    void runtimeExceptionReachesTheTest() throws Exception {
        var planted = new IllegalStateException(Generators.letterStrings(8, 20).next());
        var fixture = RuntimeFixture.create();
        fixture.start((_, _) -> {
            throw planted;
        });

        exchange(fixture);

        var failure = assertThrows(AssertionError.class, fixture::close);
        assertAll(
                () -> assertSame(planted, failure.getCause()),
                () -> assertFalse(Files.exists(fixture.base().getParent())));
    }

    @Test
    @DisplayName("a write to a client that is gone is no failure of the test")
    void ioExceptionIsNoFailure() throws Exception {
        var fixture = RuntimeFixture.create();
        var server = fixture.start((_, _) -> {
            throw new IOException("the client is gone");
        });

        exchange(fixture);

        assertEquals(1, server.requests().size());
        assertDoesNotThrow(fixture::close);
    }

    @Test
    @DisplayName("an open event stream takes events after its handler returned and ends with the server")
    void openEventStreamOutlivesItsHandler() throws Exception {
        var opened = new ArrayBlockingQueue<FakeRuntimeServer.EventStream>(1);
        var data = Generators.letterStrings(8, 20).next();
        var fixture = RuntimeFixture.create();
        fixture.start((_, response) -> opened.add(response.openEvents(200)));

        try (var channel = connect(fixture)) {
            var stream = opened.poll(5, TimeUnit.SECONDS);
            assertNotNull(stream);
            assertTrue(stream.awaitHandlerEnd(Duration.ofSeconds(5)), "the handler did not return");
            stream.send("late", data);
            fixture.close();

            assertTrue(readToEnd(channel).contains("event: late\ndata: " + data));
        }
    }

    /** Sends one authorized request and reads to the end, which the server reaches after the handler. */
    private static void exchange(RuntimeFixture fixture) throws IOException {
        try (var channel = connect(fixture)) {
            readToEnd(channel);
        }
    }

    private static SocketChannel connect(RuntimeFixture fixture) throws IOException {
        var channel = SocketChannel.open(StandardProtocolFamily.UNIX);
        channel.connect(UnixDomainSocketAddress.of(fixture.paths().socket()));
        channel.write(ByteBuffer.wrap(("GET /api/v1/status HTTP/1.1\r\nAuthorization: Bearer " + fixture.token()
                + "\r\n\r\n").getBytes(StandardCharsets.UTF_8)));
        return channel;
    }

    private static String readToEnd(SocketChannel channel) throws IOException {
        return new String(Channels.newInputStream(channel).readAllBytes(), StandardCharsets.UTF_8);
    }
}
