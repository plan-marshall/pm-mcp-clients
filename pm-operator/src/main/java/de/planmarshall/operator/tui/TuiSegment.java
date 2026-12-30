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

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One run of text of a row's first line and the colour role it carries, or no role.
 *
 * <p>A segment carries the role, never an escape sequence: {@link TuiLayout} maps the role to the
 * terminal's attributes, so a segment's text goes through the same ASCII conversion and the same
 * truncation as every other cell, and a screen written under {@code LANG=C} carries no byte above
 * {@code 0x7F} even where a role applies. Width is counted on the segment's visible text —
 * {@link TuiLayout#displayWidth(String)} — so a single-line segment occupies exactly its code
 * points' cells and nothing more.
 *
 * <p>A segment may be a cell of a column: it then names the column's width, and the layout cuts and
 * pads it on the text as it is written out. Under {@code LANG=C} a sign or a letter is wider than in
 * UTF-8 ({@code ü} is {@code ue}, {@code …} is {@code ...}), so a cell padded before the conversion
 * would shift every column behind it.
 *
 * @param text         the visible text of the segment
 * @param role         the role the layout renders it with, or {@code null} for the terminal's default
 * @param columns      the cells of the column the segment fills, or {@code 0} for a segment that is
 *                     as wide as its text
 * @param rightAligned whether the text stands at the right edge of its column
 */
public record TuiSegment(String text, Style.@Nullable Role role, int columns, boolean rightAligned) {

    /**
     * @param text         the visible text of the segment
     * @param role         the role the layout renders it with, or {@code null}
     * @param columns      the cells of its column, or {@code 0}
     * @param rightAligned whether the text stands at the right edge of its column
     */
    public TuiSegment {
        Objects.requireNonNull(text, "text");
        columns = Math.max(0, columns);
    }

    /**
     * @param text the visible text of the segment
     * @param role the role the layout renders it with, or {@code null}
     */
    public TuiSegment(String text, Style.@Nullable Role role) {
        this(text, role, 0, false);
    }

    /**
     * @param text    the text of the cell
     * @param columns the cells of its column
     * @return a cell without a role, its text at the left edge of the column
     */
    public static TuiSegment cell(String text, int columns) {
        return new TuiSegment(text, null, columns, false);
    }

    /**
     * @param text    the text of the cell
     * @param columns the cells of its column
     * @return a cell without a role, its text at the right edge of the column
     */
    public static TuiSegment cellRight(String text, int columns) {
        return new TuiSegment(text, null, columns, true);
    }

    /**
     * @return the segment as the UTF-8 table draws it: a cell cut and padded to its column
     */
    public String drawn() {
        return fitted(text, Glyphs.ELLIPSIS);
    }

    /**
     * @param written the segment's text as it is written out, in the UTF-8 or the ASCII table
     * @param suffix  the mark of a cut in that table
     * @return the text cut and padded to the segment's column; unchanged where it fills none
     */
    String fitted(String written, String suffix) {
        if (columns == 0) {
            return written;
        }
        var cut = TuiLayout.truncate(written, columns, suffix);
        var blanks = " ".repeat(Math.max(0, columns - TuiLayout.displayWidth(cut)));
        return rightAligned ? blanks + cut : cut + blanks;
    }

    /**
     * @param text the visible text
     * @return a segment that carries no role
     */
    public static TuiSegment plain(String text) {
        return new TuiSegment(text, null);
    }

    /**
     * @param text the visible text
     * @param role the role the layout renders it with
     * @return a segment that carries {@code role}
     */
    public static TuiSegment styled(String text, Style.Role role) {
        return new TuiSegment(text, Objects.requireNonNull(role, "role"));
    }
}
