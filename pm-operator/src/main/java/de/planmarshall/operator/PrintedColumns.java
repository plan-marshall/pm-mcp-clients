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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import lombok.experimental.UtilityClass;

/**
 * Sets the cells of printed rows in columns: each column is as wide as its longest cell, measured on
 * the text as the writer writes it ({@code doc/design/terminal-client/03-dialogues.adoc#terminal}).
 * No cell is cut; a row wider than the terminal is the writer's to break.
 */
@UtilityClass
class PrintedColumns {

    /**
     * @param out   the writer the cells are printed on
     * @param cells the cells of one column
     * @return the cells of the widest of them as this writer writes it, {@code 0} without a cell
     */
    static int width(PrintWriter out, Collection<String> cells) {
        int width = 0;
        for (var cell : cells) {
            width = Math.max(width, AsciiOutput.cells(out, cell));
        }
        return width;
    }

    /**
     * @param out  the writer the rows are printed on
     * @param rows the rows, each a list of cells; a row may have fewer cells than another
     * @return the rows with every cell but a row's last followed by the blanks that fill its column
     */
    static List<List<String>> padded(PrintWriter out, List<? extends List<String>> rows) {
        var widths = new ArrayList<Integer>();
        for (var row : rows) {
            for (int column = 0; column < row.size() - 1; column++) {
                int cells = AsciiOutput.cells(out, row.get(column));
                if (column == widths.size()) {
                    widths.add(cells);
                } else {
                    widths.set(column, Math.max(widths.get(column), cells));
                }
            }
        }
        var padded = new ArrayList<List<String>>(rows.size());
        for (var row : rows) {
            var cells = new ArrayList<String>(row.size());
            for (int column = 0; column < row.size(); column++) {
                cells.add(column < row.size() - 1 ? AsciiOutput.pad(out, row.get(column), widths.get(column))
                                    : row.get(column));
            }
            padded.add(List.copyOf(cells));
        }
        return List.copyOf(padded);
    }
}
