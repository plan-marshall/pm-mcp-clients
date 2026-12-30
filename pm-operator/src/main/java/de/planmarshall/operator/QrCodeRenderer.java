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

import de.planmarshall.operator.tui.Glyphs;

import io.nayuki.qrcodegen.QrCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import de.planmarshall.operator.tui.Glyphs;

/**
 * Draws a QR code for the terminal with a quiet zone of four modules on every side, as the
 * standard asks and a camera needs ({@code 01-cli-and-installer.adoc}, <em>QR code</em>): two
 * modules to a row with the Unicode half-block characters ({@code ▀}, {@code ▄}, {@code █} and the
 * blank), or, where the locale is not UTF-8, one module to a row and two characters to a module,
 * {@code ##} for a dark one.
 *
 * <p>It draws the rows only. Where they stand, whether they fit the terminal, their colour and the
 * lines beside or below them are the caller's ({@link QrCodePrinter}).
 */
public final class QrCodeRenderer {

    /** The light modules around the code on every side. */
    static final int QUIET_ZONE = 4;

    private QrCodeRenderer() {
    }

    /**
     * The rows of a code.
     *
     * @param rows    the rows from top to bottom, the quiet zone included, each {@code columns} wide
     * @param columns the cells a row takes
     */
    record Drawing(List<String> rows, int columns) {

        Drawing {
            rows = List.copyOf(rows);
        }
    }

    /**
     * @param text  the URL or text to encode
     * @param ascii whether the locale is not UTF-8, so the code is drawn in ASCII
     * @return the rows of the code
     */
    static Drawing draw(String text, boolean ascii) {
        Objects.requireNonNull(text, "text");
        var qr = QrCode.encodeText(text, QrCode.Ecc.MEDIUM);
        var step = ascii ? 1 : 2;
        var rows = new ArrayList<String>();
        for (int y = -QUIET_ZONE; y < qr.size + QUIET_ZONE; y += step) {
            rows.add(row(qr, y, ascii));
        }
        return new Drawing(rows, (qr.size + QUIET_ZONE * 2) * (ascii ? 2 : 1));
    }

    /**
     * @param qr    the code
     * @param y     the row's first module row
     * @param ascii whether the code is drawn in ASCII
     * @return the row, the quiet zone left and right included
     */
    private static String row(QrCode qr, int y, boolean ascii) {
        var row = new StringBuilder();
        for (int x = -QUIET_ZONE; x < qr.size + QUIET_ZONE; x++) {
            if (ascii) {
                row.append(isModuleDark(qr, x, y) ? "##" : "  ");
            } else {
                row.append(moduleCharacter(qr, x, y));
            }
        }
        return row.toString();
    }

    private static char moduleCharacter(QrCode qr, int x, int y) {
        boolean top = isModuleDark(qr, x, y);
        boolean bottom = isModuleDark(qr, x, y + 1);
        if (top && bottom) {
            return Glyphs.FULL_BLOCK;
        }
        if (top) {
            return '▀';
        }
        if (bottom) {
            return '▄';
        }
        return ' ';
    }

    private static boolean isModuleDark(QrCode qr, int x, int y) {
        if (x < 0 || x >= qr.size || y < 0 || y >= qr.size) {
            return false;
        }
        return qr.getModule(x, y);
    }
}
