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

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One row of a full-screen view: the styled segments of its first line, the details printed below it
 * on a wide terminal (and by {@code ?}), and what the row offers.
 *
 * <p>The line is an ordered list of {@link TuiSegment}s. For a row that follows the shared column
 * grid, the row also carries a {@link RowLayout}: the segments are that layout composed at the
 * grid's width, and the renderer recomposes them at the terminal's width. The layout is what lets a
 * row keep one state column across levels while the facts give way first on a narrow terminal; a
 * row without one draws its segments as composed.
 *
 * <p>The row therefore never carries an escape sequence: {@link TuiLayout} maps a segment's role to
 * the terminal's attributes, counts the width on the visible text, cuts the visible text at the
 * right edge, and inverts every segment of a selected row.
 *
 * <p>The text is untrusted until it is drawn: a row may carry a plan title, a file name, or a
 * branch name from the runtime. {@link TuiLayout} sanitizes and truncates it; this record only
 * carries it.
 *
 * @param id            the stable id the selection follows across refreshes
 * @param segments      the ordered segments of the first line, already composed by the level
 * @param details       the details line, or {@code null} when the row has none
 * @param needsOperator {@code true} when the row carries the marker {@code !}
 * @param openable      {@code true} when {@code Enter} opens a level from this row
 * @param layout        the row's grid cells, which the renderer composes at the terminal's width,
 *                      or {@code null} when the row carries no layout
 */
public record TuiRow(String id, List<TuiSegment> segments, @Nullable String details, boolean needsOperator,
boolean openable, @Nullable RowLayout layout) {

    /**
     * @param id            the stable id of the row
     * @param segments      the ordered segments of the first line
     * @param details       the details line, or {@code null}
     * @param needsOperator whether the row carries the {@code !} marker
     * @param openable      whether {@code Enter} opens a level from this row
     */
    public TuiRow {
        Objects.requireNonNull(id, "id");
        segments = List.copyOf(Objects.requireNonNull(segments, "segments"));
    }

    /**
     * @param id            the stable id of the row
     * @param segments      the ordered segments of the first line
     * @param details       the details line, or {@code null}
     * @param needsOperator whether the row carries the {@code !} marker
     * @param openable      whether {@code Enter} opens a level from this row
     */
    public TuiRow(String id, List<TuiSegment> segments, @Nullable String details, boolean needsOperator,
                        boolean openable) {
        this(id, segments, details, needsOperator, openable, null);
    }

    /**
     * @return the visible text of the first line, without any role and without an escape sequence
     */
    public String line() {
        if (layout != null) {
            return layout.line();
        }
        var text = new StringBuilder();
        for (var segment : segments) {
            text.append(segment.drawn());
        }
        return text.toString();
    }

    /**
     * @param id   the stable id of the row
     * @param line the first line of the row
     * @return a leaf row without details, marker, or an opened level
     */
    public static TuiRow leaf(String id, String line) {
        return new TuiRow(id, List.of(TuiSegment.plain(Objects.requireNonNull(line, "line"))), null, false, false);
    }

    /**
     * @param id      the stable id of the row
     * @param line    the first line of the row
     * @param details the details line
     * @return a row that shows details and opens a level
     */
    public static TuiRow openable(String id, String line, @Nullable String details) {
        return new TuiRow(id, List.of(TuiSegment.plain(Objects.requireNonNull(line, "line"))), details, false, true);
    }

    /**
     * @param id      the stable id of the row
     * @param layout  the row's grid cells
     * @param details the details line, or {@code null}
     * @return a leaf row drawn on the shared column grid
     */
    public static TuiRow laidOut(String id, RowLayout layout, @Nullable String details) {
        return laidOut(id, layout, details, false, false);
    }

    /**
     * @param id            the stable id of the row
     * @param layout        the row's grid cells
     * @param details       the details line, or {@code null}
     * @param needsOperator whether the row carries the {@code !} marker
     * @param openable      whether {@code Enter} opens a level from this row
     * @return a row drawn on the shared column grid
     */
    public static TuiRow laidOut(String id, RowLayout layout, @Nullable String details, boolean needsOperator,
                        boolean openable) {
        var positioned = Objects.requireNonNull(layout, "layout");
        return new TuiRow(id, positioned.compose(TuiLayout.DETAIL_COLUMNS - 3, true), details, needsOperator,
                            openable, positioned);
    }

    /**
     * @return the text a filter matches against: the line and the details
     */
    public String searchable() {
        var line = layout != null ? layout.fullText() : line();
        return details == null ? line : line + ' ' + details;
    }
}
