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

import java.io.IOError;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.operator.actions.WorkActionsClient;

/**
 * The prompt of a decision whose answers its chat holds
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc#t-decision-chat}). It reads one line and
 * follows the events of the chat meanwhile: once they end the hold, the prompt ends without a key, so that
 * the decision is asked again as it stands. A stream that does not open or breaks off is opened again, and
 * the hold is read each time.
 */
final class HeldPrompt {

    /** How long a stream that did not open or broke off is left alone before it is opened again. */
    private static final long REOPEN_MILLIS = 1_000L;

    /** The events that write a reply on; none of them ends it. */
    private static final Set<String> WRITING = Set.of("chat.turn.delta", "chat.turn.progress");

    private enum Signal {
        /** The chat or a decision changed, or the stream was opened again: the hold is read again. */
        CHANGED,
        /** The line was entered, or its reading ended. */
        INPUT
    }

    /** What ended a prompt no line was entered at. */
    private enum End {
        RELEASED,
        INTERRUPTED,
        LEFT
    }

    /**
     * What the prompt ended with.
     *
     * @param line      the line entered, or {@code null} when the hold ended first
     * @param halfTyped what was typed and not entered when the hold ended, empty otherwise
     */
    record Outcome(@Nullable String line, String halfTyped) {
    }

    private final Supplier<@Nullable HttpExchange> source;
    private final LineReader reader;
    private final String prompt;
    private final BooleanSupplier released;
    private final BlockingQueue<Signal> signals = new LinkedBlockingQueue<>();
    /** Whether a change waits to be read, so that a run of events is read once. */
    private final AtomicBoolean changePending = new AtomicBoolean();
    private final AtomicBoolean finished = new AtomicBoolean();
    /** Released when the prompt ends: no stream is opened any more. */
    private final CountDownLatch over = new CountDownLatch(1);
    /** The stream followed now, which the end of the prompt closes. */
    private final AtomicReference<@Nullable HttpExchange> followed = new AtomicReference<>();
    /** Whether a {@code Ctrl+C} of the operator arrived before the hold ended. */
    private final AtomicBoolean givenUp = new AtomicBoolean();
    private volatile End end = End.RELEASED;
    private volatile @Nullable String line;
    private final AtomicReference<String> halfTyped;

    private HeldPrompt(Supplier<@Nullable HttpExchange> source, LineReader reader, String prompt, String prefill,
                        BooleanSupplier released) {
        this.source = source;
        this.reader = reader;
        this.prompt = prompt;
        this.halfTyped = new AtomicReference<>(prefill);
        this.released = released;
    }

    /**
     * Asks once.
     *
     * @param client    reads the events
     * @param kind      the kind of the chat's subject
     * @param subjectId the id of the chat's subject
     * @param reader    reads the line
     * @param prompt    the prompt as it is drawn
     * @param prefill   what stands behind the prompt already, or empty
     * @param released  reads whether the hold ended or has another reason by now
     * @return the line, or the end of the hold
     */
    static Outcome ask(WorkActionsClient client, String kind, String subjectId, LineReader reader, String prompt,
                        String prefill, BooleanSupplier released) {
        Supplier<@Nullable HttpExchange> source = () -> open(client, kind, subjectId);
        var events = source.get();
        // The hold can end before its events are followed.
        if (events != null && released.getAsBoolean()) {
            ChatStreamFollower.closeQuietly(events);
            return new Outcome(null, prefill);
        }
        return new HeldPrompt(source, reader, prompt, prefill, released).ask(events);
    }

    private static @Nullable HttpExchange open(WorkActionsClient client, String kind, String subjectId) {
        try {
            var opened = client.openEvents(kind, subjectId);
            if (opened.status() == 200) {
                return opened;
            }
            ChatStreamFollower.closeQuietly(opened);
        } catch (IOException _) {
            // It is opened again; a key at the prompt reads the hold as well.
        }
        return null;
    }

    private Outcome ask(@Nullable HttpExchange events) {
        var terminal = reader.getTerminal();
        var previousInt = terminal.handle(Terminal.Signal.INT, Terminal.SignalHandler.SIG_IGN);
        var input = Thread.ofPlatform().daemon(true).name("held-prompt-input").start(this::readInput);
        Thread.ofPlatform().daemon(true).name("held-prompt-events").start(() -> watch(events));
        try {
            awaitEnd();
        } finally {
            finished.set(true);
            over.countDown();
            closeFollowed();
            ChatStreamFollower.joinInputThread(terminal, input, previousInt);
        }
        var entered = line;
        if (entered != null) {
            return new Outcome(entered, "");
        }
        if (end == End.INTERRUPTED) {
            throw new StartPrompt.InterruptException();
        }
        if (end == End.LEFT || Thread.currentThread().isInterrupted()) {
            throw new StartPrompt.StartLeftException();
        }
        return new Outcome(null, halfTyped.get());
    }

    private void awaitEnd() {
        try {
            while (signals.take() == Signal.CHANGED) {
                changePending.set(false);
                if (released.getAsBoolean()) {
                    return;
                }
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    /** Follows the events until the prompt ends, and opens their stream again whenever it is gone. */
    private void watch(@Nullable HttpExchange first) {
        try {
            var events = first;
            do {
                if (events != null) {
                    follow(events);
                }
                if (over.await(REOPEN_MILLIS, TimeUnit.MILLISECONDS)) {
                    return;
                }
                events = source.get();
                // What happened while no stream was followed is told by none.
                changed();
            } while (true);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private void closeFollowed() {
        var events = followed.getAndSet(null);
        if (events != null) {
            ChatStreamFollower.closeQuietly(events);
        }
    }

    private void follow(HttpExchange events) {
        followed.set(events);
        if (finished.get()) {
            // The prompt ended while the stream was opened, so its end closed none.
            closeFollowed();
            return;
        }
        try {
            var stream = events.events();
            for (var event = stream.next(); event != null; event = stream.next()) {
                var name = ChatStreamFollower.eventName(event);
                if (name != null && (name.startsWith("chat.") || name.startsWith("decision."))
                                    && !WRITING.contains(name)) {
                    changed();
                }
            }
        } catch (IOException _) {
            // The stream broke, or the prompt ended and closed it.
        } finally {
            closeFollowed();
        }
    }

    private void changed() {
        if (changePending.compareAndSet(false, true)) {
            signals.add(Signal.CHANGED);
        }
    }

    private void readInput() {
        try {
            ChatStreamFollower.markingInterrupts(reader, this::giveUp, this::readLine);
        } finally {
            signals.add(Signal.INPUT);
        }
    }

    private void giveUp() {
        if (!finished.get()) {
            givenUp.set(true);
        }
    }

    /** The interrupt has two senders, the operator and the end of the hold, as at the chat's writing prompt. */
    private void readLine() {
        try {
            line = reader.readLine(prompt, null, (Character) null, halfTyped.get());
        } catch (UserInterruptException e) {
            if (!finished.get() || givenUp.get()) {
                end = End.INTERRUPTED;
            } else {
                var partial = e.getPartialLine();
                halfTyped.set(partial == null ? "" : partial);
                end = End.RELEASED;
            }
        } catch (EndOfFileException | IOError _) {
            end = End.LEFT;
        }
    }
}
