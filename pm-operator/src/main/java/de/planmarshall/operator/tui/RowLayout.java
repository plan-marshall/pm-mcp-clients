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

    /** The smallest width a need row's title keeps at 80 columns while its command stays whole. */
    public static final int COMPACT_TITLE_MIN_COLUMNS = 12;

    /** The need row's number column. */
    public static final int NUMBER_COLUMNS = 2;

    /** The need row's id column (a decision's or a waiver's id). */
    public static final int ID_FIELD_COLUMNS = 6;

    /** The need row's scope column. */
    public static final int SCOPE_COLUMNS = 8;

    /** The need row's age column. */
    public static final int AGE_COLUMNS = 6;

    /**
     * The order the shared grid draws the cells in when the row does not declare one: the need, the
     * state, the label and sub-label of the system view, the id and the title, and the facts.
     */
    private static final List<Kind> DEFAULT_ORDER = List.of(Kind.values());

    private static final String ASCII_SUFFIX = "...";
    private static final String SEPARATOR = " ";
    /** The blanks between the name of a row of the route and its facts, and before its time. */
    private static final int TIME_GAP = 2;

    /** The cell a row holds; its declared width is fixed for the first four kinds only. */
    public enum Kind {
        /** The operator-attention kind, the attention colour. */
        NEED(NEED_COLUMNS),
        /** The state glyph and its short word. */
        STATE(STATE_COLUMNS),
        /** The system view's figure label. */
        LABEL(LABEL_COLUMNS),
        /** The system view's sub-label, beside the label. */
        SUB_LABEL(SUB_LABEL_COLUMNS),
        /** The need row's number, right-aligned in its own column. */
        NUMBER(NUMBER_COLUMNS),
        /** The need row's decision or waiver id. */
        ID_FIELD(ID_FIELD_COLUMNS),
        /** The need row's scope word. */
        SCOPE(SCOPE_COLUMNS),
        /** The need row's age. */
        AGE(AGE_COLUMNS),
        /** The id the row names; never cut for the title's sake. */
        ID,
        /** The kind and title, cut last. */
        TITLE,
        /** The facts, cut first. */
        FACTS,
        /** The command that runs the row's act: never cut. */
        COMMAND,
        /** The time of a row of a plan's route, at the right end: never cut. */
        TIME;

        private final int width;

        Kind(int width) {
            this.width = width;
        }

        Kind() {
            this(0);
        }

        int width() {
            return width;
        }
    }

    /**
     * One cell of a row: its kind and the segments it is drawn from.
     *
     * @param kind     the cell's kind
     * @param segments the cell's visible text with its role
     * @param columns  the width of the cell in the grid, 0 for a cell of no fixed width
     */
    public record Cell(Kind kind, List<TuiSegment> segments, int columns) {

        /**
         * @param kind     the cell's kind
         * @param segments the cell's visible text with its role
         * @param columns  the width of the cell in the grid, 0 for a cell of no fixed width
         */
        public Cell {
            Objects.requireNonNull(kind, "kind");
            segments = List.copyOf(Objects.requireNonNull(segments, "segments"));
        }

        /**
         * @param kind     the cell's kind, which declares its width
         * @param segments the cell's visible text with its role
         */
        public Cell(Kind kind, List<TuiSegment> segments) {
            this(kind, segments, kind.width());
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
            return columns;
        }
    }

    private final List<Cell> cells;
    private final List<Kind> order;
    private final int factsReserve;
    /** The columns the leading fact takes more in the ASCII table, where an umlaut is two letters. */
    private final int factsAsciiExtra;
    private final int idColumns;
    private final int titleColumns;
    private final int indent;

    private RowLayout(List<Cell> cells, List<Kind> order, int factsReserve, int factsAsciiExtra, int idColumns,
                        int titleColumns, int indent) {
        this.cells = List.copyOf(cells);
        this.order = List.copyOf(order);
        this.factsReserve = factsReserve;
        this.factsAsciiExtra = factsAsciiExtra;
        this.idColumns = idColumns;
        this.titleColumns = titleColumns;
        this.indent = indent;
    }

    /**
     * @param columns the extra leading indent in cells
     * @return this row with that leading indent
     */
    public RowLayout indented(int columns) {
        return new RowLayout(cells, order, factsReserve, factsAsciiExtra, idColumns, titleColumns,
                            Math.max(0, columns));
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

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof RowLayout other)) {
            return false;
        }
        return factsReserve == other.factsReserve && factsAsciiExtra == other.factsAsciiExtra
                            && idColumns == other.idColumns && titleColumns == other.titleColumns && indent == other.indent
                            && cells.equals(other.cells) && order.equals(other.order);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cells, order, factsReserve, factsAsciiExtra, idColumns, titleColumns, indent);
    }

    /**
     * @return the row's visible text with one space between the cells, in the row's declared cell
     *         order and never truncated
     */
    public String line() {
        var text = new StringBuilder();
        if (indent > 0) {
            text.append(" ".repeat(indent));
        }
        for (var kind : order) {
            for (var cell : cells) {
                if (cell.kind() != kind || cell.text().isEmpty()) {
                    continue;
                }
                if (!text.isEmpty() && !text.toString().isBlank()) {
                    text.append(SEPARATOR);
                }
                text.append(fixedCellText(cell));
            }
        }
        return text.toString().stripTrailing();
    }

    /**
     * @return the row's complete visible text with one space between the cells, never truncated
     */
    public String fullText() {
        var text = new StringBuilder();
        if (indent > 0) {
            text.append(" ".repeat(indent));
        }
        for (var kind : order) {
            for (var cell : cells) {
                if (cell.kind() != kind || cell.text().isEmpty()) {
                    continue;
                }
                if (!text.isEmpty() && !text.toString().isBlank()) {
                    text.append(SEPARATOR);
                }
                text.append(cell.text());
            }
        }
        return text.toString();
    }

    private String fixedCellText(Cell cell) {
        final int width;
        if (cell.kind() == Kind.ID) {
            width = idColumns;
        } else if (cell.kind() == Kind.TITLE) {
            width = titleColumns;
        } else {
            width = 0;
        }
        if (width <= 0) {
            return cell.text();
        }
        var raw = cell.text();
        var fitted = TuiLayout.displayWidth(raw) > width
                            ? TuiLayout.truncate(raw, width)
                            : raw;
        var missing = width - TuiLayout.displayWidth(fitted);
        return missing > 0 ? fitted + " ".repeat(missing) : fitted;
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
        var pieces = composePieces(columns, grid, ascii);
        var segments = new ArrayList<TuiSegment>(pieces.size());
        for (var piece : pieces) {
            segments.add(piece.segment());
        }
        return List.copyOf(segments);
    }

    /**
     * Draws the row for the renderer, keeping the character length of a leading colour glyph so
     * the renderer can colour a glyph that the ASCII table replaced.
     *
     * @param columns the columns the row's cells may use, the marker's two columns excluded
     * @param grid    whether the terminal is wide enough for the grid
     * @param ascii   whether the locale is not UTF-8, so the cells and their cut suffix come from
     *                the ASCII table
     * @return the row's rendered runs, each cell in its role
     */
    List<Piece> composePieces(int columns, boolean grid, boolean ascii) {
        if (columns <= 0) {
            return List.of();
        }
        if (indent >= columns) {
            return List.of(plainPiece(" ".repeat(columns)));
        }
        var contentColumns = columns - indent;
        var suffix = ascii ? ASCII_SUFFIX : Glyphs.ELLIPSIS;
        List<Piece> pieces;
        if (!select(Kind.COMMAND).isEmpty()) {
            pieces = commandLine(contentColumns, suffix, ascii);
        } else if (!select(Kind.TIME).isEmpty()) {
            pieces = timedLine(contentColumns, suffix, ascii);
        } else {
            var id = fixedGroup(select(Kind.ID), ascii, idColumns, suffix);
            var title = fixedGroup(select(Kind.TITLE), ascii, titleColumns, suffix);
            var head = concat(id, title);
            var facts = group(select(Kind.FACTS), ascii);
            pieces = grid
                                ? gridLine(id, title, head, facts, contentColumns, suffix, ascii)
                                : plainLine(id, title, head, facts, contentColumns, suffix, ascii);
        }
        if (indent <= 0) {
            return pieces;
        }
        var indented = new ArrayList<Piece>(pieces.size() + 1);
        indented.add(plainPiece(" ".repeat(indent)));
        indented.addAll(pieces);
        return List.copyOf(indented);
    }

    /**
     * A row of a plan's route: its sign, its name and its facts, and at the right end its time. The
     * time is never cut, the text gives way ({@code shared/plan-route.adoc#route}).
     */
    private List<Piece> timedLine(int columns, String suffix, boolean ascii) {
        var time = new StringBuilder();
        for (var cell : select(Kind.TIME)) {
            time.append(cellText(cell, ascii));
        }
        int timeWidth = TuiLayout.displayWidth(time.toString());
        int room = timeWidth == 0 ? columns : Math.max(0, columns - timeWidth - TIME_GAP);
        var text = new ArrayList<Piece>();
        for (var cell : select(Kind.STATE)) {
            text.add(cellPiece(cell, ascii));
            text.add(plainPiece(SEPARATOR));
        }
        text.addAll(group(select(Kind.TITLE), ascii));
        var facts = group(select(Kind.FACTS), ascii);
        if (!facts.isEmpty()) {
            text.add(plainPiece(SEPARATOR.repeat(TIME_GAP)));
            text.addAll(facts);
        }
        var line = new ArrayList<>(cut(text, room, suffix));
        if (timeWidth > 0) {
            line.add(plainPiece(SEPARATOR.repeat(Math.max(0, columns - timeWidth - width(line)))));
            line.add(plainPiece(time.toString()));
        }
        return List.copyOf(line);
    }

    private static List<Piece> fixedGroup(List<Cell> cells, boolean ascii, int width, String suffix) {
        var grouped = group(cells, ascii);
        if (width <= 0 || grouped.isEmpty()) {
            return grouped;
        }
        var text = new StringBuilder();
        for (var piece : grouped) {
            text.append(piece.text());
        }
        var fitted = truncateText(text.toString(), width, suffix);
        var padded = fitted + SEPARATOR.repeat(Math.max(0, width - TuiLayout.displayWidth(fitted)));
        var first = grouped.getFirst();
        return List.of(new Piece(padded, first.role(), fittedPiece(first, fitted).glyphEnd()));
    }

    /**
     * A need row whose command is never cut: the command keeps its whole width at the right, the
     * title keeps at least {@link #COMPACT_TITLE_MIN_COLUMNS} columns while it fits, and the
     * optional id, scope and age columns are left out before the title's minimum or the command
     * gives way. The act verb and the title are cut with the locale's suffix first.
     *
     * @param columns the columns the row's cells may use
     * @param suffix  the cut suffix
     * @param ascii   whether the locale is not UTF-8
     * @return the rendered runs in their order
     */
    private record CommandCells(@Nullable Cell command, @Nullable Cell number, @Nullable Cell act,
    @Nullable Cell id, @Nullable Cell scope, @Nullable Cell age, @Nullable Cell title) {
    }

    private record CommandWidths(int actWidth, int titleWidth, boolean includeId, boolean includeScope,
    boolean includeAge) {
    }

    private List<Piece> commandLine(int columns, String suffix, boolean ascii) {
        var cellsForLine = new CommandCells(cellOf(cells, Kind.COMMAND), cellOf(cells, Kind.NUMBER),
                            cellOf(cells, Kind.NEED), cellOf(cells, Kind.ID_FIELD), cellOf(cells, Kind.SCOPE),
                            cellOf(cells, Kind.AGE), cellOf(cells, Kind.TITLE));
        var commandCell = cellsForLine.command();
        var commandText = commandCell == null ? "" : cellText(commandCell, ascii);
        var commandWidth = TuiLayout.displayWidth(commandText);
        var reserved = commandWidth > 0 ? commandWidth + 1 : 0;
        var widths = commandWidths(Math.max(0, columns - reserved), cellsForLine);
        var line = new ArrayList<Piece>();
        for (var kind : order) {
            append(line, commandPieces(kind, cellsForLine, widths, commandText, commandWidth, suffix, ascii));
        }
        return List.copyOf(line);
    }

    private static CommandWidths commandWidths(int available, CommandCells cells) {
        var numberWidth = cells.number() != null ? NUMBER_COLUMNS : 0;
        var actWidth = cells.act() != null ? NEED_COLUMNS : 0;
        var titleMin = cells.title() != null ? COMPACT_TITLE_MIN_COLUMNS : 0;
        var mandatory = fixedMandatory(cells, numberWidth, actWidth);
        while (actWidth > 1 && mandatory + titleMin > available) {
            actWidth--;
            mandatory--;
        }
        int titleWidth = cells.title() == null ? 0 : Math.max(0, available - mandatory);
        return optionalCommandWidths(cells, titleWidth, titleMin, actWidth);
    }

    private static int fixedMandatory(CommandCells cells, int numberWidth, int actWidth) {
        boolean numbered = cells.number() != null;
        int mandatory = numberWidth + actWidth;
        if (numbered) {
            mandatory += 1;
        }
        if (cells.act() != null && numbered) {
            mandatory += 1;
        }
        if (cells.title() != null) {
            mandatory += 1;
        }
        return mandatory;
    }

    private static CommandWidths optionalCommandWidths(CommandCells cells, int titleWidth, int titleMin,
                        int actWidth) {
        // Include each optional field while the title still keeps its minimum width.
        var includeId = false;
        var includeScope = false;
        var includeAge = false;
        var optionalUsed = 0;
        if (cells.id() != null && titleWidth - (ID_FIELD_COLUMNS + 1) >= titleMin) {
            includeId = true;
            optionalUsed += ID_FIELD_COLUMNS + 1;
        }
        if (cells.scope() != null && titleWidth - optionalUsed - (SCOPE_COLUMNS + 1) >= titleMin) {
            includeScope = true;
            optionalUsed += SCOPE_COLUMNS + 1;
        }
        if (cells.age() != null && titleWidth - optionalUsed - (AGE_COLUMNS + 1) >= titleMin) {
            includeAge = true;
            optionalUsed += AGE_COLUMNS + 1;
        }
        return new CommandWidths(actWidth, titleWidth - optionalUsed, includeId, includeScope, includeAge);
    }

    private List<Piece> commandPieces(Kind kind, CommandCells cells, CommandWidths widths,
                        String commandText, int commandWidth, String suffix, boolean ascii) {
        return switch (kind) {
            case NUMBER -> numberPieces(cells, suffix, ascii);
            case NEED -> commandCellPieces(cells.act(), widths.actWidth(), suffix, ascii, false);
            case ID_FIELD -> includedCommandCell(cells.id(), widths.includeId(), ID_FIELD_COLUMNS, suffix,
                                ascii, false);
            case SCOPE -> includedCommandCell(cells.scope(), widths.includeScope(), SCOPE_COLUMNS, suffix,
                                ascii, false);
            case AGE -> includedCommandCell(cells.age(), widths.includeAge(), AGE_COLUMNS, suffix, ascii,
                                true);
            case TITLE -> titleCommandPieces(cells.title(), widths.titleWidth(), suffix, ascii);
            case COMMAND -> commandVerbPieces(commandText, commandWidth, cells.command());
            default -> List.of();
        };
    }

    private static List<Piece> numberPieces(CommandCells cells, String suffix, boolean ascii) {
        return commandCellPieces(cells.number(), NUMBER_COLUMNS, suffix, ascii, true);
    }

    private static List<Piece> commandCellPieces(@Nullable Cell cell, int width, String suffix,
                        boolean ascii, boolean rightAlign) {
        return cell == null ? List.of() : List.of(truncatedCell(cell, width, suffix, ascii, rightAlign));
    }

    private static List<Piece> includedCommandCell(@Nullable Cell cell, boolean included, int width,
                        String suffix, boolean ascii, boolean rightAlign) {
        return included ? commandCellPieces(cell, width, suffix, ascii, rightAlign) : List.of();
    }

    private static List<Piece> titleCommandPieces(@Nullable Cell titleCell, int titleWidth, String suffix,
                        boolean ascii) {
        return titleCell == null ? List.of() : titlePieces(titleCell, titleWidth, suffix, ascii);
    }

    private static List<Piece> commandVerbPieces(String commandText, int commandWidth,
                        @Nullable Cell commandCell) {
        return commandWidth > 0 ? List.of(textPiece(commandText, roleOf(commandCell))) : List.of();
    }

    private static List<Piece> titlePieces(Cell titleCell, int titleWidth, String suffix, boolean ascii) {
        var shown = truncatedCell(titleCell, titleWidth, suffix, ascii, false);
        var written = TuiLayout.displayWidth(shown.text());
        if (written < titleWidth) {
            return List.of(shown, plainPiece(SEPARATOR.repeat(titleWidth - written)));
        }
        return List.of(shown);
    }

    private static Piece truncatedCell(Cell cell, int width, String suffix, boolean ascii, boolean rightAlign) {
        if (width <= 0) {
            return plainPiece("");
        }
        var raw = cellText(cell, ascii);
        var fitted = truncateText(raw, width, suffix);
        var written = TuiLayout.displayWidth(fitted);
        var padded = rightAlign && written < width
                            ? SEPARATOR.repeat(width - written) + fitted
                            : fitted + SEPARATOR.repeat(Math.max(0, width - written));
        var piece = cellPiece(cell, ascii);
        return new Piece(padded, piece.role(), fittedPiece(piece, fitted).glyphEnd());
    }

    /**
     * One rendered run of a row: its visible text, its role, and the character index after a
     * leading colour glyph when the original text began with one (0 otherwise).
     *
     * @param text     the visible text
     * @param role     the role, or {@code null}
     * @param glyphEnd the character index after a leading colour glyph, or 0
     */
    record Piece(String text, Style.@Nullable Role role, int glyphEnd) {

        Piece {
            Objects.requireNonNull(text, "text");
        }

        TuiSegment segment() {
            return role == null ? TuiSegment.plain(text) : TuiSegment.styled(text, role);
        }
    }

    /**
     * Identifies a leading colour glyph in raw text and remembers its character length.
     *
     * @param text the visible text
     * @param role the role, or {@code null}
     * @return the run with its leading glyph marked
     */
    static Piece textPiece(String text, Style.@Nullable Role role) {
        if (role == null || !role.coloured()) {
            return new Piece(text, role, 0);
        }
        return new Piece(text, role, Math.max(0, Glyphs.leadingGlyphEnd(text)));
    }

    /**
     * Renders a run through the ASCII table, preserving the length of a converted leading glyph.
     *
     * @param piece the run in the UTF-8 table
     * @return the run in the ASCII table
     */
    static Piece asciiPiece(Piece piece) {
        var converted = Glyphs.ascii(piece.text());
        if (piece.glyphEnd() == 0 || piece.text().isEmpty()) {
            return new Piece(converted, piece.role(), 0);
        }
        var first = new String(Character.toChars(piece.text().codePointAt(0)));
        return new Piece(converted, piece.role(), Glyphs.ascii(first).length());
    }

    /** A run with no role and no leading glyph. */
    private static Piece plainPiece(String text) {
        return new Piece(text, null, 0);
    }

    /** The cells a row draws, grouped so the line helpers stay within a readable parameter list. */
    private record Content(List<Piece> id, List<Piece> title, List<Piece> facts,
    List<Cell> fixed) {
    }

    private List<Piece> gridLine(List<Piece> id, List<Piece> title, List<Piece> head,
                        List<Piece> facts, int columns, String suffix, boolean ascii) {
        var content = new Content(id, title, facts, orderedFixedCells());
        int room = gridRoom(columns, content, head);
        int titleWidth = Math.min(gridTitleWidth(head, facts, room), titleRoom(room, ascii));
        int factsWidth = factsWidth(head, facts, room, titleWidth);
        return emit(content, titleWidth, factsWidth, suffix, ascii, true);
    }

    private List<Piece> plainLine(List<Piece> id, List<Piece> title, List<Piece> head,
                        List<Piece> facts, int columns, String suffix, boolean ascii) {
        var content = new Content(id, title, facts, orderedFixedCells());
        int room = plainRoom(columns, content, head, ascii);
        int titleWidth = head.isEmpty() ? 0 : Math.clamp(width(head), 0, titleRoom(room, ascii));
        int factsWidth = factsWidth(head, facts, room, titleWidth);
        return emit(content, titleWidth, factsWidth, suffix, ascii, false);
    }

    private int gridRoom(int columns, Content content, List<Piece> head) {
        int fixedWidth = 0;
        for (var cell : content.fixed()) {
            fixedWidth += cell.declaredWidth();
        }
        int chunks = content.fixed().size() + presence(head)
                            + (fixedAfterHead() || presence(content.facts()) > 0 ? 1 : 0);
        return Math.max(0, columns - fixedWidth - Math.max(0, chunks - 1));
    }

    private int plainRoom(int columns, Content content, List<Piece> head, boolean ascii) {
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

    private static int presence(List<Piece> segments) {
        return segments.isEmpty() ? 0 : 1;
    }

    /**
     * @param room  the columns the head and the facts share
     * @param ascii whether the row is written in the ASCII table
     * @return the room the head keeps after the reserved facts, never negative
     */
    private int titleRoom(int room, boolean ascii) {
        long available = (long) room - reservedFacts(ascii);
        return available > 0 ? (int) available : 0;
    }

    private int reservedFacts(boolean ascii) {
        return ascii ? factsReserve + factsAsciiExtra : factsReserve;
    }

    private int gridTitleWidth(List<Piece> head, List<Piece> facts, int room) {
        if (head.isEmpty()) {
            return 0;
        }
        // A fixed cell after the head keeps its own column: the title gets a content-independent
        // width, so the cells after it start where they start on every row, and a longer title is
        // cut inside that width.
        if (fixedAfterHead()) {
            return Math.clamp((long) room / 2, 0, TITLE_MIN_COLUMNS);
        }
        return facts.isEmpty() ? room : Math.clamp(width(head), Math.min(TITLE_MIN_COLUMNS, room), room);
    }

    private static int factsWidth(List<Piece> head, List<Piece> facts, int room, int titleWidth) {
        if (facts.isEmpty()) {
            return 0;
        }
        return head.isEmpty() ? room : Math.clamp(width(facts), 0, Math.max(0, room - titleWidth));
    }

    private List<Piece> emit(Content content, int titleWidth, int factsWidth, String suffix,
                        boolean ascii, boolean grid) {
        var line = new ArrayList<Piece>();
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
                                    ? truncate(content.facts(), factsWidth, suffix, reservedFacts(ascii))
                                    : List.<Piece>of();
                default -> fixedRendered(cellOf(content.fixed(), kind), suffix, ascii, grid);
            };
            append(line, rendered);
        }
        return List.copyOf(line);
    }

    private static List<Piece> fixedRendered(@Nullable Cell cell, String suffix, boolean ascii,
                        boolean grid) {
        if (cell == null) {
            return List.of();
        }
        if (grid) {
            return fixedSegments(cell, suffix, ascii);
        }
        var piece = cellPiece(cell, ascii);
        return piece.text().isEmpty() ? List.of() : List.of(piece);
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

    private List<Piece> headCells(List<Piece> id, List<Piece> title, int titleWidth,
                        String suffix) {
        if (titleWidth <= 0) {
            return List.of();
        }
        var head = headWithin(id, title, titleWidth, suffix);
        int written = width(head);
        if (written >= titleWidth) {
            return head;
        }
        var padded = new ArrayList<Piece>(head.size() + 1);
        padded.addAll(head);
        padded.add(plainPiece(SEPARATOR.repeat(titleWidth - written)));
        return List.copyOf(padded);
    }

    private static List<Piece> fixedSegments(Cell cell, String suffix, boolean ascii) {
        int width = cell.declaredWidth();
        var piece = cellPiece(cell, ascii);
        var fitted = truncateText(piece.text(), width, suffix);
        var segments = new ArrayList<Piece>(2);
        segments.add(fittedPiece(piece, fitted));
        int written = TuiLayout.displayWidth(fitted);
        if (written < width) {
            segments.add(plainPiece(SEPARATOR.repeat(width - written)));
        }
        return segments;
    }

    private static void append(List<Piece> line, List<Piece> rendered) {
        if (rendered.isEmpty()) {
            return;
        }
        if (!line.isEmpty()) {
            line.add(plainPiece(SEPARATOR));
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
        return kind.width() > 0;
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
    private static List<Piece> group(List<Cell> cells, boolean ascii) {
        var segments = new ArrayList<Piece>();
        for (var cell : cells) {
            if (!segments.isEmpty()) {
                segments.add(plainPiece(SEPARATOR));
            }
            for (var segment : cell.segments()) {
                var run = textPiece(segment.text(), segment.role());
                segments.add(ascii ? asciiPiece(run) : run);
            }
        }
        return List.copyOf(segments);
    }

    /**
     * A cell's text as one run, with its leading glyph marked. The state cell carries the glyph
     * its state selects, including its ASCII fallback supplied by the view under a non-UTF-8
     * locale, so the run keeps that glyph's identity for the colour role.
     *
     * @param cell  the cell
     * @param ascii whether the locale is not UTF-8
     * @return the cell's run
     */
    private static Piece cellPiece(Cell cell, boolean ascii) {
        var role = roleOf(cell);
        var raw = cell.text();
        var rendered = ascii ? Glyphs.ascii(raw) : raw;
        if (role == null || !role.coloured()) {
            return new Piece(rendered, role, 0);
        }
        int rawEnd = Math.max(0, Glyphs.leadingGlyphEnd(raw));
        if (rawEnd > 0) {
            int glyphEnd = ascii ? Glyphs.ascii(raw.substring(0, rawEnd)).length() : rawEnd;
            return new Piece(rendered, role, glyphEnd);
        }
        if (cell.kind() == Kind.STATE && Glyphs.startsWithAsciiStateGlyph(rendered)) {
            int glyphEnd = rendered.indexOf(' ');
            return new Piece(rendered, role, glyphEnd < 0 ? rendered.length() : glyphEnd);
        }
        return new Piece(rendered, role, 0);
    }

    private static Piece fittedPiece(Piece original, String fitted) {
        int glyphEnd = 0;
        if (original.glyphEnd() > 0 && fitted.length() >= original.glyphEnd()
                            && fitted.startsWith(original.text().substring(0, original.glyphEnd()))) {
            glyphEnd = original.glyphEnd();
        }
        return new Piece(fitted, original.role(), glyphEnd);
    }

    private static String cellText(Cell cell, boolean ascii) {
        var text = cell.text();
        return ascii ? Glyphs.ascii(text) : text;
    }

    private static Style.@Nullable Role roleOf(@Nullable Cell cell) {
        if (cell == null) {
            return null;
        }
        for (var segment : cell.segments()) {
            if (segment.role() != null) {
                return segment.role();
            }
        }
        return null;
    }

    private static String truncateText(String text, int width, String suffix) {
        if (width <= 0) {
            return "";
        }
        if (TuiLayout.displayWidth(text) <= width) {
            return text;
        }
        int suffixWidth = TuiLayout.displayWidth(suffix);
        if (width <= suffixWidth) {
            return width >= suffixWidth ? suffix : "";
        }
        int budget = width - suffixWidth;
        return headToWidth(text, budget) + suffix;
    }

    /**
     * @param id    the id's segments
     * @param title the title's segments
     * @return the id followed by the title, one space between them, or the one that exists
     */
    private static List<Piece> concat(List<Piece> id, List<Piece> title) {
        if (id.isEmpty()) {
            return title;
        }
        if (title.isEmpty()) {
            return id;
        }
        var all = new ArrayList<Piece>(id.size() + title.size() + 1);
        all.addAll(id);
        all.add(plainPiece(SEPARATOR));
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
    private static List<Piece> headWithin(List<Piece> id, List<Piece> title, int width,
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
    private static List<Piece> truncate(List<Piece> segments, int width, String suffix) {
        return cut(segments, width, suffix);
    }

    /**
     * @param segments the line's segments
     * @param width    the columns it may use
     * @param suffix   the cut suffix
     * @param keep     the leading columns that are never cut; the tail is cut instead
     * @return the segments cut to {@code width}, the leading {@code keep} columns whole
     */
    private static List<Piece> truncate(List<Piece> segments, int width, String suffix, int keep) {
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
        var fitted = new ArrayList<Piece>(index + tail.size());
        fitted.addAll(segments.subList(0, index));
        fitted.addAll(tail);
        return List.copyOf(fitted);
    }

    private static List<Piece> cut(List<Piece> segments, int width, String suffix) {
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
            return width >= suffixWidth ? List.of(plainPiece(suffix)) : List.of();
        }
        int budget = width - suffixWidth;
        var fitted = new ArrayList<Piece>(segments.size() + 1);
        int used = 0;
        for (var segment : segments) {
            int room = budget - used;
            if (room <= 0) {
                break;
            }
            var head = headToWidth(segment.text(), room);
            if (!head.isEmpty()) {
                fitted.add(fittedPiece(segment, head));
                used += TuiLayout.displayWidth(head);
            }
            if (TuiLayout.displayWidth(segment.text()) > TuiLayout.displayWidth(head)) {
                fitted.add(plainPiece(suffix));
                return List.copyOf(fitted);
            }
        }
        fitted.add(plainPiece(suffix));
        return List.copyOf(fitted);
    }

    private static int width(Piece segment) {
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

    private static int width(List<Piece> segments) {
        int width = 0;
        for (var segment : segments) {
            width += TuiLayout.displayWidth(segment.text());
        }
        return width;
    }

    /** Builds one row's cells. */
    public static final class Builder {
        private int idColumns;
        private int titleColumns;
        private int indent;

        /**
         * @param columns the fixed width of the id cell, or 0 for its natural width
         * @return this builder
         */
        public Builder idColumns(int columns) {
            this.idColumns = Math.max(0, columns);
            return this;
        }

        /**
         * @param columns the fixed width of the title cell, or 0 for its natural width
         * @return this builder
         */
        public Builder titleColumns(int columns) {
            this.titleColumns = Math.max(0, columns);
            return this;
        }

        /**
         * @param columns the leading indent in cells
         * @return this builder
         */
        public Builder indent(int columns) {
            this.indent = Math.max(0, columns);
            return this;
        }

        private final List<Cell> cells = new ArrayList<>(5);
        private @Nullable List<Kind> order;
        private int factsReserve;
        private int factsAsciiExtra;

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
         * @param text    the word of the state
         * @param role    the role the state is drawn with, or {@code null}
         * @param columns the width of the state column, that of the longest word of the list
         * @return this builder
         */
        public Builder state(String text, Style.@Nullable Role role, int columns) {
            cells.add(new Cell(Kind.STATE, List.of(segment(text, role)), columns));
            return this;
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
         * @param text the need row's number
         * @return this builder
         */
        public Builder number(@Nullable String text) {
            return cell(Kind.NUMBER, text, Style.Role.PLACE);
        }

        /**
         * @param text the need row's decision or waiver id
         * @return this builder
         */
        public Builder idField(@Nullable String text) {
            return cell(Kind.ID_FIELD, text, Style.Role.PLACE);
        }

        /**
         * @param text the need row's scope word
         * @return this builder
         */
        public Builder scope(@Nullable String text) {
            return cell(Kind.SCOPE, text, null);
        }

        /**
         * @param text the need row's age
         * @return this builder
         */
        public Builder age(@Nullable String text) {
            return cell(Kind.AGE, text, Style.Role.MUTED);
        }

        /**
         * @param text the command that runs the row's act, never cut
         * @return this builder
         */
        public Builder command(@Nullable String text) {
            return cell(Kind.COMMAND, text, Style.Role.PLACE);
        }

        /**
         * Makes the row one of a plan's route, whose time stands at the right end and is never cut.
         *
         * @param text the time, or an empty text for a row that has none
         * @return this builder
         */
        public Builder time(String text) {
            cells.add(new Cell(Kind.TIME, List.of(segment(TuiLayout.sanitizeCell(text), null))));
            return this;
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
         * Sets the facts and keeps the first of them whole at every width, the cut behind it included.
         *
         * @param lead  the fact that is never cut, or an empty text to reserve nothing
         * @param facts all facts of the row, the lead first
         * @return this builder
         */
        public Builder factsLedBy(String lead, String facts) {
            int width = TuiLayout.displayWidth(lead);
            boolean alone = lead.isEmpty() || lead.equals(facts);
            factsAsciiExtra = Math.max(0, TuiLayout.displayWidth(Glyphs.ascii(lead)) - width);
            return facts(facts).factsReserve(alone ? width : width + ASCII_SUFFIX.length());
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
            return kind.width() > 0;
        }

        private static TuiSegment segment(String text, Style.@Nullable Role role) {
            return role == null ? TuiSegment.plain(text) : TuiSegment.styled(text, role);
        }

        /**
         * @return the row
         */
        public RowLayout build() {
            return new RowLayout(cells, order == null ? DEFAULT_ORDER : order, factsReserve, factsAsciiExtra,
                                idColumns, titleColumns, indent);
        }
    }
}
