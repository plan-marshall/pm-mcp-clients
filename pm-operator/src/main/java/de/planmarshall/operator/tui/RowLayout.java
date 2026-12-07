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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One row of the shared column grid (CLI-VD-S-04): the marker is drawn by {@link TuiLayout}, and the
 * row carries the cells after it — the need, the state, the label and sub-label of the system view,
 * the id, the kind and title, and the facts.
 *
 * <p>The grid applies from {@link TuiLayout#DETAIL_COLUMNS} columns on: the need, state, label and
 * sub-label cells take their declared widths ({@link #NEED_COLUMNS}, {@link #STATE_COLUMNS},
 * {@link #LABEL_COLUMNS}, {@link #SUB_LABEL_COLUMNS}), and the title and the facts share what is
 * left. Below that width the grid is not applied: the cells are joined with one space each, so the
 * line stays one line and is cut at the right edge — the facts first, the title last.
 *
 * <p>Truncation is this class's own job, because the renderer's {@link TuiLayout} cuts a line from
 * left to right and would reach the id before the title. The id is kept whole: the facts give way
 * first, then the title's text is cut, and the id is never cut for the title's sake.
 *
 * <p>Every cell carries a colour role, never an escape sequence: the state glyph takes its state's
 * role, the need and the attention role, and the facts the muted weight. {@link TuiLayout} maps the
 * roles to the terminal's attributes, so a screen under {@code NO_COLOR} keeps the same visible
 * text.
 */
public final class RowLayout {

    /** The need column's width: the operator-attention kind, cut from ten plus an ellipsis. */
    public static final int NEED_COLUMNS = 12;

    /** The state column's width: the state glyph and the short closed word. */
    public static final int STATE_COLUMNS = 12;

    /** The system view's label column: nine cells, the tenth being its separator. */
    public static final int LABEL_COLUMNS = 9;

    /** The system view's sub-label column. */
    public static final int SUB_LABEL_COLUMNS = 12;

    /** The smallest width the kind-and-title cell keeps when the facts arrive beside it. */
    public static final int TITLE_MIN_COLUMNS = 40;

    /** The cell a row holds; its declared width is fixed for the first four kinds only. */
    public enum Kind {
        /** The operator-attention kind, the attention colour. */
        NEED,
        /** The state glyph and its short word. */
        STATE,
        /** The system view's figure label. */
        LABEL,
        /** The system view's sub-label, beside the label. */
        SUB_LABEL,
        /** The id the row names; never cut for the title's sake. */
        ID,
        /** The kind and title, cut last. */
        TITLE,
        /** The facts, cut first. */
        FACTS
    }

    /**
     * One cell of a row: its kind and the segments it is drawn from.
     *
     * @param kind     the cell's kind
     * @param segments the cell's visible text with its role
     */
    public record Cell(Kind kind, List<TuiSegment> segments) {

        /**
         * @param kind     the cell's kind
         * @param segments the cell's visible text with its role
         */
        public Cell {
            Objects.requireNonNull(kind, "kind");
            segments = List.copyOf(Objects.requireNonNull(segments, "segments"));
        }

        /**
         * @return the cell's visible text, without a role or an escape sequence
         */
        public String text() {
            var text = new StringBuilder();
            for (var segment : segments) {
                text.append(segment.text());
            }
            return text.toString();
        }

        private int declaredWidth() {
            return switch (kind) {
                case NEED -> NEED_COLUMNS;
                case STATE -> STATE_COLUMNS;
                case LABEL -> LABEL_COLUMNS;
                case SUB_LABEL -> SUB_LABEL_COLUMNS;
                default -> 0;
            };
        }
    }

    private final List<Cell> cells;

    private RowLayout(List<Cell> cells) {
        this.cells = List.copyOf(cells);
    }

    /**
     * @return a builder of one row
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * @param text the visible text
     * @return a row with that text in its title cell
     */
    public static RowLayout of(String text) {
        return builder().title(text).build();
    }

    /**
     * @return the row's cells in the order they are drawn
     */
    public List<Cell> cells() {
        return cells;
    }

    /**
     * @return the row's visible text with one space between the cells, never truncated
     */
    public String line() {
        return join(cells, " ").stripTrailing();
    }

    /**
     * Draws the row.
     *
     * @param columns the columns the row's cells may use, the marker's two columns excluded
     * @param grid    whether the terminal is wide enough for the grid
     * @return the row's segments, each cell in its role
     */
    public List<TuiSegment> compose(int columns, boolean grid) {
        if (columns <= 0) {
            return List.of();
        }
        var parts = new ArrayList<TuiSegment>();
        var fixed = new ArrayList<Cell>();
        var title = new ArrayList<Cell>();
        var id = new ArrayList<Cell>();
        var facts = new ArrayList<Cell>();
        for (var cell : cells) {
            switch (cell.kind()) {
                case NEED, STATE, LABEL, SUB_LABEL -> fixed.add(cell);
                case ID -> id.add(cell);
                case TITLE -> title.add(cell);
                case FACTS -> facts.add(cell);
            }
        }

        var prefixWidth = 0;
        for (var cell : fixed) {
            if (prefixWidth > 0) {
                prefixWidth++;
            }
            prefixWidth += grid ? cell.declaredWidth() : TuiLayout.displayWidth(cell.text());
        }
        int room = Math.max(0, columns - prefixWidth - (fixed.isEmpty() ? 0 : 1));

        var idText = join(id, " ");
        var titleText = join(title, " ");
        var factsText = join(facts, " ");
        int factsWidth = 0;
        int titleWidth = room;
        if (!facts.isEmpty() && !factsText.isEmpty()) {
            var desired = TuiLayout.displayWidth(factsText);
            factsWidth = Math.min(desired, Math.max(0, room - TITLE_MIN_COLUMNS - 1));
            if (factsWidth == 0) {
                // no room beside the title's floor: the facts give way first
                titleWidth = room;
            } else {
                titleWidth = room - factsWidth - 1;
            }
        }
        if (idText.isEmpty() && titleText.isEmpty()) {
            titleWidth = 0;
        }

        if (!grid) {
            // Below the grid the fixed cells keep their widths (the level's columns stay readable),
            // but the title is not padded to reserve a facts column: the line stays one line, the
            // facts give way first and the title last.
            var head = new ArrayList<TuiSegment>();
            for (int index = 0; index < fixed.size(); index++) {
                var cell = fixed.get(index);
                if (index > 0) {
                    head.add(TuiSegment.plain(" "));
                }
                var width = cell.declaredWidth();
                var written = Math.min(TuiLayout.displayWidth(cell.text()), width);
                head.addAll(cellSegments(cell, width));
                if (written < width) {
                    head.add(TuiSegment.plain(" ".repeat(width - written)));
                }
            }
            if (!fixed.isEmpty()) {
                head.add(TuiSegment.plain(" "));
            }
            var headWidth = widthOf(head);
            int titleRoom = Math.max(0, columns - headWidth - (idText.isEmpty() ? 0 : TuiLayout.displayWidth(idText) + 1));
            var titleCells = titleSegments(id, idText, title, titleText, titleRoom);
            var used = headWidth + widthOf(titleCells);
            int factsRoom = Math.max(0, columns - used - 1);
            var result = new ArrayList<TuiSegment>(head.size() + titleCells.size() + 3);
            result.addAll(head);
            result.addAll(titleCells);
            if (factsRoom > 0 && !factsText.isEmpty()) {
                result.add(TuiSegment.plain(" "));
                result.addAll(truncateSegments(facts, factsText, factsRoom));
            }
            return List.copyOf(result);
        }

        for (int index = 0; index < fixed.size(); index++) {
            var cell = fixed.get(index);
            if (index > 0) {
                parts.add(TuiSegment.plain(" "));
            }
            var width = cell.declaredWidth();
            var written = Math.min(TuiLayout.displayWidth(cell.text()), width);
            parts.addAll(cellSegments(cell, width));
            if (written < width) {
                parts.add(TuiSegment.plain(" ".repeat(width - written)));
            }
        }
        if (!fixed.isEmpty()) {
            parts.add(TuiSegment.plain(" "));
        }
        int titleWritten = 0;
        if (!idText.isEmpty()) {
            for (var cell : id) {
                parts.addAll(cell.segments());
            }
            titleWritten += TuiLayout.displayWidth(idText);
            if (!titleText.isEmpty()) {
                parts.add(TuiSegment.plain(" "));
                titleWritten++;
            }
        }
        if (!titleText.isEmpty()) {
            var titleRoom = Math.max(0, titleWidth - titleWritten);
            var titleCells = truncateSegments(title, titleText, titleRoom);
            parts.addAll(titleCells);
            titleWritten += widthOf(titleCells);
        }
        if (titleWritten < titleWidth) {
            parts.add(TuiSegment.plain(" ".repeat(titleWidth - titleWritten)));
        }
        if (factsWidth > 0 && !factsText.isEmpty()) {
            parts.add(TuiSegment.plain(" "));
            parts.addAll(truncateSegments(facts, factsText, factsWidth));
        }
        return List.copyOf(parts);
    }

    /**
     * @param cell  the cell
     * @param width the cell's declared width
     * @return the cell's segments, cut to the width on their visible text
     */
    private static List<TuiSegment> cellSegments(Cell cell, int width) {
        if (TuiLayout.displayWidth(cell.text()) <= width) {
            return cell.segments();
        }
        var cut = TuiLayout.truncate(cell.text(), width);
        var role = roleOfCell(cell);
        return List.of(role == null ? TuiSegment.plain(cut) : new TuiSegment(cut, role));
    }

    private static Style.@Nullable Role roleOfCell(Cell cell) {
        for (var segment : cell.segments()) {
            if (segment.role() != null) {
                return segment.role();
            }
        }
        return null;
    }

    private static List<TuiSegment> titleSegments(List<Cell> id, String idText, List<Cell> title, String titleText,
                        int titleRoom) {
        var segments = new ArrayList<TuiSegment>();
        for (var cell : id) {
            segments.addAll(cell.segments());
        }
        if (!idText.isEmpty() && !titleText.isEmpty()) {
            segments.add(TuiSegment.plain(" "));
        }
        if (!titleText.isEmpty()) {
            segments.addAll(truncateSegments(title, titleText, titleRoom));
        }
        return segments;
    }

    /**
     * @param segments the cell's segments
     * @param text     the cell's visible text
     * @param width    the columns the text may use
     * @return the segments cut to {@code width} on their visible text, the ellipsis marking the cut
     */
    private static List<TuiSegment> truncateSegments(List<Cell> segments, String text, int width) {
        if (width <= 0 || text.isEmpty()) {
            return List.of();
        }
        if (TuiLayout.displayWidth(text) <= width) {
            var all = new ArrayList<TuiSegment>();
            for (var cell : segments) {
                all.addAll(cell.segments());
            }
            return all;
        }
        var cut = TuiLayout.truncate(text, width);
        var role = roleOf(segments);
        return List.of(role == null ? TuiSegment.plain(cut) : new TuiSegment(cut, role));
    }

    private static Style.@Nullable Role roleOf(List<Cell> cells) {
        for (var cell : cells) {
            for (var segment : cell.segments()) {
                if (segment.role() != null) {
                    return segment.role();
                }
            }
        }
        return null;
    }

    private static String join(List<Cell> cells, String separator) {
        var text = new StringBuilder();
        for (var cell : cells) {
            if (cell.text().isEmpty()) {
                continue;
            }
            if (!text.isEmpty()) {
                text.append(separator);
            }
            text.append(cell.text());
        }
        return text.toString();
    }

    private static int widthOf(List<TuiSegment> segments) {
        int width = 0;
        for (var segment : segments) {
            width += TuiLayout.displayWidth(segment.text());
        }
        return width;
    }

    /** Builds one row's cells. */
    public static final class Builder {

        private final List<Cell> cells = new ArrayList<>(5);

        private Builder() {
        }

        /**
         * @param text the operator-attention kind, cut to the need column
         * @return this builder
         */
        public Builder need(@Nullable String text) {
            return need(text, Style.Role.ATTENTION);
        }

        /**
         * @param text the operator-attention kind
         * @param role the role it is drawn with, or {@code null}
         * @return this builder
         */
        public Builder need(@Nullable String text, Style.@Nullable Role role) {
            return cell(Kind.NEED, text, role);
        }

        /**
         * @param text the state glyph and its short word
         * @param role the role the state is drawn with, or {@code null}
         * @return this builder
         */
        public Builder state(@Nullable String text, Style.@Nullable Role role) {
            return cell(Kind.STATE, text, role);
        }

        /**
         * @param text the system view's figure label
         * @return this builder
         */
        public Builder label(@Nullable String text) {
            return label(text, Style.Role.PLACE);
        }

        /**
         * @param text the system view's figure label
         * @param role the role it is drawn with, or {@code null}
         * @return this builder
         */
        public Builder label(@Nullable String text, Style.@Nullable Role role) {
            return cell(Kind.LABEL, text, role);
        }

        /**
         * @param text the system view's sub-label
         * @return this builder
         */
        public Builder subLabel(@Nullable String text) {
            return cell(Kind.SUB_LABEL, text, null);
        }

        /**
         * @param text the id the row names
         * @return this builder
         */
        public Builder id(@Nullable String text) {
            return cell(Kind.ID, text, null);
        }

        /**
         * @param text the kind and title
         * @return this builder
         */
        public Builder title(@Nullable String text) {
            return cell(Kind.TITLE, text, null);
        }

        /**
         * @param text the facts
         * @return this builder
         */
        public Builder facts(@Nullable String text) {
            return facts(text, Style.Role.MUTED);
        }

        /**
         * @param text the facts
         * @param role the role they are drawn with, or {@code null}
         * @return this builder
         */
        public Builder facts(@Nullable String text, Style.@Nullable Role role) {
            return cell(Kind.FACTS, text, role);
        }

        /**
         * @param kind     the cell's kind
         * @param text     the cell's visible text, or {@code null}
         * @param role     the role it is drawn with, or {@code null}
         * @return this builder
         */
        public Builder cell(Kind kind, @Nullable String text, Style.@Nullable Role role) {
            if (text != null && !text.isEmpty()) {
                var safe = TuiLayout.sanitizeCell(text);
                cells.add(new Cell(kind, List.of(role == null
                                                ? TuiSegment.plain(safe) : new TuiSegment(safe, role))));
            }
            return this;
        }

        /**
         * @return the row
         */
        public RowLayout build() {
            return new RowLayout(cells);
        }
    }
}
