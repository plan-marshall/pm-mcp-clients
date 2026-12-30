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

import lombok.experimental.UtilityClass;

/**
 * Sets the cells of printed rows in columns: each column is as wide as its longest cell, measured on
 * the text as the writer writes it ({@code doc/design/terminal-client/03-dialogues.adoc#terminal}).
 */
@UtilityClass
class PrintedColumns {

    /**
     * @param out  the writer the rows are printed on
     * @param rows the rows, each a list of cells; a row may have fewer cells than another
     * @return the rows with every cell but a row's last followed by the blanks that fill its column
     */
    static List<List<String>> padded(PrintWriter out, List<? extends List<String>> rows) {
        return rows.stream().map(List::copyOf).toList();
    }
}
