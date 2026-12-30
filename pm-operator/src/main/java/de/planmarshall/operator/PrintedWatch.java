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

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.SseEvent;
import de.planmarshall.api.http.SseReader;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.overview.OverviewFullScreenApp;

import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

/**
 * The one loop of a printed watch ({@code status --watch}, {@code system --watch}): the view is
 * printed, and printed again whenever an event of the runtime's stream changes it, until the
 * stream ends or the operator ends the verb with {@code Ctrl+C}
 * ({@code 15-overview.adoc#status-tree}, {@code 25-system.adoc#commands}).
 *
 * <p>A stream that cannot be opened is a refusal: a watch that never started must not look like
 * one that ended. A stream that is lost while it is followed is said too, on the error stream
 * with exit {@code 1}: the operator ends a watch, so one that ends by itself has lost the runtime,
 * and a silent end would leave the last print standing as if it were still true.
 */
final class PrintedWatch {

    /** The events that change the figures of the system view. */
    private static final Set<String> SYSTEM_EVENTS = Set.of("system.metrics", "runtime.draining",
                        "runtime.drain_withdrawn");

    private PrintedWatch() {
    }

    /**
     * The two outputs of the verb that watches.
     *
     * @param out the verb's output
     * @param err the verb's error output
     */
    record Streams(PrintWriter out, PrintWriter err) {
    }

    /** One print of the watched view. */
    @FunctionalInterface
    interface View {

        /**
         * Prints the view as it is now.
         *
         * @throws IOException when the runtime cannot be read
         */
        void print() throws IOException;
    }

    /**
     * @param name the name of an event
     * @return whether the event changes what {@code system} prints
     */
    static boolean changesSystem(String name) {
        return SYSTEM_EVENTS.contains(name);
    }

    /**
     * @param name the name of an event
     * @return whether the event changes what {@code status} prints: the work, or the runtime's line
     */
    static boolean changesStatus(String name) {
        return OverviewFullScreenApp.isStructuralChange(name) || changesSystem(name);
    }

    /**
     * Prints the view, says that it is watched, and prints it again on every event that changes
     * it.
     *
     * @param context the operator context
     * @param streams the verb's output and its error output
     * @param verb    the verb as the operator typed it, for the refusal
     * @param changes whether an event of the given name changes the view
     * @param view    the print of the view
     * @return {@code 1} when the stream ended or broke, which is said on the error output;
     *         {@code 0} when the operator ended the watch inside the console with {@code Ctrl+C},
     *         which as one shell command ends the process and never returns here
     * @throws IOException              when the runtime cannot be read
     * @throws OperatorRefusedException when the stream cannot be opened
     */
    static int follow(OperatorContext context, Streams streams, String verb, Predicate<String> changes,
                        View view) throws IOException {
        var out = streams.out();
        var locale = context.clientEnvironment().locale();
        var ended = new AtomicBoolean();
        try (var exchange = context.runtime(false).open(HttpRequest.get("/api/v1/events"))) {
            if (exchange.status() != 200) {
                throw new OperatorRefusedException(verb,
                                    new HttpResponse(exchange.status(), exchange.header("Content-Type"),
                                                        exchange.readBody()));
            }
            if (!exchange.isEventStream()) {
                throw new OperatorRefusedException(MessageCatalogue.format(locale, "operator.watch.no_stream",
                                    Map.of("verb", verb)));
            }
            // Inside the console the interrupt would end the process, and the console with it: there
            // Ctrl+C closes the stream, which ends the watch and nothing else.
            var terminal = context.scopedTerminal();
            var previous = terminal == null ? null
                                : terminal.handle(Terminal.Signal.INT, _ -> endWatch(exchange, ended));
            try {
                view.print();
                out.println(MessageCatalogue.format(locale, "operator.watch.following", Map.of()));
                out.flush();
                printOnChanges(exchange.events(), out, changes, view);
            } finally {
                if (terminal != null) {
                    terminal.handle(Terminal.Signal.INT, previous);
                }
            }
        }
        out.flush();
        if (ended.get()) {
            return 0;
        }
        RefusalRenderer.local(streams.err(), context, "operator.watch.stream_lost", Map.of("verb", verb));
        streams.err().flush();
        return PmOperator.EXIT_FAILURE;
    }

    private static void printOnChanges(SseReader events, PrintWriter out, Predicate<String> changes, View view)
                        throws IOException {
        SseEvent event;
        while ((event = nextOrEnd(events)) != null) {
            if (changes.test(nameOf(event))) {
                out.println();
                view.print();
                out.flush();
            }
        }
    }

    /** Ends the watch the operator interrupted: the closed stream ends the read that waits on it. */
    private static void endWatch(HttpExchange exchange, AtomicBoolean ended) {
        ended.set(true);
        try {
            exchange.close();
        } catch (IOException _) {
            // the stream is gone either way, which is what the interrupt asks for
        }
    }

    /**
     * @param events the stream
     * @return the next event, or {@code null} when the stream ended or broke: either way the watch
     *         has lost the runtime, which its caller says
     */
    private static @Nullable SseEvent nextOrEnd(SseReader events) {
        try {
            return events.next();
        } catch (IOException _) {
            return null;
        }
    }

    private static String nameOf(SseEvent event) {
        @Nullable Map<String, Object> envelope = null;
        try {
            envelope = JsonTree.asObject(JsonTree.parse(event.data()));
        } catch (IOException _) {
            // an event whose data is no JSON is named by the stream alone
        }
        return ConsoleNotice.nameOf(event.event(), envelope == null ? Map.of() : envelope);
    }
}
