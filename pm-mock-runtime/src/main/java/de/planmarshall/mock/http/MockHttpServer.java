/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.http;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;


import org.jspecify.annotations.Nullable;

import de.cuioss.tools.logging.CuiLogger;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.ApiErrorCode;

/**
 * Minimal HTTP/1.1 and Server-Sent Events server over JDK {@link ServerSocketChannel}. Supports
 * both Unix domain sockets and loopback TCP addresses.
 */
public final class MockHttpServer implements AutoCloseable {

    private static final CuiLogger LOGGER = new CuiLogger(MockHttpServer.class);

    /** The one text of a fault the runtime cannot attribute to the request. */
    private static final String FAULT_MESSAGE = "The runtime failed on the request";

    private final ServerSocketChannel server;
    private final MockHttpHandler handler;
    private final @Nullable Path unixSocketPath;
    /** The route whose body is a recording of speech. */
    private static final String RECORDING_PATH = MachineApiPaths.TRANSCRIPTIONS;

    private final List<MockHttpRequest> requests = new CopyOnWriteArrayList<>();
    private final BlockingQueue<MockHttpRequest> arrivals = new LinkedBlockingQueue<>();
    private final Thread acceptor;
    private volatile boolean closed;

    private MockHttpServer(ServerSocketChannel server, MockHttpHandler handler, @Nullable Path unixSocketPath) {
        this.server = server;
        this.handler = handler;
        this.unixSocketPath = unixSocketPath;
        this.acceptor = Thread.ofPlatform().daemon().name("mock-http-acceptor-" + server).start(this::acceptLoop);
    }

    /**
     * Starts an HTTP server on a Unix domain socket.
     *
     * @param socketPath the path of the Unix domain socket
     * @param handler    the request handler
     * @return the running server
     * @throws IOException on socket bind failure
     */
    public static MockHttpServer startUnix(Path socketPath, MockHttpHandler handler) throws IOException {
        Objects.requireNonNull(socketPath, "socketPath");
        Objects.requireNonNull(handler, "handler");
        Files.deleteIfExists(socketPath);
        var server = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
        try {
            server.bind(UnixDomainSocketAddress.of(socketPath));
            return new MockHttpServer(server, handler, socketPath);
        } catch (IOException e) {
            server.close();
            throw e;
        }
    }

    /**
     * Starts an HTTP server on a loopback TCP port.
     *
     * @param port    the TCP port (0 to let the OS assign an ephemeral port)
     * @param handler the request handler
     * @return the running server
     * @throws IOException on socket bind failure
     */
    public static MockHttpServer startTcp(int port, MockHttpHandler handler) throws IOException {
        Objects.requireNonNull(handler, "handler");
        var server = ServerSocketChannel.open();
        try {
            server.bind(new InetSocketAddress("127.0.0.1", port));
            return new MockHttpServer(server, handler, null);
        } catch (IOException e) {
            server.close();
            throw e;
        }
    }

    /**
     * @return the local socket address
     */
    public @Nullable SocketAddress localAddress() {
        try {
            return server.getLocalAddress();
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * @return the bound TCP port if listening on TCP, or -1 if listening on a Unix domain socket
     */
    public int port() {
        var addr = localAddress();
        return addr instanceof InetSocketAddress inet ? inet.getPort() : -1;
    }

    /**
     * @return the list of all requests received so far in arrival order
     */
    public List<MockHttpRequest> requests() {
        return List.copyOf(requests);
    }

    /**
     * Waits for the next request to arrive.
     *
     * @param timeout the maximum duration to wait
     * @return the next request, or {@code null} if timed out
     * @throws InterruptedException if interrupted while waiting
     */
    public MockHttpRequest awaitRequest(Duration timeout) throws InterruptedException {
        return arrivals.poll(timeout.toMillis(), TimeUnit.MILLISECONDS);
    }

    private void acceptLoop() {
        while (!closed && server.isOpen()) {
            try {
                var channel = server.accept();
                Thread.ofVirtual().name("mock-http-worker").start(() -> serve(channel));
            } catch (IOException _) {
                if (closed || !server.isOpen()) {
                    return;
                }
            }
        }
    }

    private void serve(SocketChannel channel) {
        try (channel;
             var in = new BufferedInputStream(Channels.newInputStream(channel));
             var out = Channels.newOutputStream(channel)) {
            var request = readRequest(in);
            if (request == null) {
                return;
            }
            // A recording is never kept: the log of received requests holds the request without it.
            var logged = RECORDING_PATH.equals(request.path())
                    ? new MockHttpRequest(request.method(), request.target(), request.headers(), new byte[0],
                            request.receivedNanos())
                    : request;
            requests.add(logged);
            arrivals.add(logged);
            var response = new MockHttpResponse(out);
            invokeHandler(request, response);
        } catch (IOException _) {
            // Client closed connection
        }
    }

    /**
     * Runs the handler. A request the handler leaves unanswered, or one it fails on, is answered
     * {@code 500} with the catalogue's {@code internal_fault}, the code of a fault the runtime cannot
     * attribute to the request.
     */
    private void invokeHandler(MockHttpRequest request, MockHttpResponse response) throws IOException {
        try {
            handler.handle(request, response);
            if (!response.isCommitted()) {
                sendInternalFault(response, "The request was not answered");
            }
            // HTTP server boundary: a handler failure is answered 500 and must not kill the listener
            // cui-rewrite:disable InvalidExceptionUsageRecipe
        } catch (IOException | RuntimeException e) {
            // what failed stays in the log: a message may carry a path or other detail the client must not read
            LOGGER.debug(e, "A handler failed on %s %s", request.method(), request.path());
            if (!response.isCommitted()) {
                sendInternalFault(response, FAULT_MESSAGE);
            }
        }
    }

    private static void sendInternalFault(MockHttpResponse response, String message) throws IOException {
        response.send(ApiErrorCode.INTERNAL_FAULT.status(), "application/json",
                JsonTree.write(Map.of("error", ApiErrorCode.INTERNAL_FAULT.wire(), "message", message)));
    }

    private static @Nullable MockHttpRequest readRequest(InputStream in) throws IOException {
        var requestLine = readLine(in);
        if (requestLine == null || requestLine.isBlank()) {
            return null;
        }
        var receivedNanos = System.nanoTime();
        var parts = requestLine.split(" ");
        if (parts.length < 2) {
            return null;
        }
        var method = parts[0];
        var target = parts[1];

        var headers = new LinkedHashMap<String, String>();
        String line;
        while ((line = readLine(in)) != null && !line.isEmpty()) {
            var colon = line.indexOf(':');
            if (colon > 0) {
                var name = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
                var value = line.substring(colon + 1).trim();
                headers.put(name, value);
            }
        }

        var length = 0;
        var lengthHeader = headers.get("content-length");
        if (lengthHeader != null) {
            try {
                length = Integer.parseInt(lengthHeader);
            } catch (NumberFormatException _) {
                // Ignore malformed content-length header and treat as 0
                length = 0;
            }
        }

        var body = length > 0 ? in.readNBytes(length) : new byte[0];
        return new MockHttpRequest(method, target, headers, body, receivedNanos);
    }

    private static @Nullable String readLine(InputStream in) throws IOException {
        var bytes = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) >= 0 && b != '\n') {
            bytes.write(b);
        }
        if (b < 0 && bytes.size() == 0) {
            return null;
        }
        var text = bytes.toString(StandardCharsets.UTF_8);
        return text.endsWith("\r") ? text.substring(0, text.length() - 1) : text;
    }

    @Override
    public synchronized void close() throws IOException {
        if (!closed) {
            closed = true;
            try {
                server.close();
            } finally {
                acceptor.interrupt();
                if (unixSocketPath != null) {
                    Files.deleteIfExists(unixSocketPath);
                }
            }
        }
    }
}
