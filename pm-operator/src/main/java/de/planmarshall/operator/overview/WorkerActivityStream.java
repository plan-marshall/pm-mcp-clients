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

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.SseEvent;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.process.ActivityEntry;

/**
 * The live stream of one task's activity, open while the level of its worker is shown
 * ({@code doc/design/terminal-client/16-plan-view.adoc#activity}).
 *
 * <p>The stream delivers each entry of the journal as the event {@code activity}. It can lose
 * entries: it says so with {@code reset}, and a connection replays nothing of what was journaled
 * before it opened, because the client sends no position. Both are reported as
 * {@link Listener#lost()}, on which the level reads its activity again: after every connection
 * that opens, the first one too, since entries can be journaled between the level's read and the
 * connection. A runtime that answers the stream's request with anything but an event stream serves
 * none: this stream then ends and asks no more, and the level stays what its reads make it.
 *
 * <p>Every member of an entry is untrusted; this class reads an entry and draws nothing.
 */
final class WorkerActivityStream implements AutoCloseable {

    private static final long RECONNECT_MILLIS = 1000L;

    /** Opens the request of the stream. */
    @FunctionalInterface
    interface Connector {

        /**
         * @return the open exchange of the stream's request
         * @throws IOException when the runtime cannot be reached
         */
        HttpExchange open() throws IOException;
    }

    /** What the stream reports to the level it belongs to. */
    interface Listener {

        /**
         * @param entry an entry the stream delivered
         */
        void entry(ActivityEntry entry);

        /** A connection of the stream opened, or the stream said that it lost entries. */
        void lost();
    }

    private final Connector connector;
    private final Listener listener;
    private final AtomicBoolean open = new AtomicBoolean(true);
    private final AtomicReference<@Nullable HttpExchange> exchange = new AtomicReference<>();
    private final Thread thread;

    /**
     * @param connector opens the request of the stream
     * @param listener  takes what the stream reports
     */
    WorkerActivityStream(Connector connector, Listener listener) {
        this.connector = Objects.requireNonNull(connector, "connector");
        this.listener = Objects.requireNonNull(listener, "listener");
        this.thread = new Thread(this::follow, "pm-activity-sse");
        this.thread.setDaemon(true);
    }

    /** Starts following the stream on a thread of its own. */
    void start() {
        thread.start();
    }

    /** @return whether the stream has neither been closed nor ended for a runtime that serves none */
    boolean isOpen() {
        return open.get();
    }

    /**
     * Closes the stream: its connection is closed at once and no further event is read. A report
     * that is under way when the stream closes still ends.
     */
    @Override
    public void close() {
        open.set(false);
        closeQuietly(exchange.getAndSet(null));
        thread.interrupt();
    }

    private void follow() {
        while (open.get()) {
            boolean served = followOnce();
            if (!served || !pause()) {
                open.set(false);
            }
        }
    }

    /**
     * Follows one connection until it ends.
     *
     * @return {@code false} when the runtime serves no stream, so that none is asked for again
     */
    private boolean followOnce() {
        try (var current = connector.open()) {
            if (current.status() != 200 || !current.isEventStream()) {
                return false;
            }
            exchange.set(current);
            if (open.get()) {
                listener.lost();
            }
            var events = current.events();
            var event = open.get() ? events.next() : null;
            while (event != null && open.get()) {
                report(event);
                event = events.next();
            }
        } catch (IOException _) {
            // The connection ended, or the level was left and closed it: the loop decides which.
        } finally {
            exchange.set(null);
        }
        return true;
    }

    private void report(SseEvent event) {
        if (EventName.RESET.wire().equals(event.event())) {
            listener.lost();
        } else if (EventName.ACTIVITY.wire().equals(event.event())) {
            var entry = entryOf(event.data());
            if (entry != null) {
                listener.entry(entry);
            }
        }
    }

    /**
     * @param data the data of an {@code activity} event
     * @return the entry it carries, or {@code null} for data that is no JSON object
     */
    static @Nullable ActivityEntry entryOf(@Nullable String data) {
        if (data == null || data.isBlank()) {
            return null;
        }
        try {
            var object = JsonTree.asObject(JsonTree.parse(data));
            return object != null ? ActivityEntry.fromMap(object) : null;
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * Waits before the next connection.
     *
     * @return {@code false} when the wait was interrupted, which is how a close ends it
     */
    private boolean pause() {
        if (!open.get()) {
            return false;
        }
        try {
            Thread.sleep(RECONNECT_MILLIS);
            return true;
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static void closeQuietly(@Nullable HttpExchange current) {
        if (current == null) {
            return;
        }
        try {
            current.close();
        } catch (IOException _) {
            // The connection is gone either way.
        }
    }
}
