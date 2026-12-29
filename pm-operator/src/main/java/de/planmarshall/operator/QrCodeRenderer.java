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

import io.nayuki.qrcodegen.QrCode;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Renders a QR code to the terminal using Unicode half-block characters ({@code ▀}, {@code ▄}, {@code █}, {@code  }).
 * Each terminal line renders two vertical modules, matching the normative terminal transcripts (05-transcripts-entry.adoc).
 */
public final class QrCodeRenderer {

    private static final int BORDER_MODULES = 2;

    private QrCodeRenderer() {
    }

    /**
     * Renders a QR code for the given text with optional side information lines.
     *
     * @param text      the URL or text to encode
     * @param sideLines lines to print to the right of the QR code, or {@code null}
     * @return the rendered multi-line string
     */
    public static String render(String text, @Nullable List<String> sideLines) {
        return render(text, sideLines, false);
    }

    /**
     * Renders a QR code for the given text: two modules per line with the Unicode half-block
     * characters, or, when the locale is not UTF-8, one module per character with {@code ##} for a
     * dark module and two blanks for a light one, so the code is readable with ASCII alone.
     *
     * @param text      the URL or text to encode
     * @param sideLines lines to print to the right of the QR code, or {@code null}
     * @param ascii     whether the locale is not UTF-8, so the code is drawn in ASCII
     * @return the rendered multi-line string
     */
    public static String render(String text, @Nullable List<String> sideLines, boolean ascii) {
        Objects.requireNonNull(text, "text");
        var qr = QrCode.encodeText(text, QrCode.Ecc.MEDIUM);
        var sb = new StringBuilder();
        var step = ascii ? 1 : 2;
        var sideIndex = appendCodeRows(sb, qr, sideLines, ascii, step);
        appendRemainingSideLines(sb, sideLines, sideIndex, qr.size, ascii);
        return sb.toString();
    }

    /**
     * @param sb        the output
     * @param qr        the code
     * @param sideLines the side lines, or {@code null}
     * @param ascii     whether the code is drawn in ASCII
     * @param step      the modules one line carries
     * @return how many side lines were written beside the code
     */
    private static int appendCodeRows(StringBuilder sb, QrCode qr, @Nullable List<String> sideLines,
                        boolean ascii, int step) {
        int totalTerminalRows = (qr.size + BORDER_MODULES * 2 + step - 1) / step;
        int sideLinesCount = sideLines != null ? sideLines.size() : 0;
        int startSideRow = Math.max(1, (totalTerminalRows - sideLinesCount) / 2);
        int sideIndex = 0;
        int currentRow = 0;
        for (int y = -BORDER_MODULES; y < qr.size + BORDER_MODULES; y += step) {
            appendCodeRow(sb, qr, y, ascii);
            if (!ascii && sideLines != null && sideIndex < sideLines.size() && currentRow >= startSideRow) {
                sb.append("      ").append(sideLines.get(sideIndex));
                sideIndex++;
            }
            sb.append('\n');
            currentRow++;
        }
        return sideIndex;
    }

    /**
     * @param sb    the output
     * @param qr    the code
     * @param y     the line's first module row
     * @param ascii whether the code is drawn in ASCII
     */
    private static void appendCodeRow(StringBuilder sb, QrCode qr, int y, boolean ascii) {
        sb.append("  ");
        for (int x = -BORDER_MODULES; x < qr.size + BORDER_MODULES; x++) {
            sb.append(ascii ? asciiModule(qr, x, y) : String.valueOf(moduleCharacter(qr, x, y, qr.size)));
        }
    }

    /**
     * @param qr the code
     * @param x  the module column
     * @param y  the module row
     * @return the module as two ASCII characters
     */
    private static String asciiModule(QrCode qr, int x, int y) {
        return isModuleDark(qr, x, y, qr.size) ? "##" : "  ";
    }

    /**
     * Writes the side lines the code's rows did not take. An ASCII code is two characters wide for
     * each module and leaves no room beside it in 80 columns, so all of its side lines stand below
     * it, at the left edge of its dark modules; lines left over from a half-block code keep the
     * column of the ones beside it.
     *
     * @param sb        the output
     * @param sideLines the side lines, or {@code null}
     * @param sideIndex the first side line not yet written
     * @param size      the code's module count
     * @param ascii     whether the code is drawn in ASCII
     */
    private static void appendRemainingSideLines(StringBuilder sb, @Nullable List<String> sideLines, int sideIndex,
                        int size, boolean ascii) {
        if (sideLines == null) {
            return;
        }
        var indent = ascii
                            ? "  " + " ".repeat(BORDER_MODULES * 2)
                            : "  " + " ".repeat(size + BORDER_MODULES * 2) + "      ";
        var index = sideIndex;
        while (index < sideLines.size()) {
            sb.append(indent).append(sideLines.get(index));
            sb.append('\n');
            index++;
        }
    }

    /**
     * The rows of a code without the lines beside it.
     *
     * @param rows    the rows, each as wide as the code
     * @param columns the cells a row takes
     */
    record Drawing(List<String> rows, int columns) {
    }

    /**
     * @param text  the URL or text to encode
     * @param ascii whether the code is drawn in ASCII
     * @return the rows of the code
     */
    static Drawing draw(String text, boolean ascii) {
        var rows = render(text, null, ascii).lines().map(row -> row.substring(2)).toList();
        return new Drawing(rows, rows.getFirst().length());
    }

    private static char moduleCharacter(QrCode qr, int x, int y, int size) {
        boolean top = isModuleDark(qr, x, y, size);
        boolean bottom = isModuleDark(qr, x, y + 1, size);
        if (top && bottom) {
            return '█';
        }
        if (top) {
            return '▀';
        }
        if (bottom) {
            return '▄';
        }
        return ' ';
    }

    private static boolean isModuleDark(QrCode qr, int x, int y, int size) {
        if (x < 0 || x >= size || y < 0 || y >= size) {
            return false;
        }
        return qr.getModule(x, y);
    }
}
