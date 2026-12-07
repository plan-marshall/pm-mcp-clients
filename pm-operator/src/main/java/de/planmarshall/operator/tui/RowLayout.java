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
import org.jline.utils.WCWidth;
import org.jspecify.annotations.Nullable;

/**
 * One row of the shared column grid (CLI-VD-S-04): the marker is drawn by {@link TuiLayout}, and the
 * row carries the cells after it — the need, the state, the label and sub-label of the system view,
 * the id, the kind and title, and the facts.
 *
 * <p>The grid applies from {@link TuiLayout#DETAIL_COLUMNS} columns on: the need, state, label and
 * sub-label cells take their declared widths ({@link #NEED_COLUMNS}, {@link #STATE_COLUMNS},
 * {@link #LABEL_COLUMNS}, {@link #SUB_LABEL_COLUMNS}), and the title and the facts share what is
 * left. Below that width the shared grid is not applied: the cells are joined with one space each,
 * the row stays one line, and the facts give way first.
 *
 * <p>Truncation is this class's own job, because the renderer's {@link TuiLayout} cuts a line from
 * left to right and would reach the id before the title. The id is kept whole: the facts give way
 * first, then the title's text is cut, and the id is never cut for the title's sake. Each cell keeps
 * its role when it is cut.
 *
 * <p>Every cell carries a colour role, never an escape sequence: the state glyph takes its state's
 * role, the need the attention role, the id the place weight, and the facts the muted weight.
 * {@link TuiLayout} maps the roles to the terminal's attributes, so a screen under {@code NO_COLOR}
 * keeps the same visible text.
 */
public final class RowLayout {

    /** The need column's width: the operator-attention kind with its {@code !}, cut to fit. */
    public static final int NEED_COLUMNS = 12;

    /** The state column's width: the state glyph and the short closed word. */
    public static final int STATE_COLUMNS = 12;

    /** The system view's label column: nine cells, the tenth being its separator. */
    public static final int LABEL_COLUMNS = 9;

    /** The system view's sub-label column. */
    public static final int SUB_LABEL_COLUMNS = 12;

    /** The smallest width the kind-and-title cell keeps when the facts arrive beside it. */
    public static final int TITLE_MIN_COLUMNS = 40;

    private static final String ASCII_SUFFIX = "...";
    private static final String SEPARATOR = " ";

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
     * @return the row's cells in the order they are drawn
     */
    public List<Cell> cells() {
        return cells;
    }

    /**
     * @return the row's visible text with one space between the cells, never truncated
     */
    public String line() {
        var text = new StringBuilder();
        for (var cell : cells) {
            if (cell.text().isEmpty()) {
                continue;
            }
            if (!text.isEmpty()) {
                text.append(SEPARATOR);
            }
            text.append(cell.text());
        }
        return text.toString().stripTrailing();
    }

    /**
     * Draws the row.
     *
     * @param columns the columns the row's cells may use, the marker's two columns excluded
     * @param grid    whether the terminal is wide enough for the grid
     * @return the row's segments, each cell in its role
     */
    public List<TuiSegment> compose(int columns, boolean grid) {
        return compose(columns, grid, false);
    }

    /**
     * Draws the row.
     *
     * @param columns the columns the row's cells may use, the marker's two columns excluded
     * @param grid    whether the terminal is wide enough for the grid
     * @param ascii   whether the locale is not UTF-8, so the cells and their cut suffix come from
     *                the ASCII table
     * @return the row's segments, each cell in its role
     */
    public List<TuiSegment> compose(int columns, boolean grid, boolean ascii) {
        if (columns <= 0) {
            return List.of();
        }
        var suffix = ascii ? ASCII_SUFFIX : Glyphs.ELLIPSIS;
        var fixed = select(Kind.NEED, Kind.STATE, Kind.LABEL, Kind.SUB_LABEL);
        var id = group(select(Kind.ID), ascii);
        var title = group(select(Kind.TITLE), ascii);
        var facts = group(select(Kind.FACTS), ascii);
        return grid
                            ? gridLine(fixed, id, title, facts, columns, suffix, ascii)
                            : plainLine(fixed, id, title, facts, columns, suffix, ascii);
    }

    private List<TuiSegment> gridLine(List<Cell> fixedCells, List<TuiSegment> id, List<TuiSegment> title,
                        List<TuiSegment> facts, int columns, String suffix, boolean ascii) {
        var prefix = new ArrayList<TuiSegment>();
        for (var cell : fixedCells) {
            if (!prefix.isEmpty()) {
                prefix.add(TuiSegment.plain(SEPARATOR));
            }
            int width = cell.declaredWidth();
            var rendered = cellText(cell, ascii);
            var fitted = truncateText(rendered, width, suffix);
            prefix.add(segment(fitted, roleOf(cell)));
            var written = TuiLayout.displayWidth(fitted);
            if (written < width) {
                prefix.add(TuiSegment.plain(SEPARATOR.repeat(width - written)));
            }
        }
        if (!fixedCells.isEmpty()) {
            prefix.add(TuiSegment.plain(SEPARATOR));
        }
        int room = Math.max(0, columns - width(prefix));
        var head = concat(id, title);
        int headWidth = width(head);

        int titleWidth;
        int factsWidth;
        if (head.isEmpty()) {
            titleWidth = 0;
            factsWidth = Math.min(width(facts), room);
        } else if (facts.isEmpty()) {
            titleWidth = room;
            factsWidth = 0;
        } else {
            titleWidth = Math.clamp(headWidth, Math.min(TITLE_MIN_COLUMNS, room), room);
            var factLimit = Math.max(0, room - titleWidth - 1);
            factsWidth = Math.clamp(width(facts), 0, factLimit);
        }

        var line = new ArrayList<TuiSegment>(prefix.size() + titleWidth + factsWidth + 4);
        line.addAll(prefix);
        if (titleWidth > 0) {
            var titleCells = headWithin(id, title, titleWidth, suffix);
            line.addAll(titleCells);
            var written = width(titleCells);
            if (written < titleWidth) {
                line.add(TuiSegment.plain(SEPARATOR.repeat(titleWidth - written)));
            }
        }
        if (factsWidth > 0) {
            line.add(TuiSegment.plain(SEPARATOR));
            line.addAll(truncate(facts, factsWidth, suffix));
        }
        return List.copyOf(line);
    }

    private List<TuiSegment> plainLine(List<Cell> fixedCells, List<TuiSegment> id, List<TuiSegment> title,
                        List<TuiSegment> facts, int columns, String suffix, boolean ascii) {
        var head = new ArrayList<TuiSegment>();
        for (var cell : fixedCells) {
            if (cellText(cell, ascii).isEmpty()) {
                continue;
            }
            if (!head.isEmpty()) {
                head.add(TuiSegment.plain(SEPARATOR));
            }
            var safe = cellText(cell, ascii);
            head.add(segment(safe, roleOf(cell)));
        }
        int room = Math.max(0, columns - width(head));
        if (id.isEmpty() && title.isEmpty()) {
            var result = new ArrayList<TuiSegment>(head);
            if (!facts.isEmpty() && room > 0) {
                result.addAll(truncate(facts, room, suffix));
            }
            return List.copyOf(result);
        }
        int headWidth = width(head);
        int titleRoom = Math.max(0, room - (head.isEmpty() ? 0 : 1));
        var fitted = headWithin(id, title, titleRoom, suffix);
        var result = new ArrayList<TuiSegment>(head.size() + fitted.size() + 4);
        result.addAll(head);
        if (!head.isEmpty() && !fitted.isEmpty()) {
            result.add(TuiSegment.plain(SEPARATOR));
        }
        result.addAll(fitted);
        int factsRoom = Math.max(0, columns - headWidth - width(fitted) - 1);
        if (!facts.isEmpty() && factsRoom > 0) {
            result.add(TuiSegment.plain(SEPARATOR));
            result.addAll(truncate(facts, factsRoom, suffix));
        }
        return List.copyOf(result);
    }

    private List<Cell> select(Kind... kinds) {
        var selected = new ArrayList<Cell>(kinds.length);
        for (var kind : kinds) {
            for (var cell : cells) {
                if (cell.kind() == kind) {
                    selected.add(cell);
                }
            }
        }
        return selected;
    }

    /**
     * @param cells the cells of one group, in order
     * @param ascii whether the locale is not UTF-8
     * @return the cells' segments, one space between two cells, each keeping its role
     */
    private static List<TuiSegment> group(List<Cell> cells, boolean ascii) {
        var segments = new ArrayList<TuiSegment>();
        for (var cell : cells) {
            if (!segments.isEmpty()) {
                segments.add(TuiSegment.plain(SEPARATOR));
            }
            for (var segment : cell.segments()) {
                segments.add(ascii ? segment(Glyphs.ascii(segment.text()), segment.role()) : segment);
            }
        }
        return List.copyOf(segments);
    }

    private static TuiSegment segment(String text, Style.@Nullable Role role) {
        return role == null ? TuiSegment.plain(text) : TuiSegment.styled(text, role);
    }

    private static String cellText(Cell cell, boolean ascii) {
        var text = cell.text();
        return ascii ? Glyphs.ascii(text) : text;
    }

    private static Style.@Nullable Role roleOf(Cell cell) {
        for (var segment : cell.segments()) {
            if (segment.role() != null) {
                return segment.role();
            }
        }
        return null;
    }

    private static String truncateText(String text, int width, String suffix) {
        if (TuiLayout.displayWidth(text) <= width) {
            return text;
        }
        if (width <= TuiLayout.displayWidth(suffix)) {
            return suffix;
        }
        int budget = width - TuiLayout.displayWidth(suffix);
        return headToWidth(text, budget) + suffix;
    }

    /**
     * @param id    the id's segments
     * @param title the title's segments
     * @return the id followed by the title, one space between them, or the one that exists
     */
    private static List<TuiSegment> concat(List<TuiSegment> id, List<TuiSegment> title) {
        if (id.isEmpty()) {
            return title;
        }
        if (title.isEmpty()) {
            return id;
        }
        var all = new ArrayList<TuiSegment>(id.size() + title.size() + 1);
        all.addAll(id);
        all.add(TuiSegment.plain(SEPARATOR));
        all.addAll(title);
        return List.copyOf(all);
    }

    /**
     * @param id     the id's segments
     * @param title  the title's segments
     * @param width  the columns the two may use
     * @param suffix the cut suffix
     * @return the id and, when the title still fits beside it, the title; the separator is emitted
     *         only when the title renders
     */
    private static List<TuiSegment> headWithin(List<TuiSegment> id, List<TuiSegment> title, int width,
                        String suffix) {
        if (id.isEmpty()) {
            return truncate(title, width, suffix);
        }
        var idCells = truncate(id, width, suffix);
        int idWidth = width(idCells);
        if (title.isEmpty() || idWidth + 1 >= width) {
            return idCells;
        }
        var titleCells = truncate(title, width - idWidth - 1, suffix);
        return titleCells.isEmpty() ? idCells : concat(idCells, titleCells);
    }

    /**
     * @param segments the line's segments
     * @param width    the columns it may use
     * @param suffix   the cut suffix
     * @return the segments cut to {@code width}, each keeping its role, the suffix ending the cut
     */
    private static List<TuiSegment> truncate(List<TuiSegment> segments, int width, String suffix) {
        if (width <= 0) {
            return List.of();
        }
        if (width(segments) <= width) {
            return segments;
        }
        int suffixWidth = TuiLayout.displayWidth(suffix);
        if (width <= suffixWidth) {
            return List.of(segment(suffix, null));
        }
        int budget = width - suffixWidth;
        var fitted = new ArrayList<TuiSegment>(segments.size() + 1);
        int used = 0;
        for (var segment : segments) {
            int room = budget - used;
            if (room <= 0) {
                break;
            }
            var head = headToWidth(segment.text(), room);
            if (!head.isEmpty()) {
                fitted.add(segment(head, segment.role()));
                used += TuiLayout.displayWidth(head);
            }
            if (TuiLayout.displayWidth(segment.text()) > TuiLayout.displayWidth(head)) {
                fitted.add(segment(suffix, null));
                return List.copyOf(fitted);
            }
        }
        fitted.add(segment(suffix, null));
        return List.copyOf(fitted);
    }

    private static String headToWidth(String text, int maxColumns) {
        int used = 0;
        int index = 0;
        int end = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            int cells = Math.max(0, WCWidth.wcwidth(codePoint));
            if (used + cells > maxColumns) {
                break;
            }
            used += cells;
            index += Character.charCount(codePoint);
            end = index;
        }
        return text.substring(0, end);
    }

    private static int width(List<TuiSegment> segments) {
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
            return cell(Kind.ID, text, Style.Role.PLACE);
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
         * @param kind the cell's kind
         * @param text the cell's visible text, or {@code null}
         * @param role the role it is drawn with, or {@code null}
         * @return this builder
         */
        public Builder cell(Kind kind, @Nullable String text, Style.@Nullable Role role) {
            if (text != null && !text.isEmpty() || isFixed(kind)) {
                var safe = text == null ? "" : TuiLayout.sanitizeCell(text);
                cells.add(new Cell(kind, List.of(segment(safe, role))));
            }
            return this;
        }

        private static boolean isFixed(Kind kind) {
            return kind == Kind.NEED || kind == Kind.STATE || kind == Kind.LABEL
                                || kind == Kind.SUB_LABEL;
        }

        /**
         * @return the row
         */
        public RowLayout build() {
            return new RowLayout(cells);
        }
    }
}
