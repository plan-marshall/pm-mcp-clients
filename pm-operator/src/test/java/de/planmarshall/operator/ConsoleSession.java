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

import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jspecify.annotations.Nullable;

import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

/**
 * The console against the mock runtime on a virtual terminal: a test types keys, waits for what the
 * console draws, and reads the bytes it wrote. The console runs on its own thread, as it does in
 * the program; {@link #eventReader()} is the reader the event stream's thread would print above.
 */
final class ConsoleSession implements AutoCloseable {

    /** How long a wait for the console may take. */
    static final Duration AWAIT = Duration.ofSeconds(20);

    private final MockRuntime runtime;
    private final VirtualScreenTerminal virtual;
    private final OperatorContext context;
    private final PmConsole console;
    private final LineReader eventReader;
    private final AtomicInteger exitCode = new AtomicInteger(-1);
    private @Nullable Thread thread;

    private ConsoleSession(MockRuntime runtime, VirtualScreenTerminal virtual, OperatorContext context,
                        LineReader eventReader) {
        this.runtime = runtime;
        this.virtual = virtual;
        this.context = context;
        this.console = new PmConsole(context);
        this.eventReader = eventReader;
    }

    /**
     * @param scenario the scenario of the mock runtime, with {@code #state} for a state other than
     *                 its start
     * @return the console, not yet running, in English on a terminal that shows desktop
     *         notifications, so that a test can count them
     * @throws IOException if the runtime or the terminal cannot be started
     */
    static ConsoleSession start(String scenario) throws IOException {
        return start(scenario, null);
    }

    /**
     * Starts the mock runtime on the scenario and builds the console on a virtual terminal, with the
     * clock the console reads.
     *
     * @param scenario the scenario of the mock runtime, with {@code #state} for a state other than
     *                 its start
     * @param clock    the clock of the console, or {@code null} for the system's
     * @return the console, not yet running
     * @throws IOException if the runtime or the terminal cannot be started
     */
    static ConsoleSession start(String scenario, @Nullable Clock clock) throws IOException {
        var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(scenario).timing(MockTiming.ORDERED)
                            .build());
        var self = ProcessHandle.current();
        Files.writeString(runtime.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}", StandardCharsets.UTF_8);
        var virtual = VirtualScreenTerminal.create(200, 50);
        var environment = new HashMap<>(runtime.environment());
        environment.put("LANG", "en_US.UTF-8");
        environment.put("TERM_PROGRAM", "iTerm.app");
        var context = new OperatorContext(environment, runtime.base().getParent(), true,
                            ClientEnvironment.capture(environment), virtual::terminal, null, clock);
        return new ConsoleSession(runtime, virtual, context,
                            LineReaderBuilder.builder().terminal(virtual.terminal()).build());
    }

    /** Runs the console on its own thread. */
    void run() {
        thread = Thread.ofPlatform().start(() -> {
            try {
                exitCode.set(console.run());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    /** @return the terminal the console draws on */
    VirtualScreenTerminal virtual() {
        return virtual;
    }

    /** @return the console */
    PmConsole console() {
        return console;
    }

    /** @return the context of the console, for a verb a test runs as the console would */
    OperatorContext context() {
        return context;
    }

    /** @return the reader the event stream's thread prints above */
    LineReader eventReader() {
        return eventReader;
    }

    /** @return the mock runtime the console talks to */
    MockRuntime runtime() {
        return runtime;
    }

    /** @return the exit code of the console, or {@code -1} while it runs */
    int exitCode() {
        return exitCode.get();
    }

    /** @return whether the console's thread has ended */
    boolean ended() {
        var running = thread;
        return running != null && !running.isAlive();
    }

    void awaitScreen(String text) {
        await(() -> virtual.screen().lines().stream().anyMatch(line -> line.contains(text)), text);
    }

    void awaitRaw(String text) {
        await(() -> virtual.rawOutput().contains(text), text);
    }

    /**
     * Waits until the console's raw output holds the text as often as given.
     *
     * @param text  the text
     * @param times how often it must have been written
     */
    void awaitRaw(String text, int times) {
        await(() -> count(virtual.rawOutput(), text) >= times, times + " times " + text);
    }

    /**
     * Waits until the console wrote the text after a point of its raw output.
     *
     * @param from the length of the raw output at that point
     * @param text the text
     */
    void awaitRawSince(int from, String text) {
        await(() -> virtual.rawOutput().substring(from).contains(text), text);
    }

    void awaitPrompt() {
        await(() -> promptLine(virtual.screen().lines()) >= 0, "the console's prompt");
    }

    void awaitEnd() {
        await(this::ended, "the end of the console");
    }

    private void await(BooleanSupplier condition, String what) {
        try {
            // Test classes run side by side: without this, the wait takes the uncaught exception of
            // any thread of the JVM, another class's included, for its own failure.
            Awaitility.await().dontCatchUncaughtExceptions().atMost(AWAIT).pollInterval(Duration.ofMillis(20))
                                .until(condition::getAsBoolean);
        } catch (ConditionTimeoutException _) {
            fail("the console did not show in time: " + what + "\nScreen:\n"
                                + String.join("\n", virtual.screen().lines()) + "\nRaw:\n" + virtual.rawOutput());
        }
    }

    @Override
    public void close() throws Exception {
        var running = thread;
        if (running != null) {
            console.stop();
            virtual.endOfInput();
            running.join(AWAIT);
        }
        virtual.close();
        runtime.close();
    }

    /**
     * @param lines the screen
     * @return the row of the console's prompt when it is the last thing on the screen and nothing is
     *         typed at it, else {@code -1}
     */
    static int promptLine(List<String> lines) {
        for (int row = lines.size() - 1; row >= 0; row--) {
            var line = lines.get(row).strip();
            if (!line.isEmpty()) {
                return line.startsWith("pm") && line.endsWith("\u203a") ? row : -1;
            }
        }
        return -1;
    }

    /**
     * @param text   the text searched
     * @param needle the text counted
     * @return how often the text holds the needle
     */
    static int count(String text, String needle) {
        int found = 0;
        int at = text.indexOf(needle);
        while (at >= 0) {
            found++;
            at = text.indexOf(needle, at + needle.length());
        }
        return found;
    }
}
