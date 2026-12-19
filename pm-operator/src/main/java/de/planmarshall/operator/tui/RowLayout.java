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
 * the row stays one line, and the facts give way first. A view may reserve columns for the leading
 * facts ({@link Builder#factsReserve(int)}): those columns are taken off the room before the title is
 * offered any, and the leading facts they cover are never cut, so a row whose first facts must
 * survive a long title keeps them.
 *
 * <p>Truncation is this class's own job, because the renderer's {@link TuiLayout} cuts a line from
 * left to right and would reach the id before the title. The id is kept whole: the facts give way
 * first, then the title's text is cut, and the id is never cut for the title's sake. It is shortened
 * with the cut suffix only when it alone exceeds the room the title has, which is what a reserved
 * facts width can make happen. Each cell keeps its role when it is cut.
 *
 * <p>Every cell carries a colour role or weight, never an escape sequence: the state glyph takes its
 * state's role, the need the attention role, the id the place weight, and the facts the muted role
 * (plain, no faint text) unless a view gives them the role its subject takes — the explorer gives a
 * project that needs the operator the attention role on the facts that name the need alone, the
 * readiness the role the printed list paints it with, and the counts and the age the muted role.
 * {@link TuiLayout} maps the roles to the terminal's attributes, drawing a colour role only on the
 * leading one- or two-cell glyph and leaving the text in the default foreground; a screen under
 * {@code NO_COLOR} keeps the same visible text.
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

    /**
     * The order the shared grid draws the cells in when the row does not declare one: the need, the
     * state, the label and sub-label of the system view, the id and the title, and the facts.
     */
    private static final List<Kind> DEFAULT_ORDER =
                        List.of(Kind.NEED, Kind.STATE, Kind.LABEL, Kind.SUB_LABEL, Kind.ID, Kind.TITLE,
                                            Kind.FACTS);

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
    private final List<Kind> order;
    private final int factsReserve;

    private RowLayout(List<Cell> cells, List<Kind> order, int factsReserve) {
        this.cells = List.copyOf(cells);
        this.order = List.copyOf(order);
        this.factsReserve = factsReserve;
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
     * @return the row's visible text with one space between the cells, in the row's declared cell
     *         order and never truncated
     */
    public String line() {
        var text = new StringBuilder();
        for (var kind : order) {
            for (var cell : cells) {
                if (cell.kind() != kind || cell.text().isEmpty()) {
                    continue;
                }
                if (!text.isEmpty()) {
                    text.append(SEPARATOR);
                }
                text.append(cell.text());
            }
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
        var id = group(select(Kind.ID), ascii);
        var title = group(select(Kind.TITLE), ascii);
        var head = concat(id, title);
        var facts = group(select(Kind.FACTS), ascii);
        return grid
                            ? gridLine(id, title, head, facts, columns, suffix, ascii)
                            : plainLine(id, title, head, facts, columns, suffix, ascii);
    }

    /** The cells a row draws, grouped so the line helpers stay within a readable parameter list. */
    private record Content(List<TuiSegment> id, List<TuiSegment> title, List<TuiSegment> facts,
    List<Cell> fixed) {
    }

    private List<TuiSegment> gridLine(List<TuiSegment> id, List<TuiSegment> title, List<TuiSegment> head,
                        List<TuiSegment> facts, int columns, String suffix, boolean ascii) {
        var content = new Content(id, title, facts, orderedFixedCells());
        int room = gridRoom(columns, content, head);
        int titleWidth = Math.min(gridTitleWidth(head, facts, room), titleRoom(room));
        int factsWidth = factsWidth(head, facts, room, titleWidth);
        return emit(content, titleWidth, factsWidth, suffix, ascii, true);
    }

    private List<TuiSegment> plainLine(List<TuiSegment> id, List<TuiSegment> title, List<TuiSegment> head,
                        List<TuiSegment> facts, int columns, String suffix, boolean ascii) {
        var content = new Content(id, title, facts, orderedFixedCells());
        int room = plainRoom(columns, content, head, ascii);
        int titleWidth = head.isEmpty() ? 0 : Math.clamp(width(head), 0, titleRoom(room));
        int factsWidth = factsWidth(head, facts, room, titleWidth);
        return emit(content, titleWidth, factsWidth, suffix, ascii, false);
    }

    private int gridRoom(int columns, Content content, List<TuiSegment> head) {
        int fixedWidth = 0;
        for (var cell : content.fixed()) {
            fixedWidth += cell.declaredWidth();
        }
        int chunks = content.fixed().size() + presence(head) + presence(content.facts());
        return Math.max(0, columns - fixedWidth - Math.max(0, chunks - 1));
    }

    private int plainRoom(int columns, Content content, List<TuiSegment> head, boolean ascii) {
        int fixedWidth = 0;
        int presentFixed = 0;
        for (var cell : content.fixed()) {
            var text = cellText(cell, ascii);
            if (!text.isEmpty()) {
                fixedWidth += TuiLayout.displayWidth(text);
                presentFixed++;
            }
        }
        int chunks = presentFixed + presence(head) + presence(content.facts());
        return Math.max(0, columns - fixedWidth - Math.max(0, chunks - 1));
    }

    private static int presence(List<TuiSegment> segments) {
        return segments.isEmpty() ? 0 : 1;
    }

    /**
     * @param room the columns the head and the facts share
     * @return the room the head keeps after the reserved facts, never negative
     */
    private int titleRoom(int room) {
        long available = (long) room - factsReserve;
        return available > 0 ? (int) available : 0;
    }

    private int gridTitleWidth(List<TuiSegment> head, List<TuiSegment> facts, int room) {
        if (head.isEmpty()) {
            return 0;
        }
        // A fixed cell after the head keeps its own column: the title gets a content-independent
        // width, so the cells after it start where they start on every row, and a longer title is
        // cut inside that width.
        if (fixedAfterHead()) {
            return Math.min(TITLE_MIN_COLUMNS, room);
        }
        return facts.isEmpty() ? room : Math.clamp(width(head), Math.min(TITLE_MIN_COLUMNS, room), room);
    }

    private static int factsWidth(List<TuiSegment> head, List<TuiSegment> facts, int room, int titleWidth) {
        if (facts.isEmpty()) {
            return 0;
        }
        return head.isEmpty() ? room : Math.clamp(width(facts), 0, Math.max(0, room - titleWidth));
    }

    private List<TuiSegment> emit(Content content, int titleWidth, int factsWidth, String suffix,
                        boolean ascii, boolean grid) {
        var line = new ArrayList<TuiSegment>();
        boolean headEmitted = false;
        for (var kind : order) {
            if ((kind == Kind.ID || kind == Kind.TITLE) && headEmitted) {
                continue;
            }
            var rendered = switch (kind) {
                case ID, TITLE -> {
                    headEmitted = true;
                    yield headCells(content.id(), content.title(), titleWidth, suffix);
                }
                case FACTS -> factsWidth > 0
                                    ? truncate(content.facts(), factsWidth, suffix, factsReserve)
                                    : List.<TuiSegment>of();
                default -> fixedRendered(cellOf(content.fixed(), kind), suffix, ascii, grid);
            };
            append(line, rendered);
        }
        return List.copyOf(line);
    }

    private static List<TuiSegment> fixedRendered(@Nullable Cell cell, String suffix, boolean ascii,
                        boolean grid) {
        if (cell == null) {
            return List.of();
        }
        if (grid) {
            return fixedSegments(cell, suffix, ascii);
        }
        var text = cellText(cell, ascii);
        return text.isEmpty() ? List.of() : List.of(segment(text, roleOf(cell)));
    }

    private boolean fixedAfterHead() {
        boolean headSeen = false;
        for (var kind : order) {
            if (kind == Kind.ID || kind == Kind.TITLE) {
                headSeen = true;
            } else if (headSeen && isFixedKind(kind)) {
                return true;
            }
        }
        return false;
    }

    private List<TuiSegment> headCells(List<TuiSegment> id, List<TuiSegment> title, int titleWidth,
                        String suffix) {
        if (titleWidth <= 0) {
            return List.of();
        }
        var head = headWithin(id, title, titleWidth, suffix);
        int written = width(head);
        if (written >= titleWidth) {
            return head;
        }
        var padded = new ArrayList<TuiSegment>(head.size() + 1);
        padded.addAll(head);
        padded.add(TuiSegment.plain(SEPARATOR.repeat(titleWidth - written)));
        return List.copyOf(padded);
    }

    private static List<TuiSegment> fixedSegments(Cell cell, String suffix, boolean ascii) {
        int width = cell.declaredWidth();
        var fitted = truncateText(cellText(cell, ascii), width, suffix);
        var segments = new ArrayList<TuiSegment>(2);
        segments.add(segment(fitted, roleOf(cell)));
        int written = TuiLayout.displayWidth(fitted);
        if (written < width) {
            segments.add(TuiSegment.plain(SEPARATOR.repeat(width - written)));
        }
        return segments;
    }

    private static void append(List<TuiSegment> line, List<TuiSegment> rendered) {
        if (rendered.isEmpty()) {
            return;
        }
        if (!line.isEmpty()) {
            line.add(TuiSegment.plain(SEPARATOR));
        }
        line.addAll(rendered);
    }

    private static @Nullable Cell cellOf(List<Cell> fixed, Kind kind) {
        for (var cell : fixed) {
            if (cell.kind() == kind) {
                return cell;
            }
        }
        return null;
    }

    private List<Cell> orderedFixedCells() {
        var fixed = new ArrayList<Cell>(4);
        for (var kind : order) {
            if (!isFixedKind(kind)) {
                continue;
            }
            for (var cell : cells) {
                if (cell.kind() == kind) {
                    fixed.add(cell);
                }
            }
        }
        return fixed;
    }

    private static boolean isFixedKind(Kind kind) {
        return kind == Kind.NEED || kind == Kind.STATE || kind == Kind.LABEL || kind == Kind.SUB_LABEL;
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
        return cut(segments, width, suffix);
    }

    /**
     * @param segments the line's segments
     * @param width    the columns it may use
     * @param suffix   the cut suffix
     * @param keep     the leading columns that are never cut; the tail is cut instead
     * @return the segments cut to {@code width}, the leading {@code keep} columns whole
     */
    private static List<TuiSegment> truncate(List<TuiSegment> segments, int width, String suffix, int keep) {
        if (keep <= 0) {
            return cut(segments, width, suffix);
        }
        if (width <= 0) {
            return List.of();
        }
        if (width(segments) <= width) {
            return segments;
        }
        int kept = 0;
        int index = 0;
        int limit = Math.min(keep, width);
        while (index < segments.size() && kept + width(segments.get(index)) <= limit) {
            kept += width(segments.get(index));
            index++;
        }
        if (index == 0) {
            return cut(segments, width, suffix);
        }
        var tail = cut(segments.subList(index, segments.size()), width - kept, suffix);
        var fitted = new ArrayList<TuiSegment>(index + tail.size());
        fitted.addAll(segments.subList(0, index));
        fitted.addAll(tail);
        return List.copyOf(fitted);
    }

    private static List<TuiSegment> cut(List<TuiSegment> segments, int width, String suffix) {
        if (width <= 0) {
            return List.of();
        }
        if (width(segments) <= width) {
            return segments;
        }
        int suffixWidth = TuiLayout.displayWidth(suffix);
        if (width <= suffixWidth) {
            // A cut suffix wider than the room left over would push the row past its columns: the
            // bound is the row's own width, so the suffix is dropped rather than overflowing.
            return width >= suffixWidth ? List.of(segment(suffix, null)) : List.of();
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

    private static int width(TuiSegment segment) {
        return TuiLayout.displayWidth(segment.text());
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
        private @Nullable List<Kind> order;
        private int factsReserve;

        private Builder() {
        }

        /**
         * Declares the order the row's cells are drawn in. A kind the order does not name is not
         * drawn; the id and the title stay one head cell, wherever the order names either of them.
         *
         * @param kinds the cell kinds in the order the view draws them
         * @return this builder
         */
        public Builder order(Kind... kinds) {
            order = List.of(kinds);
            return this;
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
         * @param text the kind and title, or the subject of a report
         * @param role the role it is drawn with, or {@code null}
         * @return this builder
         */
        public Builder title(@Nullable String text, Style.@Nullable Role role) {
            return cell(Kind.TITLE, text, role);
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
         * Draws the facts as several runs, each keeping its own role; the runs are joined without a
         * separator, so the view puts the separator into the runs themselves.
         *
         * @param segments the facts' visible runs, each with its role, or {@code null}
         * @return this builder
         */
        public Builder facts(@Nullable List<TuiSegment> segments) {
            return segments == null ? this : cell(Kind.FACTS, segments);
        }

        /**
         * Reserves columns for the leading facts: the title takes at most the room those columns
         * leave, and the reserved leading facts are never cut. A row that declines to reserve
         * nothing keeps the whole room for the title.
         *
         * @param columns the columns the leading facts keep, never negative
         * @return this builder
         */
        public Builder factsReserve(int columns) {
            factsReserve = Math.max(0, columns);
            return this;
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

        /**
         * @param kind     the cell's kind
         * @param segments the cell's visible runs, each keeping its own role
         * @return this builder
         */
        public Builder cell(Kind kind, List<TuiSegment> segments) {
            var safe = new ArrayList<TuiSegment>(segments.size());
            for (var segment : segments) {
                if (segment.text().isEmpty()) {
                    continue;
                }
                var text = TuiLayout.sanitizeCell(segment.text());
                var role = segment.role();
                safe.add(role == null ? TuiSegment.plain(text) : TuiSegment.styled(text, role));
            }
            if (!safe.isEmpty() || isFixed(kind)) {
                cells.add(new Cell(kind, safe));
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
            return new RowLayout(cells, order == null ? DEFAULT_ORDER : order, factsReserve);
        }
    }
}
