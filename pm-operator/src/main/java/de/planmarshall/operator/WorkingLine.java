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

import java.io.PrintWriter;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * The line that stands while a model works on what the operator typed, with the time it has taken
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc#t-decision-own-words}). On a
 * terminal that can redraw a line the time counts on; elsewhere the line is printed once, without it.
 */
final class WorkingLine implements AutoCloseable {

    private static final long SECOND_NANOS = TimeUnit.SECONDS.toNanos(1);

    private final PrintWriter out;
    private final String text;
    private final long startedAt = System.nanoTime();
    private final CountDownLatch ended = new CountDownLatch(1);
    private final Thread ticker;

    private WorkingLine(PrintWriter out, String text, Thread.Builder builder) {
        this.out = out;
        this.text = text;
        this.ticker = builder.unstarted(this::count);
    }

    /**
     * Shows the line.
     *
     * @param out     the writer behind the dialogue's sanitizing one: the line redraws itself
     * @param style   the style the terminal allows
     * @param text    the sanitized text
     * @param redraws whether the terminal can redraw a line
     * @return the line, which ends when it is closed
     */
    static WorkingLine show(PrintWriter out, Style style, String text, boolean redraws) {
        var line = new WorkingLine(out, "  " + style.paint(Style.Role.RUNNING, Glyphs.SPINNER + "  " + text),
                            Thread.ofVirtual().name("working-line"));
        if (redraws) {
            line.draw();
            line.ticker.start();
        } else {
            out.println(line.text);
            out.flush();
            line.ended.countDown();
        }
        return line;
    }

    /**
     * @param elapsed the time a model has taken
     * @return the time as {@code minutes:seconds}
     */
    static String clock(Duration elapsed) {
        return String.format(Locale.ROOT, "%d:%02d", elapsed.toMinutes(), elapsed.toSecondsPart());
    }

    private void draw() {
        out.print("\r" + text + "  " + clock(Duration.ofNanos(System.nanoTime() - startedAt)));
        out.flush();
    }

    private void count() {
        try {
            while (!ended.await(SECOND_NANOS, TimeUnit.NANOSECONDS)) {
                draw();
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    /** Ends the line with the time it took; whatever is printed next starts on its own line. */
    @Override
    public void close() {
        if (ended.getCount() == 0) {
            return;
        }
        ended.countDown();
        try {
            ticker.join();
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
        draw();
        out.println();
        out.flush();
    }
}
