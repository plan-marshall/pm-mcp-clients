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

import de.planmarshall.operator.tui.Glyphs;

import lombok.experimental.UtilityClass;

/**
 * The one place the printed paths and the dialogues pass through when the operator's locale is not
 * UTF-8: the writer renders every glyph through {@link Glyphs#ascii(String)}, so no byte above
 * {@code 0x7F} reaches the stream.
 *
 * <p>An escape sequence is never converted — the SGR codes of {@link de.planmarshall.operator.tui.Style}
 * are ASCII — so a coloured glyph keeps its role and a converted one stays inside it. The
 * full-screen path keeps its own conversion in {@code TuiLayout.text()}: this writer is the printed
 * and console one.
 */
@UtilityClass
public class AsciiOutput {

    /**
     * @param out         the writer the verb prints on
     * @param environment the process environment, whose locale decides
     * @return the same writer when the locale is UTF-8, else one that renders the ASCII table
     */
    public static PrintWriter of(PrintWriter out, Map<String, String> environment) {
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(environment, "environment");
        return Glyphs.asciiMode(environment) ? new AsciiPrintWriter(out) : out;
    }

    /** A writer that renders every text it writes through the ASCII table. */
    private static final class AsciiPrintWriter extends PrintWriter {

        private final PrintWriter delegate;

        private AsciiPrintWriter(PrintWriter delegate) {
            super(delegate, true);
            this.delegate = delegate;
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
