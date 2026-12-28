/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import java.io.ByteArrayOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.jline.terminal.Size;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.ExternalTerminal;
import org.jspecify.annotations.Nullable;

/**
 * An in-memory virtual terminal for the full-screen tests: a JLine {@link ExternalTerminal} over a
 * scripted input and an ANSI parser that turns everything the view drew into screen lines.
 *
 * <p>It records what a test needs to assert about a full-screen view: the exact lines at a given
 * width and height, the rows drawn inverted (the selection), whether the alternate screen is
 * active and how often it was entered and left, whether the cursor is visible, and whether a resize
 * reached the drawing.
 *
 * <p>The parser understands the subset of ANSI that {@code Display} and the capabilities of an
 * {@code xterm} terminal use: cursor addressing and movement, erase in line and display, SGR
 * (inverse, bold, dim, and the basic foreground colours), the private modes 1049/47/1047 (alternate
 * screen) and 25 (cursor), OSC, and the string introducers. Everything else is skipped.
 */
public final class VirtualScreenTerminal implements AutoCloseable {

    /** Generous, so that a redraw on a loaded runner is waited out and not read as a lost key. */
    private static final Duration KEY_WAIT = Duration.ofSeconds(15);
    private static final Duration KEY_POLL = Duration.ofMillis(10);
    private static final Duration SHOWN_WAIT = Duration.ofSeconds(10);

    private final ScriptedInput input = new ScriptedInput();
    private final NotifyingOutput output = new NotifyingOutput();
    private final ExternalTerminal terminal;
    private int columns;
    private int rows;
    private int mark;
    private volatile boolean closed;
    private final Duration shownWait;
    /** Why a text was never answered, noted by the typing thread for the one that closes the terminal. */
    private final AtomicReference<@Nullable AssertionError> notShown = new AtomicReference<>();

    private VirtualScreenTerminal(int columns, int rows, Duration shownWait) throws IOException {
        this.shownWait = shownWait;
        this.columns = columns;
        this.rows = rows;
        terminal = new FrameTerminal(input, output);
        terminal.setOnClose(() -> closed = true);
        terminal.setSize(Size.of(columns, rows));
        // ExternalTerminal starts its pump thread on resume; without it no key ever reaches the reader.
        terminal.resume();
    }

    /**
     * @param columns the width in columns
     * @param rows    the height in lines
     * @return a terminal with an empty script and an empty screen
     * @throws IOException if the terminal cannot be created
     */
    public static VirtualScreenTerminal create(int columns, int rows) throws IOException {
        return create(columns, rows, SHOWN_WAIT);
    }

    /**
     * @param columns   the width in columns
     * @param rows      the height in lines
     * @param shownWait how long a text is waited for before the keys that answer it are typed
     * @return a terminal with an empty script and an empty screen
     * @throws IOException if the terminal cannot be created
     */
    static VirtualScreenTerminal create(int columns, int rows, Duration shownWait) throws IOException {
        return new VirtualScreenTerminal(columns, rows, shownWait);
    }

    /**
     * @param keys the keys to type verbatim
     * @return this terminal
     */
    public VirtualScreenTerminal type(String keys) {
        input.type(keys);
        return this;
    }

    /**
     * Types the keys once the dialogue has printed a text, as an operator does who reads the question
     * before answering it. The caller goes on at once, so it can run the dialogue on its own thread. A
     * text that does not appear in time is answered with nothing: the input ends, and {@link #close()}
     * fails the test.
     *
     * @param printed what the dialogue has printed so far
     * @param text    the text that shows the question
     * @param keys    the keys to type verbatim
     */
    public void typeOnceShown(Supplier<String> printed, String text, String keys) {
        Thread.ofPlatform().daemon(true).name("typing-operator").start(() -> {
            if (shownInTime(() -> printed.get().contains(text), "\"" + text + "\"", keys)) {
                type(keys);
            }
        });
    }

    /**
     * Types each line once the dialogue has printed its prompt once more, and then ends the input. A
     * prompt that does not appear in time is answered with nothing, as in
     * {@link #typeOnceShown(Supplier, String, String)}.
     *
     * @param printed what the dialogue has printed so far
     * @param prompt  the text that ends each prompt
     * @param keys    the lines to type
     */
    public void typeEachOncePrompted(Supplier<String> printed, String prompt, String keys) {
        var lines = keys.lines().toList();
        Thread.ofPlatform().daemon(true).name("answering-operator").start(() -> {
            for (var answered = 0; answered < lines.size(); answered++) {
                var before = answered;
                if (!shownInTime(() -> printed.get().split(Pattern.quote(prompt), -1).length - 1 > before,
                                    "prompt " + (answered + 1), lines.get(answered))) {
                    return;
                }
                type(lines.get(answered) + "\n");
            }
            endOfInput();
        });
    }

    /** Waits for what the keys answer; without it notes the failure and ends the input, so that the dialogue ends. */
    private boolean shownInTime(BooleanSupplier shown, String awaited, String keys) {
        var deadline = System.nanoTime() + shownWait.toNanos();
        while (!shown.getAsBoolean()) {
            if (closed) {
                return false;
            }
            if (System.nanoTime() > deadline) {
                notShown.compareAndSet(null, new AssertionError(awaited + " was not shown, so \""
                                    + keys.replace("\n", "\\n") + "\" was not typed:\n" + rawOutput()));
                endOfInput();
                return false;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
        }
        return true;
    }

    /**
     * Types the keys and waits until the view shows what they bring.
     *
     * <p>The condition must not hold before the keys: a wait for something the view shows already ends
     * before the view has read them, and an {@code Esc} typed then runs together with the next key
     * into one binding, so both are lost. A frame that is still being drawn may show the old text, so
     * the state before the keys is waited for as well.
     *
     * @param keys  the keys
     * @param shown whether the view shows what the keys bring
     * @throws InterruptedException if the wait is interrupted
     */
    public void typeUntil(String keys, BooleanSupplier shown) throws InterruptedException {
        waitUntil(() -> !shown.getAsBoolean(), "the view shows the expected state before the keys are typed");
        type(keys);
        waitUntil(shown, "the keys did not bring the expected state in time");
    }

    /**
     * Types the keys while nothing reads them, and returns once all of them wait in the terminal's input.
     * {@link #type(String)} returns before its keys arrive there, so a view that looks for input right
     * after it can find none on a loaded machine.
     *
     * @param keys the keys, single-byte characters and none that raises a signal
     */
    public void typeAhead(String keys) {
        var expected = waiting() + keys.length();
        type(keys);
        try {
            waitUntil(() -> waiting() >= expected, "the keys did not reach the input in time");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted before the keys reached the input", e);
        }
    }

    private int waiting() {
        try {
            return terminal.input().available();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void waitUntil(BooleanSupplier condition, String failure) throws InterruptedException {
        var deadline = System.nanoTime() + KEY_WAIT.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError(failure + ":\n" + String.join("\n", lines()));
            }
            LockSupport.parkNanos(KEY_POLL.toNanos());
            if (Thread.interrupted()) {
                throw new InterruptedException(failure);
            }
        }
    }

    /** Ends the script: a reader that looks for more keys sees an end of file. */
    public void endOfInput() {
        input.endOfScript();
    }

    /**
     * Resizes the terminal and raises the resize signal, as a real terminal does.
     *
     * @param columns the new width
     * @param rows    the new height
     */
    public void resize(int columns, int rows) {
        this.columns = columns;
        this.rows = rows;
        this.mark = output.size();
        terminal.setSize(Size.of(columns, rows));
        terminal.raise(Terminal.Signal.WINCH);
    }

    /**
     * Copies what the terminal draws, without its control sequences, to the output a verb writes, as both
     * reach one screen in a shell: the line reader draws a prompt on the terminal, and the verb prints its
     * lines to its output.
     *
     * @param verbOutput the output of the verb
     * @return this terminal
     */
    public VirtualScreenTerminal alsoWriteTo(StringWriter verbOutput) {
        output.copyTo(verbOutput);
        return this;
    }

    /** @return the JLine terminal the view draws on */
    public Terminal terminal() {
        return terminal;
    }

    /** @return the current width */
    public int columns() {
        return columns;
    }

    /** @return the current height */
    public int rows() {
        return rows;
    }

    /**
     * @return the raw bytes the view wrote so far
     */
    public String rawOutput() {
        return output.toString(StandardCharsets.UTF_8);
    }

    /**
     * Waits until the view has written {@code occurrences} copies of {@code needle}: the condition
     * the test needs, waited for on the output itself rather than on an interval.
     *
     * @param needle      the text whose copies are counted in the raw output
     * @param occurrences the number of copies that closes the wait
     * @param timeoutMillis how long the condition may take before the wait gives up
     * @return {@code true} once the condition held, {@code false} when the timeout expired first
     * @throws InterruptedException when the calling thread is interrupted while waiting
     */
    public boolean awaitOutput(String needle, int occurrences, long timeoutMillis) throws InterruptedException {
        var deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        synchronized (output) {
            while (occurrences(output.toString(StandardCharsets.UTF_8), needle) < occurrences) {
                var remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    return false;
                }
                TimeUnit.NANOSECONDS.timedWait(output, remaining);
            }
            return true;
        }
    }

    private static int occurrences(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    /**
     * @return the screen as the last whole frame left it: a frame the view is still writing is not on
     *         it, so a test never reads the first lines of a new frame without the rest
     */
    public AnsiScreen screen() {
        return AnsiScreen.parse(output.flushedFrom(0), columns, rows);
    }

    /**
     * @return the screen the view drew since the last {@link #resize(int, int)} or {@link #mark()}
     */
    public AnsiScreen screenSinceMark() {
        return AnsiScreen.parse(output.flushedFrom(mark), columns, rows);
    }

    /** Marks the current end of the output, so that {@link #screenSinceMark()} starts here. */
    public void mark() {
        this.mark = output.size();
    }

    /**
     * @return the plain, right-trimmed lines of the screen
     */
    public List<String> lines() {
        return screen().lines();
    }

    /**
     * @return the indices of the rows with at least one inverted cell
     */
    public Set<Integer> invertedRows() {
        return screen().invertedRows();
    }

    /**
     * @return {@code true} while the alternate screen is active
     */
    public boolean alternateScreenActive() {
        return screen().alternateScreenActive();
    }

    /** @return how often the view entered and left the alternate screen */
    public AnsiScreen.Alternation alternation() {
        return screen().alternation();
    }

    /** @return {@code true} once {@link #close()} has closed the JLine terminal */
    public boolean isClosed() {
        return closed;
    }

    /**
     * Closes the terminal.
     *
     * @throws AssertionError if a text the test waited for before it typed was never shown
     */
    @Override
    public void close() throws IOException {
        closed = true;
        terminal.close();
        var failure = notShown.getAndSet(null);
        if (failure != null) {
            throw failure;
        }
    }

    /**
     * Tells the output where a frame ends: where the one who draws flushes. JLine's {@code Display}
     * writes a frame as text to {@link #writer()} or as bytes to {@link #output()}, and flushes the one
     * it wrote to. The flushes that reach the output below say nothing about a frame, because the
     * terminal passes a longer text on in several pieces and flushes after each of them.
     */
    private static final class FrameTerminal extends ExternalTerminal {

        private final PrintWriter text;
        private final OutputStream bytes;

        private FrameTerminal(InputStream input, NotifyingOutput output) throws IOException {
            super("pm-virtual", "xterm-256color", input, output, StandardCharsets.UTF_8);
            text = new PrintWriter(super.writer()) {
                @Override
                public void flush() {
                    super.flush();
                    output.endFrame();
                }
            };
            bytes = new FilterOutputStream(super.output()) {
                @Override
                public void write(byte[] buffer, int offset, int length) throws IOException {
                    out.write(buffer, offset, length);
                }

                @Override
                public void flush() throws IOException {
                    super.flush();
                    output.endFrame();
                }
            };
        }

        @Override
        public PrintWriter writer() {
            // Asked for its check alone: a closed terminal has no writer.
            super.writer();
            return text;
        }

        @Override
        public OutputStream output() {
            super.output();
            return bytes;
        }
    }

    /**
     * The output the view writes: every write wakes the tests waiting in {@link #awaitOutput}.
     */
    private static final class NotifyingOutput extends ByteArrayOutputStream {

        private static final Pattern CONTROL =
                            Pattern.compile("\u001b(?:\\[[0-9;?]*[@-~]|[=>]|\\(B|\\][^\u0007]*\u0007)|\r");

        private int flushed;
        private int copied;
        private @Nullable StringWriter copy;

        private synchronized void copyTo(StringWriter target) {
            copy = target;
            copied = flushed;
        }

        private synchronized void endFrame() {
            flushed = count;
            if (copy != null) {
                copy.write(CONTROL.matcher(new String(buf, copied, flushed - copied, StandardCharsets.UTF_8)).replaceAll(""));
                copied = flushed;
            }
        }

        /** @return what was written from the position on, up to the end of the last frame */
        private synchronized String flushedFrom(int position) {
            var start = Math.min(position, flushed);
            return new String(buf, start, flushed - start, StandardCharsets.UTF_8);
        }

        @Override
        public synchronized void write(int value) {
            super.write(value);
            notifyAll();
        }

        @Override
        public synchronized void write(byte[] buffer, int offset, int length) {
            super.write(buffer, offset, length);
            notifyAll();
        }
    }

    /**
     * The scripted keys: the terminal reads them in order and waits for more when the script is
     * exhausted.
     */
    private static final class ScriptedInput extends InputStream {

        private final Deque<byte[]> typed = new ArrayDeque<>();
        private int offset;
        private boolean endOfScript;

        private synchronized void type(String keys) {
            if (!keys.isEmpty()) {
                typed.add(keys.getBytes(StandardCharsets.UTF_8));
                notifyAll();
            }
        }

        private synchronized void endOfScript() {
            endOfScript = true;
            notifyAll();
        }

        @Override
        public synchronized int read() {
            while (typed.isEmpty() && !endOfScript) {
                try {
                    wait(100L);
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                    return -1;
                }
            }
            if (typed.isEmpty()) {
                return -1;
            }
            var chunk = typed.peek();
            var next = chunk[offset++] & 0xff;
            if (offset == chunk.length) {
                typed.poll();
                offset = 0;
            }
            return next;
        }

        @Override
        public int read(byte[] buffer, int start, int length) {
            if (length == 0) {
                return 0;
            }
            var first = read();
            if (first < 0) {
                return -1;
            }
            buffer[start] = (byte) first;
            var count = 1;
            while (count < length && available() > 0) {
                var next = read();
                if (next < 0) {
                    break;
                }
                buffer[start + count++] = (byte) next;
            }
            return count;
        }

        @Override
        public synchronized int available() {
            var queued = 0;
            for (var chunk : typed) {
                queued += chunk.length;
            }
            return queued - offset;
        }
    }
}
