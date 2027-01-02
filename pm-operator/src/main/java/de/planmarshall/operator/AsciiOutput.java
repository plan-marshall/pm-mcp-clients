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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntSupplier;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.operator.tui.Glyphs;

/**
 * The one writer of printed lines: every line a verb, a dialogue or the console prints passes
 * through it ({@code doc/design/terminal-client/03-dialogues.adoc#terminal}).
 *
 * <ul>
 * <li>Where the operator's locale is not UTF-8 it renders every glyph through
 *     {@link Glyphs#ascii(String)}, so no byte above {@code 0x7F} reaches the stream.</li>
 * <li>It then breaks each complete line between its words at the terminal's width
 *     ({@link PrintedLines}): the ASCII signs are longer than the glyphs they replace, so the line is
 *     measured as it is written. Where no width is known — the output is piped or logged and
 *     {@code COLUMNS} names none — a line stays whole.</li>
 * </ul>
 *
 * <p>Left alone are a machine-readable run ({@code --json}), whose document and error stream are
 * neither converted nor wrapped because their escapes and their lines carry meaning (see
 * {@link #of(PrintWriter, Map, boolean)} and {@link #unwrap(PrintWriter)}); a block printed as it is
 * ({@link #verbatim(PrintWriter)}: a QR code, a script), which is converted and never wrapped; and a
 * prompt, which has no line end and reaches the terminal when it is flushed.
 *
 * <p>An escape sequence is never converted and takes no cell — the SGR codes of
 * {@link de.planmarshall.operator.tui.Style} are ASCII — so a coloured glyph keeps its role and a
 * converted one stays inside it. The full-screen path keeps its own conversion in
 * {@code TuiLayout.text()}: this writer is the printed and console one.
 */
@UtilityClass
public class AsciiOutput {

    private static final String ENVIRONMENT = "environment";
    private static final String OUT = "out";

    /** The variable a shell or a caller names the terminal's width in. */
    static final String COLUMNS_VARIABLE = "COLUMNS";

    /**
     * @param out         the writer the verb prints on
     * @param environment the process environment, whose locale decides the conversion and whose
     *                    {@code COLUMNS} names the width; without it no line is wrapped
     * @return the writer of printed lines; {@code out} itself when it already is one
     */
    public static PrintWriter of(PrintWriter out, Map<String, String> environment) {
        Objects.requireNonNull(environment, ENVIRONMENT);
        var fixed = columns(environment);
        return of(out, environment, () -> fixed);
    }

    /**
     * @param out         the writer the verb prints on
     * @param environment the process environment, whose locale decides the conversion
     * @param columns     the terminal's width in cells, asked for every line; a value below one means
     *                    that none is known, and no line is wrapped
     * @return the writer of printed lines; {@code out} itself when it already is one
     */
    public static PrintWriter of(PrintWriter out, Map<String, String> environment, IntSupplier columns) {
        Objects.requireNonNull(out, OUT);
        Objects.requireNonNull(environment, ENVIRONMENT);
        Objects.requireNonNull(columns, "columns");
        if (out instanceof PrintedWriter) {
            return out;
        }
        return new PrintedWriter(out, Glyphs.asciiMode(environment), columns, true);
    }

    /**
     * @param environment the process environment
     * @return the width {@code COLUMNS} names, or {@code 0} when it names none
     */
    static int columns(Map<String, String> environment) {
        return named(environment, COLUMNS_VARIABLE);
    }

    /**
     * @param environment the process environment
     * @param variable    the variable a shell names a size of the terminal in ({@code COLUMNS},
     *                    {@code LINES})
     * @return the size it names, or {@code 0} when it names none
     */
    static int named(Map<String, String> environment, String variable) {
        var named = Objects.requireNonNull(environment, ENVIRONMENT).get(variable);
        if (named == null || named.isBlank()) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(named.strip()));
        } catch (NumberFormatException _) {
            return 0;
        }
    }

    /**
     * Converts a prompt, title, notification, or {@code printAbove} text through the ASCII table
     * when the operator context's environment is not UTF-8.
     *
     * @param context the operator context
     * @param text    the text to convert
     * @return the text, converted when the context's locale is not UTF-8
     */
    public static String text(OperatorContext context, String text) {
        return text(Objects.requireNonNull(context, "context").environment(), text);
    }

    /**
     * Converts text through the ASCII table when the environment's locale is not UTF-8.
     *
     * @param environment the process environment
     * @param text        the text to convert
     * @return the text, converted when the environment's locale is not UTF-8
     */
    public static String text(Map<String, String> environment, String text) {
        Objects.requireNonNull(environment, ENVIRONMENT);
        Objects.requireNonNull(text, "text");
        return Glyphs.asciiMode(environment) ? Glyphs.ascii(text) : text;
    }

    /**
     * @param out         the writer the verb prints on
     * @param environment the process environment, whose locale decides
     * @param machineReadable whether the run prints a machine-readable document ({@code --json}),
     *                    which is never glyph-substituted and never wrapped: its escapes and its
     *                    lines carry meaning
     * @return the writer to print on, unwrapped when the run is machine-readable
     */
    public static PrintWriter of(PrintWriter out, Map<String, String> environment, boolean machineReadable) {
        Objects.requireNonNull(out, OUT);
        Objects.requireNonNull(environment, ENVIRONMENT);
        return machineReadable ? unwrap(out) : of(out, environment);
    }

    /**
     * Removes the writer of printed lines, so a machine-readable run reaches the terminal's own
     * writer even where a caller handed over a converting and wrapping one (the console hands its
     * writer to every verb it runs).
     *
     * @param out the writer, possibly one this class produced
     * @return the writer beneath, or {@code out} itself
     */
    public static PrintWriter unwrap(PrintWriter out) {
        Objects.requireNonNull(out, OUT);
        if (out instanceof PrintedWriter printed) {
            printed.flushPending();
            return printed.delegate;
        }
        return out;
    }

    /**
     * @param out the writer a verb prints on
     * @return a writer for a block that is printed as it is: converted like every printed text and
     *         never wrapped, because a break would destroy it (a QR code, a script, a document)
     */
    public static PrintWriter verbatim(PrintWriter out) {
        Objects.requireNonNull(out, OUT);
        if (out instanceof PrintedWriter printed && printed.wraps) {
            printed.flushPending();
            return new PrintedWriter(printed.delegate, printed.ascii, printed.columns, false);
        }
        return out;
    }

    /**
     * @param out a writer, possibly wrapped in {@link AsciiOutput} and the sanitizing writer
     * @return {@code true} when text written through it is converted to the ASCII table
     */
    public static boolean isConverting(PrintWriter out) {
        var printed = printedBelow(out);
        return printed != null && printed.ascii;
    }

    /**
     * @param out a writer, possibly a sanitizing one over the writer of printed lines
     * @return the writer of printed lines the text reaches, or {@code null} where there is none
     */
    private static @Nullable PrintedWriter printedBelow(PrintWriter out) {
        Objects.requireNonNull(out, OUT);
        PrintWriter current = out;
        while (current != null) {
            if (current instanceof PrintedWriter printed) {
                return printed;
            }
            current = current instanceof SanitizingPrintWriter sanitizing ? sanitizing.delegate() : null;
        }
        return null;
    }

    /**
     * @param out a writer, possibly one this class produced
     * @return the cells a line printed through it may take
     */
    public static int columns(PrintWriter out) {
        var printed = printedBelow(out);
        if (printed != null) {
            var columns = printed.columns.getAsInt();
            return columns < 1 ? PrintedLines.DEFAULT_COLUMNS : columns;
        }
        return PrintedLines.DEFAULT_COLUMNS;
    }

    /**
     * @param out  the writer a verb prints on
     * @param text a text of a printed line
     * @return the cells the text takes as this writer writes it
     */
    public static int cells(PrintWriter out, String text) {
        return PrintedLines.cells(written(out, text));
    }

    /**
     * @param out  the writer a verb prints on
     * @param text a text of a printed line
     * @return the text as this writer writes it: through the ASCII table where the locale is not
     *         UTF-8. A column is measured, padded and cut on this text, never on the one before it
     */
    public static String written(PrintWriter out, String text) {
        Objects.requireNonNull(text, "text");
        return isConverting(out) ? Glyphs.ascii(text) : text;
    }

    /**
     * @param out     the writer a verb prints on
     * @param text    the text of a cell
     * @param columns the cells of the column
     * @return the text, followed by the blanks that fill its column as this writer writes it
     */
    public static String pad(PrintWriter out, String text, int columns) {
        return text + " ".repeat(Math.max(0, columns - cells(out, text)));
    }

    /**
     * @param out     the writer a verb prints on
     * @param text    the text of a cell
     * @param columns the cells of the column
     * @return the text, behind the blanks that fill its column as this writer writes it
     */
    public static String padLeft(PrintWriter out, String text, int columns) {
        return " ".repeat(Math.max(0, columns - cells(out, text))) + text;
    }

    /**
     * @param out a writer, possibly one this class produced
     * @return the cells at which this writer breaks a line, or {@code 0} where it keeps every line
     *         whole: no width is known, or the writer does not wrap
     */
    public static int wrapColumns(PrintWriter out) {
        var printed = printedBelow(out);
        return printed != null && printed.wraps ? Math.max(0, printed.columns.getAsInt()) : 0;
    }

    /**
     * @param out a writer, possibly one this class produced
     * @return the cells a row may take before this writer breaks it, for a column that gives way to
     *         the others; no limit where the writer keeps every line whole, as in a pipe
     */
    public static int room(PrintWriter out) {
        int columns = wrapColumns(out);
        return columns > 0 ? columns : Integer.MAX_VALUE;
    }

    /**
     * @param out     the writer a verb prints on
     * @param text    the text of a column
     * @param columns the cells of the column
     * @return the text as this writer writes it, broken between its words into lines the column holds
     */
    public static List<String> broken(PrintWriter out, String text, int columns) {
        return PrintedLines.wrap(written(out, text), columns, 0);
    }

    /**
     * Prints a row of two columns, whose further rows stand below the second column: a line of the
     * console's help, a row of a confirmation block. The one writer continues a line behind its
     * indentation; only the caller knows where the second column starts. Where no width is known
     * the row stays whole, as every printed line does.
     *
     * @param out  the writer a verb prints on
     * @param line the row, its first column padded with {@link #pad(PrintWriter, String, int)}
     * @param hang the cells the second column starts at
     */
    public static void printHanging(PrintWriter out, String line, int hang) {
        Objects.requireNonNull(line, "line");
        var columns = wrapColumns(out);
        if (columns < 1) {
            out.println(line);
            return;
        }
        for (var row : PrintedLines.wrap(written(out, line), columns, hang)) {
            out.println(row);
        }
    }

    /**
     * A writer that holds each line until its end, renders it through the ASCII table where the
     * locale asks for it and breaks it between its words. A text without a line end — a prompt —
     * goes on when the writer is flushed, as it is.
     */
    private static final class PrintedWriter extends PrintWriter {

        private final PrintWriter delegate;
        private final boolean ascii;
        private final IntSupplier columns;
        private final boolean wraps;
        private final StringBuilder line = new StringBuilder();

        private PrintedWriter(PrintWriter delegate, boolean ascii, IntSupplier columns, boolean wraps) {
            super(delegate, false);
            this.delegate = delegate;
            this.ascii = ascii;
            this.columns = columns;
            this.wraps = wraps;
        }

        @Override
        public void write(int character) {
            synchronized (lock) {
                accept((char) character);
            }
        }

        @Override
        public void write(char[] buffer, int offset, int length) {
            synchronized (lock) {
                for (int index = offset; index < offset + length; index++) {
                    accept(buffer[index]);
                }
            }
        }

        @Override
        public void write(String text, int offset, int length) {
            synchronized (lock) {
                for (int index = offset; index < offset + length; index++) {
                    accept(text.charAt(index));
                }
            }
        }

        @Override
        public void println() {
            synchronized (lock) {
                accept('\n');
            }
        }

        @Override
        public void flush() {
            synchronized (lock) {
                flushPending();
                delegate.flush();
            }
        }

        @Override
        public void close() {
            synchronized (lock) {
                flushPending();
                delegate.close();
            }
        }

        @Override
        public boolean checkError() {
            synchronized (lock) {
                flushPending();
                return delegate.checkError();
            }
        }

        private void accept(char character) {
            if (character != '\n') {
                line.append(character);
                return;
            }
            var carriageReturn = !line.isEmpty() && line.charAt(line.length() - 1) == '\r';
            if (carriageReturn) {
                line.setLength(line.length() - 1);
            }
            var text = rendered();
            line.setLength(0);
            if (wraps) {
                for (var row : PrintedLines.wrap(text, columns.getAsInt())) {
                    delegate.println(row);
                }
            } else {
                delegate.println(text);
            }
        }

        /** Hands a text without a line end on as it is: a prompt, or the start of a line to come. */
        private void flushPending() {
            if (!line.isEmpty()) {
                delegate.print(rendered());
                line.setLength(0);
            }
        }

        private String rendered() {
            return ascii ? Glyphs.ascii(line.toString()) : line.toString();
        }
    }
}
