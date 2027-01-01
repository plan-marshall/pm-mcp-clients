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
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.jline.utils.AttributedString;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;
import org.jline.utils.WCWidth;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.OutputSafety;

/**
 * Draws a {@link TuiScreen} as terminal lines: a header with the brand, the breadcrumb and the
 * connection badge, a scrollable body with the selected row marked {@code ›} and inverted, the
 * status row above the footer, the {@code n more above} and {@code n more below} indicators (or
 * their arrow forms below the width that fits the words), the {@code /} filter bar, the {@code ?}
 * help and details overlay, and a footer generated from {@link TuiKeyRegistry}.
 *
 * <p>Every text that comes from the runtime passes through {@link OutputSafety} before it is
 * drawn, and every cell is truncated to the terminal's column width without splitting a surrogate
 * pair or a wide glyph. The renderer knows nothing about terminals, keys, or the runtime; it turns
 * a screen description into lines, which is what makes it testable without a terminal.
 */
public final class TuiLayout {

    /** Below this width the view does not open; the caller prints the tree instead. */
    public static final int MIN_COLUMNS = 60;

    /** The full-screen views, each with the narrowest width its layout needs. */
    public enum View {
        /** The overview of what needs the operator and what runs ({@code plans}). */
        OVERVIEW,
        /** One plan's process view ({@code plan <id>}). */
        PLAN,
        /** The projects explorer ({@code projects}). */
        PROJECTS,
        /** The unread reports level. */
        REPORTS,
        /** One epic's view ({@code epic <id>}). */
        EPIC,
        /** The system view ({@code system}). */
        SYSTEM
    }

    /** The fixed width of a report row's id column, shared with {@code ReportsLevel}. */
    public static final int REPORT_ID_COLUMNS = 24;

    /** The fixed width of a report row's subject column, shared with {@code ReportsLevel}. */
    public static final int REPORT_SUBJECT_COLUMNS = 44;

    /** The selection marker in front of every row, in cells. */
    private static final int MARKER_COLUMNS = 2;

    /**
     * @param view the full-screen view
     * @return the narrowest width, in cells, the view's layout needs: the fixed columns the view
     *         draws (a report row's id and subject columns, the system view's label, sub-label and
     *         state cells, the overview's need, state and minimum title cells), never less than
     *         {@link #MIN_COLUMNS} and not one constant per enum
     */
    public static int needed(View view) {
        Objects.requireNonNull(view, "view");
        var fixed = switch (view) {
            case REPORTS -> REPORT_ID_COLUMNS + REPORT_SUBJECT_COLUMNS + MARKER_COLUMNS;
            case SYSTEM -> RowLayout.LABEL_COLUMNS + RowLayout.SUB_LABEL_COLUMNS + RowLayout.STATE_COLUMNS
                                + 2 + MARKER_COLUMNS;
            case OVERVIEW -> RowLayout.NEED_COLUMNS + RowLayout.STATE_COLUMNS
                                + RowLayout.COMPACT_TITLE_MIN_COLUMNS + 2 + MARKER_COLUMNS;
            case PLAN, EPIC -> RowLayout.STATE_COLUMNS + RowLayout.COMPACT_TITLE_MIN_COLUMNS + 1 + MARKER_COLUMNS;
            case PROJECTS -> RowLayout.COMPACT_TITLE_MIN_COLUMNS + 1 + MARKER_COLUMNS;
        };
        return Math.max(MIN_COLUMNS, fixed);
    }

    /** Below this height the view does not open; the caller prints the tree instead. */
    public static final int MIN_ROWS = 20;

    /** From this width the details line of a row is drawn below it. */
    public static final int DETAIL_COLUMNS = 100;

    /** Below this width only the row line is drawn. */
    public static final int COMPACT_COLUMNS = 80;

    /**
     * @param rows the terminal's height in lines
     * @return the number of lines the body shows, which is what a screen page moves by
     */
    public static int pageRows(int rows) {
        return pageRows(rows, null);
    }

    /**
     * @param rows   the terminal's height in lines
     * @param banner the banner line drawn below the header, or {@code null}
     * @return the number of lines the body shows, which is what a screen page moves by
     */
    public static int pageRows(int rows, @Nullable String banner) {
        var height = Math.max(MIN_HEIGHT, rows);
        var bannerLine = banner != null && !banner.isBlank() && height > MIN_HEIGHT ? 1 : 0;
        return Math.max(1, height - HEADER_LINES - FOOTER_LINES - bannerLine);
    }

    /**
     * @param rows   the terminal's height in lines
     * @param banner the banner line drawn below the header, or {@code null}
     * @param head   the lines that stand above the rows, or {@code null}
     * @return the number of lines the rows have, which is what a screen page moves by
     */
    public static int pageRows(int rows, @Nullable String banner, @Nullable TuiHead head) {
        int headLines = head == null ? 0 : head.lines().size() + 1;
        return Math.max(1, pageRows(rows, banner) - headLines);
    }

    private static final int HEADER_LINES = 2;
    private static final int FOOTER_LINES = 2;
    private static final int MIN_HEIGHT = HEADER_LINES + FOOTER_LINES;
    private static final String CURSOR = Glyphs.SELECTION + " ";
    private static final String INDENT = "  ";
    private static final String MENU_INDENT = "      ";
    private static final String DETAIL_INDENT = "    ";
    private static final String RULE = Glyphs.RULE;
    private static final String RULE_START = Glyphs.BOX_TOP_LEFT;
    private static final String RULE_END = Glyphs.BOX_TOP_RIGHT;
    private static final String CELL_START = Glyphs.BOX_VERTICAL;
    private static final String CELL_END = Glyphs.BOX_VERTICAL;
    private static final String CELL_BOTTOM_START = Glyphs.BOX_BOTTOM_LEFT;
    /** How far a wrapped line of the help overlay is indented under the group's keys. */
    private static final int CONTINUATION_INDENT = 4;
    private static final String HELP_CELL_GAP = "   ";
    private static final String CELL_BOTTOM_END = Glyphs.BOX_BOTTOM_RIGHT;
    private static final String RECONNECTING = Glyphs.CROSS + " ";
    private static final String BREADCRUMB_CUT = Glyphs.ELLIPSIS + " " + Glyphs.CHEVRON + " ";

    private final String locale;
    private final boolean ascii;
    private final Style style;

    /**
     * @param locale the interface locale
     */
    public TuiLayout(String locale) {
        this(locale, false, Style.enabled());
    }

    /**
     * @param locale the interface locale
     * @param ascii  whether the locale is not UTF-8, so the screen is rendered through the ASCII table
     */
    public TuiLayout(String locale, boolean ascii) {
        this(locale, ascii, Style.enabled());
    }

    /**
     * @param locale the interface locale
     * @param ascii  whether the locale is not UTF-8, so the screen is rendered through the ASCII table
     * @param style  the colour roles and weights the terminal and its environment allow
     */
    public TuiLayout(String locale, boolean ascii, Style style) {
        this.locale = MessageCatalogue.normalizeLocale(locale);
        this.ascii = ascii;
        this.style = style;
    }

    /**
     * @param value a text of the screen
     * @return the text rendered through the ASCII table when the locale is not UTF-8, else unchanged
     */
    String text(String value) {
        return ascii ? Glyphs.ascii(value) : value;
    }

    /**
     * @return whether the screen may carry hyperlinks: one rule decides the attributes and the OSC
     *         sequences ({@link TerminalCapability}), and a locale without UTF-8 gets the plain word
     */
    boolean linksEnabled() {
        return !ascii && style.attributesEnabled();
    }

    /**
     * @return the colour roles and weights the screen uses
     */
    Style style() {
        return style;
    }

    /**
     * @param screen  what to draw
     * @param columns the terminal's width in columns
     * @param rows    the terminal's height in lines
     * @return exactly {@code rows} lines (never fewer than four)
     */
    public List<AttributedString> render(TuiScreen screen, int columns, int rows) {
        return frame(screen, columns, rows).lines();
    }

    /**
     * A drawn screen and the words of it that are links.
     *
     * @param lines the lines
     * @param links where the links stand
     */
    record Frame(List<AttributedString> lines, List<PlacedLink> links) {
    }

    /**
     * A link where it stands on the screen.
     *
     * @param line   the line, counted from 0
     * @param column the column, counted from 0
     * @param text   the word in the attributes it is drawn with
     * @param url    the web address
     */
    record PlacedLink(int line, int column, AttributedString text, String url) {
    }

    /**
     * @param screen  what to draw
     * @param columns the terminal's width in columns
     * @param rows    the terminal's height in lines
     * @return exactly {@code rows} lines (never fewer than four) and the links in them
     */
    Frame frame(TuiScreen screen, int columns, int rows) {
        // The last cell of a line stays empty: a terminal that wraps at the last column would
        // otherwise move the cursor to the next line and tear the layout.
        int width = Math.max(1, columns - 1);
        int height = Math.max(MIN_HEIGHT, rows);
        var drawn = new ArrayList<BodyLine>(height);
        drawn.add(new BodyLine(header(screen, width), -1));
        drawn.add(new BodyLine(rule(width), -1));
        int bodyHeight = height - HEADER_LINES - FOOTER_LINES;
        var banner = screen.banner();
        if (banner != null && !banner.isBlank() && height > MIN_HEIGHT) {
            drawn.add(new BodyLine(new AttributedString(padLine(INDENT + text(banner), width)), -1));
            bodyHeight--;
        }
        var status = screen.status();
        boolean drawStatus = status != null && !status.isBlank() && bodyHeight > 1;
        if (drawStatus) {
            bodyHeight--;
        }
        drawn.addAll(body(screen, width, columns, bodyHeight));
        if (drawStatus) {
            drawn.add(new BodyLine(new AttributedString(padLine(INDENT + text(status), width)), -1));
        }
        drawn.add(new BodyLine(rule(width), -1));
        drawn.add(new BodyLine(footer(screen, width), -1));
        return new Frame(drawn.stream().map(line -> line.text).toList(), links(drawn));
    }

    private static List<PlacedLink> links(List<BodyLine> drawn) {
        var links = new ArrayList<PlacedLink>();
        for (int index = 0; index < drawn.size(); index++) {
            var link = drawn.get(index).link;
            if (link != null) {
                var line = drawn.get(index).text;
                int start = wordStart(line.toString(), link.label());
                if (start >= 0) {
                    links.add(new PlacedLink(index, displayWidth(line.toString().substring(0, start)),
                                        line.subSequence(start, start + link.label().length()), link.url()));
                }
            }
        }
        return links;
    }

    /** The last place the whole word stands: {@code #41} is not found in {@code #412}, nor in a cut line. */
    private static int wordStart(String line, String word) {
        int start = line.lastIndexOf(word);
        while (start >= 0) {
            int end = start + word.length();
            // Behind the sign of a cut text the word may have gone on.
            boolean whole = !line.startsWith(Glyphs.ELLIPSIS, end) && !line.startsWith("...", end);
            if (whole && (end >= line.length() || !Character.isLetterOrDigit(line.charAt(end)))) {
                return start;
            }
            start = start == 0 ? -1 : line.lastIndexOf(word, start - 1);
        }
        return -1;
    }

    /**
     * @param text       the raw text
     * @param maxColumns the columns the text may use
     * @return the sanitized text, cut at a code-point boundary with a trailing {@code …}
     */
    public static String truncate(String text, int maxColumns) {
        return truncate(text, maxColumns, Glyphs.ELLIPSIS);
    }

    /**
     * Shortens a path in its folders, so that the file's name stays readable.
     *
     * @param path       the path
     * @param maxColumns the columns it may take
     * @return the path, or its beginning, {@code …} and the file's name; a name that alone is too
     *         wide is cut at its end
     */
    public static String truncatePath(String path, int maxColumns) {
        var safe = sanitizeCell(path);
        int slash = safe.lastIndexOf('/');
        if (slash < 0 || displayWidth(safe) <= maxColumns) {
            return truncate(safe, maxColumns);
        }
        var name = safe.substring(slash);
        int folders = maxColumns - displayWidth(name);
        return folders < 1 ? truncate(name.substring(1), maxColumns)
                            : truncate(safe.substring(0, slash), folders) + name;
    }

    /**
     * @param text       the raw text
     * @param maxColumns the columns the text may use
     * @param suffix     the suffix that marks the cut, in the table of the current locale
     * @return the sanitized text, cut at a code-point boundary with the suffix
     */
    static String truncate(String text, int maxColumns, String suffix) {
        var safe = sanitizeCell(text);
        if (maxColumns <= 0) {
            return "";
        }
        if (displayWidth(safe) <= maxColumns) {
            return safe;
        }
        int budget = maxColumns - displayWidth(suffix);
        if (budget <= 0) {
            return displayWidth(suffix) <= maxColumns ? suffix : "";
        }
        var sb = new StringBuilder();
        int used = 0;
        int index = 0;
        while (index < safe.length()) {
            int codePoint = safe.codePointAt(index);
            int cellWidth = Math.max(0, WCWidth.wcwidth(codePoint));
            if (used + cellWidth > budget) {
                break;
            }
            sb.appendCodePoint(codePoint);
            used += cellWidth;
            index += Character.charCount(codePoint);
        }
        return sb.append(suffix).toString();
    }

    /**
     * @param text the raw text of a cell
     * @return the text without control sequences or line breaks
     */
    public static String sanitizeCell(String text) {
        return OutputSafety.stripControlSequences(text).replace('\n', ' ').replace('\t', ' ');
    }

    /**
     * @param text the text
     * @return the number of terminal columns the text occupies
     */
    public static int displayWidth(String text) {
        int width = 0;
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            width += Math.max(0, WCWidth.wcwidth(codePoint));
            index += Character.charCount(codePoint);
        }
        return width;
    }

    /**
     * @param text    the text
     * @param columns the target width
     * @return the text padded with spaces to exactly {@code columns} display columns
     */
    public static String pad(String text, int columns) {
        var safe = truncate(text, columns);
        int padding = columns - displayWidth(safe);
        return padding <= 0 ? safe : safe + " ".repeat(padding);
    }

    /**
     * @param value   the text of the current table
     * @param columns the columns the line may use
     * @return the value cut with the current locale's cut suffix
     */
    private String fitLine(String value, int columns) {
        return truncate(value, columns, ascii ? "..." : Glyphs.ELLIPSIS);
    }

    /**
     * @param value   the text of the current table
     * @param columns the columns the line may use
     * @return the value padded to exactly {@code columns}, cut with the current locale's suffix
     */
    private String padLine(String value, int columns) {
        var safe = fitLine(value, columns);
        int padding = columns - displayWidth(safe);
        return padding <= 0 ? safe : safe + " ".repeat(padding);
    }

    private record HeaderRun(String text, Style.@Nullable Role role, int glyphEnd) {
    }

    private AttributedString header(TuiScreen screen, int width) {
        var brand = text(MessageCatalogue.format(locale, "operator.overview.brand", Map.of())) + "  ";
        var rawPlace = screen.breadcrumb();
        var place = text(rawPlace);
        var right = headerRight(screen, brand, place, width);
        var rightWidth = rightWidth(right);
        var gap = right.isEmpty() ? 0 : 3;
        var room = Math.max(0, width - rightWidth - gap);
        var prefix = displayWidth(brand) + 1 <= room ? brand : "";
        var placeRoom = Math.max(0, room - displayWidth(prefix));
        var left = prefix + fitBreadcrumb(rawPlace, placeRoom);
        if (displayWidth(left) > room) {
            left = fitLine(left, room);
        }
        var builder = new AttributedStringBuilder();
        appendStyled(builder, left, Style.Role.PLACE, false, 0);
        int used = appendHeaderRight(builder, right, width, displayWidth(left));
        if (used < width) {
            appendStyled(builder, " ".repeat(width - used), null, false, 0);
        }
        return builder.toAttributedString();
    }

    private List<HeaderRun> headerRight(TuiScreen screen, String brand, String place, int width) {
        var right = rawHeaderRight(screen);
        if (right.isEmpty()) {
            return right;
        }
        // The counts are shown only when the place and three spaces still fit beside them; the
        // place wins, and the right side steps aside before the place is cut further.
        if (screen.connected()
                            && displayWidth(brand) + displayWidth(place) + 3 + rightWidth(right) > width) {
            return List.of();
        }
        return rightWidth(right) >= width ? List.of() : right;
    }

    private List<HeaderRun> rawHeaderRight(TuiScreen screen) {
        if (screen.connected()) {
            return countRuns(screen);
        }
        var reconnect = text(MessageCatalogue.format(locale, "operator.frame.reconnecting", Map.of()));
        return reconnect.isEmpty() ? List.of()
                            : List.of(new HeaderRun(reconnect, Style.Role.DANGER, displayWidth(RECONNECTING)));
    }

    private int appendHeaderRight(AttributedStringBuilder builder, List<HeaderRun> right, int width, int used) {
        if (right.isEmpty()) {
            return used;
        }
        var rightWidth = rightWidth(right);
        var spaces = Math.max(1, width - used - rightWidth);
        appendStyled(builder, " ".repeat(spaces), null, false, 0);
        for (var run : right) {
            appendStyled(builder, run.text(), run.role(), false, run.glyphEnd());
        }
        return used + spaces + rightWidth;
    }

    private static int rightWidth(List<HeaderRun> runs) {
        return runs.stream().mapToInt(run -> displayWidth(run.text())).sum();
    }

    private List<HeaderRun> countRuns(TuiScreen screen) {
        var runs = new ArrayList<HeaderRun>();
        appendCount(runs, screen.needsCount(), Glyphs.NEEDS, Style.Role.ATTENTION);
        appendCount(runs, screen.runsCount(), Glyphs.RUNNING, Style.Role.RUNNING);
        appendCount(runs, screen.pausedCount(), Glyphs.PAUSED, Style.Role.ATTENTION);
        return runs;
    }

    private void appendCount(List<HeaderRun> runs, int count, String glyph, Style.Role role) {
        if (count <= 0) {
            return;
        }
        if (!runs.isEmpty()) {
            runs.add(new HeaderRun(" ", null, 0));
        }
        var glyphText = text(glyph);
        runs.add(new HeaderRun(glyphText + count, role, displayWidth(glyphText)));
    }

    /**
     * Cuts the place from the left by whole segments, so the most specific part stays shown. When
     * only one segment fits, it is cut at its end.
     *
     * @param place the full place
     * @param room  the columns it may use
     * @return the place that fits, with {@code … › } before a shortened breadcrumb
     */
    private String fitBreadcrumb(String rawPlace, int room) {
        if (room <= 0) {
            return "";
        }
        var place = text(rawPlace);
        if (displayWidth(place) <= room) {
            return place;
        }
        var separator = "\\s*(?:" + Pattern.quote(Glyphs.CHEVRON) + "|" + Pattern.quote(Glyphs.DOT) + ")\\s*";
        var rawSegments = List.of(rawPlace.strip().split(separator));
        if (rawSegments.size() <= 1) {
            return fitLine(place, room);
        }
        var segments = new ArrayList<String>(rawSegments.size());
        for (var segment : rawSegments) {
            segments.add(text(segment));
        }
        var cut = text(BREADCRUMB_CUT);
        var kept = new ArrayList<String>();
        var chevron = " " + text(Glyphs.CHEVRON) + " ";
        for (int index = segments.size() - 1; index >= 0; index--) {
            var candidate = new ArrayList<String>();
            candidate.add(segments.get(index));
            candidate.addAll(kept);
            var joined = String.join(chevron, candidate);
            if (displayWidth(cut + joined) <= room) {
                kept = candidate;
            } else if (kept.isEmpty()) {
                return fitLine(cut + segments.get(index), room);
            } else {
                break;
            }
        }
        return cut + String.join(chevron, kept);
    }

    private AttributedString rule(int width) {
        var text = text(RULE.repeat(Math.max(0, width)));
        if (!style.attributesEnabled()) {
            return new AttributedString(text);
        }
        return new AttributedStringBuilder().style(AttributedStyle.DEFAULT.faint()).append(text)
                            .toAttributedString();
    }

    private AttributedString footer(TuiScreen screen, int width) {
        // Padded like every other row: a shorter footer must not leave the tail of a longer one on
        // the cells the terminal already holds.
        return new AttributedString(padLine(footerText(screen, width), width));
    }

    /**
     * @param screen the screen
     * @param width  the columns the footer may use
     * @return the footer's text: the overlay's own, the menu's, the level's, or the registry's
     */
    private String footerText(TuiScreen screen, int width) {
        if (screen.help()) {
            return text(TuiKeyRegistry.helpFooter(locale));
        }
        if (screen.menu() != null) {
            return text(MessageCatalogue.format(locale, "operator.actions.menu.footer", Map.of()));
        }
        if (screen.filterEditing()) {
            return text(MessageCatalogue.format(locale, "operator.overview.filter.footer", Map.of()));
        }
        if (screen.footerText() != null) {
            var cells = List.of(screen.footerText().split(TuiKeyRegistry.SEPARATOR));
            var converted = ascii ? cells.stream().map(Glyphs::ascii).toList() : cells;
            return TuiKeyRegistry.fit(converted, width, locale);
        }
        if (screen.rows().stream().noneMatch(TuiRow::selectable)) {
            return TuiKeyRegistry.footer(screen.kind(), locale, screen.reportsCount(), width, ascii,
                                TuiKeyRegistry.needingARow(screen.kind()));
        }
        return TuiKeyRegistry.footer(screen.kind(), locale, screen.reportsCount(), width, ascii);
    }

    private List<BodyLine> body(TuiScreen screen, int width, int columns, int height) {
        if (screen.help()) {
            return helpBox(screen, width, height).stream().map(line -> new BodyLine(line, -1)).toList();
        }
        var pinned = pinnedLines(screen, width);
        if (pinned.size() >= height) {
            return pinned.subList(0, height);
        }
        var lines = new ArrayList<BodyLine>(height);
        lines.addAll(pinned);
        lines.addAll(viewport(rowLines(screen, width, columns), screen, width, height - pinned.size()));
        return lines;
    }

    private List<BodyLine> pinnedLines(TuiScreen screen, int width) {
        var lines = new ArrayList<BodyLine>();
        if (screen.head() != null) {
            for (var line : screen.head().lines()) {
                lines.add(new BodyLine(headLine(line, width), -1, line.link()));
            }
            lines.add(new BodyLine(rule(width), -1));
        }
        if (screen.filterEditing() || !screen.filter().isEmpty()) {
            var field = "/ " + sanitizeCell(screen.filter()) + (screen.filterEditing() ? Glyphs.TEXT_CURSOR : "");
            lines.add(new BodyLine(new AttributedString(padLine(text(field), width)), -1));
            if (!screen.filter().isEmpty() && screen.rows().isEmpty()) {
                var filter = sanitizeCell(screen.filter());
                var noMatch = MessageCatalogue.format(locale, "operator.overview.filter.no_match",
                                    Map.of("filter", filter));
                var clearHint = MessageCatalogue.format(locale, "operator.overview.filter.clear_hint", Map.of());
                lines.add(new BodyLine(new AttributedString(padLine(text(noMatch), width)), -1));
                lines.add(new BodyLine(new AttributedString(padLine(text(clearHint), width)), -1));
            }
        }
        var menu = screen.menu();
        if (menu != null && screen.kind() == TuiLevel.Kind.PLAN) {
            appendMenu(lines, menu, width, -1);
            lines.add(new BodyLine(new AttributedString(padLine("", width)), -1));
        }
        return lines;
    }

    private AttributedString headLine(TuiHead.Line line, int width) {
        var right = text(sanitizeCell(line.right()));
        int rightColumns = right.isEmpty() ? 0 : displayWidth(right) + 2;
        int room = Math.max(0, width - rightColumns);
        var runs = new ArrayList<Run>();
        runs.add(new Run(INDENT, null, 0));
        for (var segment : line.segments()) {
            var piece = RowLayout.textPiece(segment.text(), segment.role());
            if (ascii) {
                piece = RowLayout.asciiPiece(piece);
            }
            runs.add(new Run(piece.text(), piece.role(), piece.glyphEnd()));
        }
        var fitted = new ArrayList<>(fitRuns(runs, room));
        if (!right.isEmpty()) {
            int used = fitted.stream().mapToInt(run -> displayWidth(run.text())).sum();
            fitted.add(new Run(" ".repeat(Math.max(0, width - displayWidth(right) - used)), null, 0));
            fitted.add(new Run(right, Style.Role.PLACE, 0));
        }
        return styledLine(fitted, width, false);
    }

    private static final class BodyLine {
        private final AttributedString text;
        private final int rowIndex;
        private final @Nullable TuiLink link;

        private BodyLine(AttributedString text, int rowIndex) {
            this(text, rowIndex, null);
        }

        private BodyLine(AttributedString text, int rowIndex, @Nullable TuiLink link) {
            this.text = text;
            this.rowIndex = rowIndex;
            this.link = link;
        }
    }

    /**
     * The help overlay: a box over the view that names the level's keys, grouped, and the selected
     * row with its details. It is a page of its own, so it takes the body's lines instead of
     * scrolling: the groups come first (wrapped, so no key is cut), the row's details after them,
     * and a body too short for all of it drops from the end rather than cutting the box.
     *
     * @param screen the screen, with its help flag set
     * @param width  the line width
     * @param height the body's lines
     * @return exactly {@code height} lines
     */
    private List<AttributedString> helpBox(TuiScreen screen, int width, int height) {
        var blank = new AttributedString(" ".repeat(Math.max(0, width)));
        var lines = new ArrayList<AttributedString>(height);
        if (height < 3) {
            while (lines.size() < height) {
                lines.add(blank);
            }
            return List.copyOf(lines);
        }
        var content = new ArrayList<String>();
        var interior = Math.max(1, width - 4);
        for (var group : TuiKeyRegistry.helpGroups(screen.kind(), locale, ascii)) {
            content.addAll(wrap(text(group), interior));
        }
        var details = rowDetails(screen).stream()
                            .map(this::text)
                            .flatMap(detail -> wrap(detail, interior).stream())
                            .toList();
        var room = height - 2;
        if (!details.isEmpty() && room > content.size() + 1) {
            content.add("");
            content.addAll(details);
        } else if (!details.isEmpty() && room > content.size()) {
            content.addAll(details);
        }
        if (content.size() > room) {
            content = new ArrayList<>(content.subList(0, room));
        }
        lines.add(new AttributedString(padLine(text(boxTop(width)), width)));
        for (var contentLine : content) {
            lines.add(new AttributedString(padLine(text(boxMiddle(contentLine, width)), width)));
        }
        while (lines.size() < height - 1) {
            lines.add(new AttributedString(padLine(text(boxMiddle("", width)), width)));
        }
        lines.add(new AttributedString(padLine(text(boxBottom(width)), width)));
        return List.copyOf(lines);
    }

    /**
     * Wraps one line of the help overlay onto the interior's width at a space, so that a narrow
     * terminal still names every key of a group instead of cutting the line with an ellipsis. A
     * continuation line is indented under the group's keys.
     *
     * @param text    the line
     * @param width   the interior's columns
     * @return the line as one or more lines
     */
    private static List<String> wrap(String text, int width) {
        var lines = new ArrayList<String>();
        if (width <= CONTINUATION_INDENT + 8) {
            // Too narrow to wrap meaningfully: the caller's truncation shows what fits.
            return List.of(text);
        }
        var rest = text;
        while (displayWidth(rest) > width) {
            // The cut lies within the line: the prefix that fits ends at or before its end, and
            // the last space before that prefix's end lies before it.
            int end = endIndexForWidth(rest, width);
            int cell = rest.lastIndexOf(HELP_CELL_GAP, end);
            int space = rest.lastIndexOf(' ', Math.max(0, end - 1));
            // Between two cells where one ends in the line's second half, so that a key keeps its word.
            int cut = cutIndex(cell, space, end, width);
            var head = rest.substring(0, cut).stripTrailing();
            if (head.isEmpty()) {
                // Only blanks or the continuation's indent fit before the next word: keep the rest
                // as one line, which the caller's truncation cuts.
                break;
            }
            lines.add(head);
            rest = " ".repeat(CONTINUATION_INDENT) + rest.substring(cut).stripLeading();
        }
        lines.add(rest);
        return List.copyOf(lines);
    }

    private static int cutIndex(int cell, int space, int end, int width) {
        if (cell > width / 2) {
            return cell;
        }
        return space > 0 ? space : end;
    }

    /**
     * @param text  the text
     * @param width the columns
     * @return the index after the longest prefix that fits into {@code width} columns
     */
    private static int endIndexForWidth(String text, int width) {
        int used = 0;
        int index = 0;
        int end = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            int cells = Math.max(0, WCWidth.wcwidth(codePoint));
            if (used + cells > width) {
                break;
            }
            used += cells;
            index += Character.charCount(codePoint);
            end = index;
        }
        return end;
    }

    /**
     * @param screen the screen
     * @return the selected row's line and details, or an empty list when nothing is selected
     */
    private static List<String> rowDetails(TuiScreen screen) {
        var selected = screen.selected();
        if (selected == null) {
            return List.of();
        }
        var details = new ArrayList<String>();
        details.add(selected.line());
        if (selected.details() != null) {
            for (var detail : selected.details().split("\n", -1)) {
                details.add("  " + detail);
            }
        }
        return List.copyOf(details);
    }

    /**
     * @param width the line width
     * @return the top border of the help overlay, with its title
     */
    private String boxTop(int width) {
        var head = " " + TuiKeyRegistry.helpTitle(locale) + " ";
        var room = width - displayWidth(head) - 2;
        if (room < 0) {
            return RULE.repeat(Math.max(0, width));
        }
        return RULE_START + head + RULE.repeat(room) + RULE_END;
    }

    /**
     * @param content the cell's text
     * @param width   the line width
     * @return one line of the help overlay's interior, exactly {@code width} columns wide
     */
    private String boxMiddle(String content, int width) {
        return CELL_START + " " + padLine(content, Math.max(0, width - 4)) + " " + CELL_END;
    }

    /**
     * @param width the line width
     * @return the bottom border of the help overlay
     */
    private static String boxBottom(int width) {
        return CELL_BOTTOM_START + RULE.repeat(Math.max(0, width - 2)) + CELL_BOTTOM_END;
    }

    private List<BodyLine> rowLines(TuiScreen screen, int width, int columns) {
        var lines = new ArrayList<BodyLine>();
        var rows = screen.rows();
        var menu = screen.menu();
        int menuAfter = menuAfter(menu, rows, screen.selectedIndex());
        var menuAtHeader = menu != null && screen.kind() == TuiLevel.Kind.PLAN;
        for (int index = 0; index < rows.size(); index++) {
            var row = rows.get(index);
            boolean selected = index == screen.selectedIndex();
            var grid = columns >= DETAIL_COLUMNS
                                || (screen.kind() == TuiLevel.Kind.SYSTEM && columns >= COMPACT_COLUMNS);
            for (var line : messageLines(row, width)) {
                lines.add(new BodyLine(rowLine(selected, line, width, grid), index, row.link()));
            }
            if (columns >= detailsFromColumns(screen.kind()) && row.details() != null && !row.details().isBlank()) {
                for (var detail : row.details().split("\n", -1)) {
                    lines.add(new BodyLine(roleLine(text(DETAIL_INDENT + detail), width, Style.Role.MUTED), index, row.link()));
                }
            }
            if (!menuAtHeader && menu != null && index == menuAfter) {
                appendMenu(lines, menu, width, index);
            }
        }
        return lines;
    }

    /**
     * @param messages the message rows above the rows of a level
     * @param columns  the terminal width
     * @param ascii    whether the view is drawn with the ASCII glyphs
     * @return the lines the messages take, a long one more than one of them
     */
    public static int messageLineCount(List<TuiRow> messages, int columns, boolean ascii) {
        int room = columns - 1 - displayWidth(CURSOR);
        return messages.stream().mapToInt(row -> wrap(ascii ? Glyphs.ascii(row.line()) : row.line(), room).size()).sum();
    }

    /**
     * A message can be neither selected nor read in the help, so what does not fit its line goes on the
     * next one instead of being cut.
     *
     * @param row   the row
     * @param width the line width
     * @return the message as rows that fit, or the row itself when it is no long message
     */
    private List<TuiRow> messageLines(TuiRow row, int width) {
        int room = width - displayWidth(CURSOR);
        if (row.kind() != TuiRow.Kind.MESSAGE || displayWidth(text(row.line())) <= room) {
            return List.of(row);
        }
        // What stands before the message, as the sign of a warning, keeps its role on the first line.
        var message = row.segments().getLast();
        var before = row.segments().subList(0, row.segments().size() - 1);
        var lines = new ArrayList<TuiRow>();
        int start = before.stream().mapToInt(segment -> text(segment.text()).length()).sum();
        for (var part : wrap(text(row.line()), room)) {
            var segments = new ArrayList<TuiSegment>();
            if (lines.isEmpty() && part.length() >= start) {
                segments.addAll(before);
                segments.add(inRoleOf(message, part.substring(start)));
            } else {
                segments.add(inRoleOf(message, part));
            }
            lines.add(TuiRow.message(row.id(), segments));
        }
        return lines;
    }

    private static TuiSegment inRoleOf(TuiSegment segment, String text) {
        var role = segment.role();
        return role == null ? TuiSegment.plain(text) : TuiSegment.styled(text, role);
    }

    /**
     * The system view keeps its figures' details from 80 columns on
     * ({@code doc/design/terminal-client/25-system.adoc#full-screen}); every other level draws them
     * from {@link #DETAIL_COLUMNS}, where the second line has room beside a two-line row.
     *
     * @param kind the kind of level
     * @return the narrowest width at which the level's details are drawn
     */
    private static int detailsFromColumns(TuiLevel.Kind kind) {
        if (kind == TuiLevel.Kind.SYSTEM) {
            return COMPACT_COLUMNS;
        }
        // Why a plan was stopped has no other place in the list of ended work (CR2-054).
        return kind == TuiLevel.Kind.PLAN_ACTIVITY || kind == TuiLevel.Kind.ENDED ? MIN_COLUMNS : DETAIL_COLUMNS;
    }

    private static int menuAfter(@Nullable TuiMenu menu, List<TuiRow> rows, int selectedIndex) {
        if (menu == null) {
            return -1;
        }
        if (menu.subjectRowId() != null) {
            for (int index = 0; index < rows.size(); index++) {
                if (rows.get(index).id().equals(menu.subjectRowId())) {
                    return index;
                }
            }
        }
        return selectedIndex >= 0 && selectedIndex < rows.size() ? selectedIndex : rows.size() - 1;
    }

    private void appendMenu(List<BodyLine> lines, TuiMenu menu, int width, int rowIndex) {
        for (int index = 0; index < menu.entries().size(); index++) {
            var entry = menu.entries().get(index);
            var label = MENU_INDENT + entry.trigger() + "  " + entry.label();
            if (!entry.enabled() && entry.reason() != null) {
                label += MessageCatalogue.format(locale, "operator.actions.disabled_suffix",
                                    Map.of("reason", entry.reason()));
            }
            var rendered = text(label);
            if (index == menu.selectedIndex()) {
                lines.add(new BodyLine(new AttributedString(padLine(rendered, width),
                                    style.attributesEnabled() ? AttributedStyle.DEFAULT.inverse()
                                                        : AttributedStyle.DEFAULT), rowIndex));
            } else {
                lines.add(new BodyLine(new AttributedString(padLine(rendered, width)), rowIndex));
            }
        }
    }

    private static String cursor(boolean selected) {
        return selected ? CURSOR : INDENT;
    }

    /**
     * One run of a drawn line: its visible text, the role the style renders it with, and the
     * character index after a leading colour glyph that the line keeps when the ASCII table has
     * replaced it.
     *
     * @param text     the visible text, already sanitized and rendered through the ASCII table
     * @param role     the role, or {@code null}
     * @param glyphEnd the character index after a leading colour glyph, or 0
     */
    private record Run(String text, Style.@Nullable Role role, int glyphEnd) {
    }

    /**
     * Draws a row's first line: the selection marker, then the row's own segments — or, for a row
     * that follows the shared column grid, the cells {@link RowLayout} composes at the terminal's
     * width — each in its role, padded to the cell width on the visible text and cut at the right
     * edge with the locale's suffix. A selected row inverts every run — its segments, the marker and
     * the padding alike.
     *
     * @param selected whether the row is the selected one
     * @param row      the row
     * @param width    the columns of the line
     * @param grid     whether the grid applies
     * @return the drawn line
     */
    private AttributedString rowLine(boolean selected, TuiRow row, int width, boolean grid) {
        var runs = new ArrayList<Run>(row.segments().size() + 4);
        runs.add(new Run(text(cursor(selected)), selected ? Style.Role.RUNNING : null, 0));
        var layout = row.layout();
        if (layout != null) {
            for (var piece : layout.composePieces(Math.max(0, width - displayWidth(CURSOR)),
                                grid, ascii)) {
                runs.add(new Run(piece.text(), piece.role(), piece.glyphEnd()));
            }
        } else {
            var suffix = ascii ? "..." : Glyphs.ELLIPSIS;
            for (var segment : row.segments()) {
                var piece = RowLayout.textPiece(segment.text(), segment.role());
                if (ascii) {
                    piece = RowLayout.asciiPiece(piece);
                }
                // A cell of a column is cut and padded on the text as it is written out (CR2-334).
                runs.add(new Run(segment.fitted(piece.text(), suffix), piece.role(),
                                    segment.rightAligned() ? 0 : piece.glyphEnd()));
            }
        }
        return styledLine(runs, width, selected);
    }

    /**
     * @param value  the visible text
     * @param width  the columns of the line
     * @param role   the role the whole run is drawn with
     * @return the text padded to the cell width and drawn in {@code role}
     */
    private AttributedString roleLine(String value, int width, Style.Role role) {
        return styledLine(List.of(new Run(sanitizeCell(value), role, 0)), width, false);
    }

    /**
     * @param runs     the runs of the line
     * @param width    the columns of the line
     * @param selected whether a selection inverts the line
     * @return the padded line, each run in its own role
     */
    private AttributedString styledLine(List<Run> runs, int width, boolean selected) {
        var fitted = fitRuns(runs, width);
        var builder = new AttributedStringBuilder();
        int used = 0;
        for (var run : fitted) {
            appendStyled(builder, run.text(), run.role(), selected, run.glyphEnd());
            used += displayWidth(run.text());
        }
        if (used < width) {
            appendStyled(builder, " ".repeat(width - used), null, selected, 0);
        }
        return builder.toAttributedString();
    }

    /**
     * Appends one run in its role: a colour role paints the leading one- or two-cell glyph only and
     * leaves the text in the default foreground; the muted role draws no faint text; a selection is
     * plain reverse video and never takes a role colour. Off switches drop the attribute.
     *
     * @param builder  the line being built
     * @param value    the visible text
     * @param role     the role, or {@code null}
     * @param selected whether the line is the selected row
     * @param glyphEnd the character index after a leading colour glyph, or 0
     */
    private void appendStyled(AttributedStringBuilder builder, String value, Style.@Nullable Role role,
                        boolean selected, int glyphEnd) {
        if (value.isEmpty()) {
            return;
        }
        if (role != null && role.coloured() && !selected && style.colourEnabled() && glyphEnd > 0) {
            int end = Math.min(glyphEnd, value.length());
            builder.style(AttributedStyle.DEFAULT.foreground(colourOf(role)));
            builder.append(value.substring(0, end));
            builder.style(attributeStyle(null, false));
            builder.append(value.substring(end));
            return;
        }
        builder.style(attributeStyle(role, selected));
        builder.append(value);
    }

    /**
     * @param role     the role, or {@code null} for the terminal's default
     * @param selected whether the line is the selected row, which inverts it
     * @return the terminal attributes the role and the switch-off rules leave (no colour and no
     *         faint on text; the selection is reverse video only)
     */
    private AttributedStyle attributeStyle(Style.@Nullable Role role, boolean selected) {
        if (!style.attributesEnabled()) {
            return AttributedStyle.DEFAULT;
        }
        if (selected) {
            return AttributedStyle.DEFAULT.inverse();
        }
        if (role == null) {
            return AttributedStyle.DEFAULT;
        }
        return switch (role) {
            case PLACE -> AttributedStyle.DEFAULT.bold();
            case SELECTION -> AttributedStyle.DEFAULT.inverse();
            default -> AttributedStyle.DEFAULT;
        };
    }

    /**
     * Fits the runs into the cell width: the width is counted on the visible text, a run that would
     * pass the right edge is cut at its own code points, and the locale's suffix marks the cut. The
     * order of the runs is kept — a later run is only reached after the ones before it fit.
     *
     * @param runs  the runs of the line
     * @param width the columns the line may use
     * @return the runs that fit, with the suffix as their last one when something was cut
     */
    private List<Run> fitRuns(List<Run> runs, int width) {
        if (width <= 0) {
            return List.of();
        }
        var safe = new ArrayList<Run>(runs.size());
        int total = 0;
        for (var run : runs) {
            var value = sanitizeCell(run.text());
            safe.add(new Run(value, run.role(), carriedGlyphEnd(run, value)));
            total += displayWidth(value);
        }
        if (total <= width) {
            return safe;
        }
        var suffix = ascii ? "..." : Glyphs.ELLIPSIS;
        int budget = width - displayWidth(suffix);
        if (budget <= 0) {
            return displayWidth(suffix) <= width ? List.of(new Run(suffix, null, 0)) : List.of();
        }
        var fitted = new ArrayList<Run>(safe.size() + 1);
        int used = 0;
        for (var run : safe) {
            int room = budget - used;
            if (room < displayWidth(run.text())) {
                var head = headToWidth(run.text(), room);
                if (!head.isEmpty()) {
                    fitted.add(new Run(head, run.role(), carriedGlyphEnd(run, head)));
                }
                fitted.add(new Run(suffix, null, 0));
                return fitted;
            }
            fitted.add(run);
            used += displayWidth(run.text());
        }
        fitted.add(new Run(suffix, null, 0));
        return fitted;
    }

    private static int carriedGlyphEnd(Run original, String visible) {
        if (original.glyphEnd() <= 0 || visible.length() < original.glyphEnd()
                            || original.text().length() < original.glyphEnd()
                            || !visible.startsWith(original.text().substring(0, original.glyphEnd()))) {
            return 0;
        }
        return original.glyphEnd();
    }

    /**
     * @param text       the visible text
     * @param maxColumns the columns it may use
     * @return the longest prefix that fits, cut at a code-point boundary
     */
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

    /**
     * @param role a colour role
     * @return the ANSI colour index of the role on the sixteen-colour palette
     */
    private static int colourOf(Style.Role role) {
        return switch (role) {
            case ATTENTION -> 3;
            case RUNNING -> 6;
            case DONE -> 2;
            case DANGER -> 1;
            default -> 7;
        };
    }

    private List<BodyLine> viewport(List<BodyLine> lines, TuiScreen screen, int width, int height) {
        if (height <= 0) {
            return List.of();
        }
        int total = lines.size();
        if (total <= height) {
            return filledToHeight(lines, width, height);
        }
        int selected = Math.max(0, screen.selectedIndex());
        int offset = windowOffset(lines, selected, lastShownWith(screen.rows(), selected), height, total);

        var view = new ArrayList<BodyLine>(height);
        boolean indicators = height >= 3;
        int inner = indicators ? height - 2 : height;
        if (indicators) {
            int above = rowsAbove(lines, offset);
            view.add(new BodyLine(new AttributedString(padLine(text(above > 0
                                ? indicator("operator.overview.more_above", above, width) : ""), width)), -1));
        }
        for (int i = 0; i < inner; i++) {
            view.add(lines.get(offset + i));
        }
        if (indicators) {
            int below = rowsBelow(lines, offset + inner, total);
            view.add(new BodyLine(new AttributedString(padLine(text(below > 0
                                ? indicator("operator.overview.more_below", below, width) : ""), width)), -1));
        }
        return view;
    }

    /**
     * @param lines  the body's lines
     * @param width  the columns of a line
     * @param height the lines the body holds
     * @return the body filled with blank lines to exactly {@code height} lines
     */
    private static List<BodyLine> filledToHeight(List<BodyLine> lines, int width, int height) {
        var filled = new ArrayList<>(lines);
        var blank = new BodyLine(new AttributedString(" ".repeat(Math.max(0, width))), -1);
        while (filled.size() < height) {
            filled.add(blank);
        }
        return filled;
    }

    /**
     * @param rows     the rows
     * @param selected the index of the selected row
     * @return the index of the last row the window shows with the selection: the end of the list where only
     *         messages follow the selection, because no key selects those, else the selection itself
     */
    private static int lastShownWith(List<TuiRow> rows, int selected) {
        for (int index = selected + 1; index < rows.size(); index++) {
            if (rows.get(index).selectable()) {
                return selected;
            }
        }
        return Math.max(selected, rows.size() - 1);
    }

    /**
     * The first line of the window the body shows, the selection fitted into it.
     *
     * @param lines    the body's lines
     * @param selected the selected row
     * @param last     the index of the last row shown with it
     * @param height   the lines the body holds
     * @param total    the lines the body has
     * @return the index of the first line the window shows
     */
    private static int windowOffset(List<BodyLine> lines, int selected, int last, int height, int total) {
        int start = 0;
        for (int i = 0; i < total; i++) {
            if (lines.get(i).rowIndex == selected) {
                start = i;
                break;
            }
        }
        int end = start;
        for (int i = start; i < total && lines.get(i).rowIndex >= selected && lines.get(i).rowIndex <= last; i++) {
            end = i;
        }
        // The indicators take the first and the last line, so the selection is fitted into the
        // lines between them. A body of one or two lines has no room for an indicator.
        boolean indicators = height >= 3;
        int inner = indicators ? height - 2 : height;
        int offset = 0;
        if (end >= inner) {
            offset = end - inner + 1;
        }
        if (start < offset) {
            offset = start;
        }
        // More lines than the body holds: the window of inner lines always lies inside them.
        return Math.clamp(offset, 0, total - inner);
    }

    private String indicator(String key, int count, int width) {
        var words = text(MessageCatalogue.format(locale, key, Map.of("count", count)));
        if (displayWidth(words) <= width) {
            return words;
        }
        var arrowKey = key + "_arrow";
        return MessageCatalogue.hasKey(locale, arrowKey)
                            ? text(MessageCatalogue.format(locale, arrowKey, Map.of("count", count)))
                            : words;
    }

    private static int rowsAbove(List<BodyLine> lines, int offset) {
        return distinctRows(lines, 0, Math.min(offset, lines.size()));
    }

    private static int rowsBelow(List<BodyLine> lines, int from, int total) {
        return distinctRows(lines, Math.min(from, total), total);
    }

    private static int distinctRows(List<BodyLine> lines, int from, int to) {
        int rows = 0;
        int previous = Integer.MIN_VALUE;
        for (int i = from; i < to; i++) {
            int rowIndex = lines.get(i).rowIndex;
            if (rowIndex >= 0 && rowIndex != previous) {
                rows++;
            }
            previous = rowIndex;
        }
        return rows;
    }
}
