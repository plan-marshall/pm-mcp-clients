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
        var size = qr.size;
        var sb = new StringBuilder();
        var step = ascii ? 1 : 2;
        var width = ascii ? (size + BORDER_MODULES * 2) * 2 : size + BORDER_MODULES * 2;

        int sideIndex = 0;
        int totalTerminalRows = (size + BORDER_MODULES * 2 + step - 1) / step;
        int sideLinesCount = sideLines != null ? sideLines.size() : 0;
        int startSideRow = Math.max(1, (totalTerminalRows - sideLinesCount) / 2);

        int currentRow = 0;
        for (int y = -BORDER_MODULES; y < size + BORDER_MODULES; y += step) {
            sb.append("  ");
            for (int x = -BORDER_MODULES; x < size + BORDER_MODULES; x++) {
                if (ascii) {
                    sb.append(isModuleDark(qr, x, y, size) ? "##" : "  ");
                } else {
                    sb.append(moduleCharacter(qr, x, y, size));
                }
            }

            if (sideLines != null && sideIndex < sideLines.size() && currentRow >= startSideRow) {
                sb.append("      ").append(sideLines.get(sideIndex));
                sideIndex++;
            }
            sb.append('\n');
            currentRow++;
        }

        if (sideLines != null) {
            while (sideIndex < sideLines.size()) {
                sb.append("  ");
                sb.append(" ".repeat(width));
                sb.append("      ").append(sideLines.get(sideIndex));
                sb.append('\n');
                sideIndex++;
            }
        }

        return sb.toString();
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
