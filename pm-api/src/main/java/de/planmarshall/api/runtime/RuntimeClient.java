/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.runtime;

import java.io.IOException;
import java.io.Serial;
import java.nio.file.NoSuchFileException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.RuntimeUnreachableException;
import de.planmarshall.api.http.UnixSocketHttpClient;

/**
 * The authenticated client of the runtime's socket, shared by both client binaries: it adds the
 * credential to every request, re-reads it once and retries once on a {@code 401}, and, where it was
 * given an {@link RuntimeStarter}, starts the runtime on demand when none answers.
 */
public final class RuntimeClient {

    /**
     * Path of the runtime status endpoint, the liveness round trip.
     */
    @SuppressWarnings("java:S1075") // the daemon's documented wire path, fixed by the API contract, never configured
    public static final String STATUS_PATH = "/api/v1/status";

    private final UnixSocketHttpClient http;
    private final Authenticator authenticator;
    private final @Nullable RuntimeStarter starter;
    private final Map<String, String> fixedHeaders;

    /**
     * @param http          the socket client
     * @param authenticator the credential source
     * @param starter       the on-demand start, {@code null} for a client that never starts the
     *                      runtime
     * @param fixedHeaders  headers sent on every request
     */
    public RuntimeClient(UnixSocketHttpClient http, Authenticator authenticator, @Nullable RuntimeStarter starter,
                         Map<String, String> fixedHeaders) {
        this.http = Objects.requireNonNull(http, "http");
        this.authenticator = Objects.requireNonNull(authenticator, "authenticator");
        this.starter = starter;
        this.fixedHeaders = Map.copyOf(fixedHeaders);
    }

    /**
     * The client of a local session or operator command: runtime token, on-demand start.
     *
     * @param paths        the machine paths
     * @param tokenFile    the runtime token file
     * @param starter      the on-demand start, {@code null} for a command that never starts it
     * @param fixedHeaders headers sent on every request
     * @return the client
     */
    public static RuntimeClient local(MachinePaths paths, RuntimeTokenFile tokenFile, @Nullable RuntimeStarter starter,
                                      Map<String, String> fixedHeaders) {
        return new RuntimeClient(new UnixSocketHttpClient(paths.socket()), Authenticator.runtimeToken(tokenFile),
                starter, fixedHeaders);
    }

    /**
     * This client for reads that are repeated: an answer that has not arrived in full within the limit
     * is given up with an {@link IOException}. Never for an act, whose effect would be unknown, nor for an
     * event stream.
     *
     * @param limit the time a whole answer may take
     * @return the client with the limit
     */
    public RuntimeClient answeringWithin(Duration limit) {
        return new RuntimeClient(new UnixSocketHttpClient(http.socket(), limit), authenticator, starter, fixedHeaders);
    }

    /**
     * Sends a request and returns the open exchange after the response head.
     *
     * @param request the request
     * @return the exchange; the caller closes it
     * @throws RuntimeUnavailableException   if no runtime answers and none could be started
     * @throws CredentialUnreadableException if the credential cannot be read: nothing was taken
     * @throws UnauthorizedException         if the runtime answers {@code 401} after the retry
     * @throws InsecureRuntimeFileException  if the runtime-token check refuses a file
     * @throws IOException                   on a transport failure after the request was sent
     */
    public HttpExchange open(HttpRequest request) throws IOException {
        var started = false;
        var renewed = false;
        HttpExchange result = null;
        while (result == null) {
            var exchange = tryOpen(request, !started);
            if (exchange == null) {
                started = true;
            } else if (exchange.status() != 401) {
                result = exchange;
            } else {
                exchange.close();
                if (renewed || !renew()) {
                    throw new UnauthorizedException("The PM-MCP runtime refused the credential (401)");
                }
                renewed = true;
            }
        }
        return result;
    }

    /**
     * Opens one exchange; when no runtime answers and this attempt may start one, starts it.
     *
     * @return the exchange, or {@code null} when the runtime was started and the request is to be sent again
     */
    private @Nullable HttpExchange tryOpen(HttpRequest request, boolean mayStart) throws IOException {
        try {
            return http.open(withHeaders(request, credential()));
        } catch (NoSuchFileException | RuntimeUnreachableException e) {
            if (starter == null || !mayStart) {
                throw new RuntimeUnavailableException("The PM-MCP runtime is not running (" + http.socket() + ")",
                        e);
            }
            start(starter);
            renew();
            return null;
        }
    }

    /** Starts the runtime; a start that fails sent nothing, so it is never taken for a broken exchange. */
    private static void start(RuntimeStarter starter) throws IOException {
        try {
            starter.ensureRunning();
        } catch (RuntimeUnavailableException | InsecureRuntimeFileException e) {
            throw e;
        } catch (IOException e) {
            throw new RuntimeUnavailableException("The PM-MCP runtime could not be started: " + e.getMessage(), e);
        }
    }

    private Authenticator.Credential credential() throws IOException {
        try {
            return authenticator.credential();
        } catch (NoSuchFileException | InsecureRuntimeFileException e) {
            throw e;
        } catch (IOException e) {
            throw unreadableCredential(e);
        }
    }

    private boolean renew() throws IOException {
        try {
            return authenticator.renew();
        } catch (InsecureRuntimeFileException e) {
            throw e;
        } catch (IOException e) {
            throw unreadableCredential(e);
        }
    }

    private static CredentialUnreadableException unreadableCredential(IOException cause) {
        return new CredentialUnreadableException(
                "The credential of the PM-MCP runtime could not be read: " + cause.getMessage(), cause);
    }

    /**
     * Sends a request and reads the whole response.
     *
     * @param request the request
     * @return the response
     * @throws IOException as {@link #open(HttpRequest)}
     */
    public HttpResponse send(HttpRequest request) throws IOException {
        try (var exchange = open(request)) {
            return new HttpResponse(exchange.status(), exchange.header("Content-Type"), exchange.readBody());
        }
    }

    /**
     * The liveness round trip: an authenticated {@code GET /api/v1/status} answered {@code 200},
     * without starting anything.
     *
     * @return {@code true} if a runtime answered
     * @throws InsecureRuntimeFileException if the runtime-token check refuses a file
     */
    public boolean isLive() throws InsecureRuntimeFileException {
        try {
            var credential = authenticator.credential();
            try (var exchange = http.open(withHeaders(HttpRequest.get(STATUS_PATH), credential))) {
                if (exchange.status() == 401) {
                    authenticator.renew();
                }
                exchange.readBody();
                return exchange.status() == 200;
            }
        } catch (InsecureRuntimeFileException e) {
            throw e;
        } catch (IOException _) {
            // absent token, no listener, or a runtime still starting: not live
            return false;
        }
    }

    private HttpRequest withHeaders(HttpRequest request, Authenticator.Credential credential) {
        var headers = new LinkedHashMap<>(fixedHeaders);
        headers.putAll(request.headers());
        headers.put(credential.header(), credential.value());
        return new HttpRequest(request.method(), request.target(), headers, request.body());
    }

    /** The credential is there and cannot be read: nothing was sent, and nothing is known of the runtime. */
    public static final class CredentialUnreadableException extends IOException {

        @Serial
        private static final long serialVersionUID = 1L;

        private CredentialUnreadableException(String message, IOException cause) {
            super(message, cause);
        }
    }
}
