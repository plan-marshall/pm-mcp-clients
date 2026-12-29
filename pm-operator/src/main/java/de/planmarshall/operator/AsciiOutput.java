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
import java.util.Map;
import java.util.Objects;
import lombok.experimental.UtilityClass;

import de.planmarshall.operator.tui.Glyphs;

/**
 * The one place the printed paths and the dialogues pass through when the operator's locale is not
 * UTF-8: the writer renders every glyph through {@link Glyphs#ascii(String)}, so no byte above
 * {@code 0x7F} reaches the stream.
 *
 * <p>A machine-readable run ({@code --json}) is the one exception: its document and its error
 * stream are never converted, because their escapes carry meaning, and a caller that hands over an
 * already-converting writer gets it unwrapped (see {@link #of(PrintWriter, Map, boolean)} and
 * {@link #unwrap(PrintWriter)}).
 *
 * <p>An escape sequence is never converted — the SGR codes of {@link de.planmarshall.operator.tui.Style}
 * are ASCII — so a coloured glyph keeps its role and a converted one stays inside it. The
 * full-screen path keeps its own conversion in {@code TuiLayout.text()}: this writer is the printed
 * and console one.
 */
@UtilityClass
public class AsciiOutput {

    private static final String ENVIRONMENT = "environment";

    /**
     * @param out         the writer the verb prints on
     * @param environment the process environment, whose locale decides
     * @return the same writer when the locale is UTF-8, else one that renders the ASCII table
     */
    public static PrintWriter of(PrintWriter out, Map<String, String> environment) {
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(environment, ENVIRONMENT);
        if (out instanceof AsciiPrintWriter) {
            return out;
        }
        return Glyphs.asciiMode(environment) ? new AsciiPrintWriter(out) : out;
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
     *                    which is never glyph-substituted: its escapes carry meaning
     * @return the writer to print on, unwrapped when it already converts and the run is
     *         machine-readable
     */
    public static PrintWriter of(PrintWriter out, Map<String, String> environment, boolean machineReadable) {
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(environment, ENVIRONMENT);
        return machineReadable ? unwrap(out) : of(out, environment);
    }

    /**
     * Removes one {@link AsciiOutput} layer, so a machine-readable run reaches the terminal's own
     * writer even where a caller handed over an already-converting one (the console hands its
     * writer to every verb it runs).
     *
     * @param out the writer, possibly one this class produced
     * @return the writer beneath the conversion, or {@code out} itself
     */
    public static PrintWriter unwrap(PrintWriter out) {
        Objects.requireNonNull(out, "out");
        return out instanceof AsciiPrintWriter converting ? converting.delegate : out;
    }

    /**
     * @param out the writer a verb prints on
     * @return a writer for a block that is printed as it is, never wrapped: a QR code, a script
     */
    public static PrintWriter verbatim(PrintWriter out) {
        return Objects.requireNonNull(out, "out");
    }

    /**
     * @param out a writer, possibly wrapped in {@link AsciiOutput} and the sanitizing writer
     * @return {@code true} when text written through it is converted to the ASCII table
     */
    public static boolean isConverting(PrintWriter out) {
        Objects.requireNonNull(out, "out");
        PrintWriter current = out;
        while (current != null) {
            if (current instanceof AsciiPrintWriter) {
                return true;
            }
            current = current instanceof SanitizingPrintWriter sanitizing ? sanitizing.delegate() : null;
        }
        return false;
    }

    /** A writer that renders every text it writes through the ASCII table. */
    private static final class AsciiPrintWriter extends PrintWriter {

        private final PrintWriter delegate;

        private AsciiPrintWriter(PrintWriter delegate) {
            super(delegate, true);
            this.delegate = delegate;
        }

        @Override
        public void write(int character) {
            delegate.write(Glyphs.ascii(String.valueOf((char) character)));
        }

        @Override
        public void write(char[] buffer, int offset, int length) {
            delegate.write(Glyphs.ascii(new String(buffer, offset, length)));
        }

        @Override
        public void write(String text, int offset, int length) {
            delegate.write(Glyphs.ascii(text.substring(offset, offset + length)));
        }
    }
}
