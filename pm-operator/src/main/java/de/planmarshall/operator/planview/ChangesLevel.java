/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.changes.PlanChangeFile;
import de.planmarshall.api.changes.PlanChangeHunk;
import de.planmarshall.api.changes.PlanChangeLineKind;
import de.planmarshall.api.changes.PlanChangedFile;
import de.planmarshall.api.changes.PlanChangesAnswer;
import de.planmarshall.api.changes.PlanChangesCaptured;
import de.planmarshall.api.changes.PlanChangesNotCaptured;
import de.planmarshall.api.changes.PlanChangesUnavailable;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.ChangeSize;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;

/**
 * The plan's changes as a level of the view: the list of the last capture, and a file's hunks
 * below the row that was opened ({@code doc/design/terminal-client/16-plan-view.adoc#changes},
 * {@code doc/design/shared/plan-view.adoc#changes}).
 *
 * <p>Nothing is computed here but the text: the head's figures are the plan's own size of change
 * ({@link ChangeSize}), never a sum over the rows, and every path and line was written by a worker
 * or comes from the project, so each is stripped of its control sequences before it becomes a row.
 */
public final class ChangesLevel {

    /** Prefix of the row id of one changed file. */
    public static final String FILE_PREFIX = "changes:file:";
    /** The row id of a refusal: the view says so instead of showing an empty list. */
    public static final String REFUSAL_ROW_ID = "changes:refusal";
    private static final String HUNK_PREFIX = "changes:hunk:";
    private static final String LINE_PREFIX = "changes:line:";
    private static final String TRUNCATED_ROW_ID = "changes:truncated";
    private static final String EMPTY_ROW_ID = "changes:none";
    private static final String HUNK_HEADER = "@@ -";
    private static final String HUNK_MARKER = " @@";
    private static final String RANGE = ",";
    private static final String REMOVED = Glyphs.MINUS;
    private static final String ADDED = "+";
    private static final String CONTEXT = " ";
    /** The marker of a printed removed line: an ASCII {@code -}, not the full-screen view's. */
    private static final String PIPED_REMOVED = "-";
    private static final String MARK_ADDED = "A";
    private static final String MARK_MODIFIED = "M";
    private static final String MARK_DELETED = "D";
    private static final String MARK_RENAMED = "R";
    private static final String MARK_BINARY = "B";
    private static final String ARROW = " " + Glyphs.ARROW_LEFT + " ";
    private static final String COLUMN_GAP = "  ";
    /** The cells of a line a row cannot use: the cursor before it and the last column. */
    private static final int ROW_MARGIN = 3;
    private static final int SHORT_HEAD = 7;
    /** The cells the sign of a cut text has more in the ASCII table. */
    private static final int ELLIPSIS_GROWS = 2;

    private final String planId;
    private final String path;
    private final boolean ascii;
    /**
     * The list the level holds. A capture replaces it on the live refresh's thread while a key's file
     * read was started against the older one, so {@link #showFile} must see the replacement: the
     * reference is atomic, and the read and the apply of a key's file read compare it by identity.
     */
    private final AtomicReference<PlanChangesAnswer> answer = new AtomicReference<>();
    private @Nullable ChangeSize size;
    private @Nullable String openPath;
    private @Nullable PlanChangeFile openFile;
    private @Nullable PlanChangedFile openRow;

    /**
     * @param planId the plan whose changes these are
     * @param path   the plan's path ({@link PlanPath})
     * @param answer the answer the runtime served
     * @param size   the size of change the plan carries, or {@code null} when it carries none
     * @param ascii  whether the screen writes the rows in the ASCII table, which takes more cells
     */
    public ChangesLevel(String planId, String path, PlanChangesAnswer answer, @Nullable ChangeSize size, boolean ascii) {
        this.planId = Objects.requireNonNull(planId, "planId");
        this.path = Objects.requireNonNull(path, "path");
        this.answer.set(Objects.requireNonNull(answer, "answer"));
        this.size = size;
        this.ascii = ascii;
    }

    /** @return the plan id */
    public String planId() {
        return planId;
    }

    /** @return the answer the runtime served */
    public PlanChangesAnswer answer() {
        return answer.get();
    }

    /** @return {@code true} while a file's hunks are shown */
    public boolean hasOpenFile() {
        return openFile != null;
    }

    /**
     * @param locale the interface locale
     * @return the path of the plan view, on to its changes
     */
    public String breadcrumb(String locale) {
        return path + PlanViewFormatting.PATH_SEPARATOR
                            + MessageCatalogue.format(locale, "operator.plan.keys.changes", Map.of());
    }

    /**
     * @param locale the interface locale
     * @return the line above the list: the commit it was captured at, and the plan's figures where it carries
     *         them; {@code null} where nothing was captured
     */
    public @Nullable String headLine(String locale) {
        if (!(answer.get() instanceof PlanChangesCaptured captured)) {
            return null;
        }
        var head = MessageCatalogue.format(locale, "operator.plan.changes.head",
                            Map.of("head", shortHead(captured)));
        return size == null ? head : head + PlanViewFormatting.DOT_SEPARATOR
                            + MessageCatalogue.format(locale, "plan.change.size", size.toMap());
    }

    /**
     * @param locale  the interface locale
     * @param columns the terminal's width in columns
     * @return the list, a file's hunks below its row when it was opened, or the refusal's text
     */
    public List<TuiRow> rows(String locale, int columns) {
        var state = stateRows(locale);
        if (state != null) {
            return state;
        }
        var captured = (PlanChangesCaptured) answer.get();
        if (captured.files().isEmpty()) {
            return List.of(emptyRow(locale));
        }
        var rows = new ArrayList<TuiRow>();
        var grid = Grid.of(captured.files(), columns - ROW_MARGIN, locale, ascii);
        for (var file : captured.files()) {
            rows.add(row(file, grid.line(file)));
            if (openPath != null && openPath.equals(file.path()) && openFile != null) {
                appendHunkRows(rows, openFile, locale);
            }
        }
        return List.copyOf(rows);
    }

    /**
     * The list as {@code plan <id> --changes} prints it: each file's full, sanitised path, so that
     * the path a reader copies is the one {@code --file} accepts
     * ({@code doc/design/terminal-client/16-plan-view.adoc#changes}).
     *
     * @param locale the interface locale
     * @return the list in its printed form, or the refusal's text
     */
    public List<TuiRow> printableRows(String locale) {
        var state = stateRows(locale);
        if (state != null) {
            return state;
        }
        var captured = (PlanChangesCaptured) answer.get();
        if (captured.files().isEmpty()) {
            return List.of(emptyRow(locale));
        }
        var rows = new ArrayList<TuiRow>();
        var grid = Grid.of(captured.files(), Integer.MAX_VALUE, locale, false);
        for (var file : captured.files()) {
            rows.add(row(file, grid.printed(file)));
        }
        return List.copyOf(rows);
    }

    /**
     * @param locale the interface locale
     * @return the state text of a refusal, or {@code null} when the answer holds a capture
     */
    private @Nullable List<TuiRow> stateRows(String locale) {
        if (answer.get() instanceof PlanChangesNotCaptured) {
            return List.of(TuiRow.message(REFUSAL_ROW_ID,
                                MessageCatalogue.format(locale, "plan.changes.not_captured", Map.of())));
        }
        if (answer.get() instanceof PlanChangesUnavailable) {
            return List.of(TuiRow.message(REFUSAL_ROW_ID,
                                MessageCatalogue.format(locale, "plan.changes.unavailable", Map.of())));
        }
        return null;
    }

    private static TuiRow emptyRow(String locale) {
        return TuiRow.message(EMPTY_ROW_ID, MessageCatalogue.format(locale, "plan.changes.none", Map.of()));
    }

    /**
     * Replaces the list after a capture ({@code plan-view.adoc} § Live): an open file stays open
     * while its row is unchanged, and its hunks are read again only when the row changed, or when an
     * earlier read did not land.
     *
     * @param fresh   the list the runtime answered after the capture
     * @param figures the plan's figures the capture's read answered; a read that did not land keeps
     *                the last figures, a landed read with none clears them
     * @return {@code true} when an open file's hunks must be read again
     */
    public boolean update(PlanChangesAnswer fresh, PlanChangeSizes.Probe figures) {
        var previousRow = openRow;
        var previousSize = size;
        this.answer.set(Objects.requireNonNull(fresh, "fresh"));
        this.size = figures.landed() ? figures.size() : previousSize;
        if (openPath == null) {
            return false;
        }
        var row = answer.get() instanceof PlanChangesCaptured captured ? rowOf(captured, openPath) : null;
        if (row == null) {
            // The file is gone from the list: the row and its hunks go with it.
            openPath = null;
            openFile = null;
            openRow = null;
            return true;
        }
        if (openFile != null && row.equals(previousRow)) {
            return false;
        }
        // The hunks wait for the read: a read that did not land is asked for again on the next capture.
        openFile = null;
        openRow = row;
        return true;
    }

    /**
     * @param path   the file's path
     * @param locale the interface locale
     * @return the printed row the list serves for the path, or {@code null} when it names none
     */
    public @Nullable TuiRow printableFileRowOf(String path, String locale) {
        if (!(answer.get() instanceof PlanChangesCaptured captured)) {
            return null;
        }
        var row = rowOf(captured, path);
        return row != null ? row(row, Grid.of(List.of(row), Integer.MAX_VALUE, locale, false).printed(row)) : null;
    }

    /**
     * @param rowId the selected row, or {@code null}
     * @return the path of the file the row names, or {@code null} when the row is no file that
     *         holds hunks
     */
    public @Nullable String fileOf(@Nullable String rowId) {
        if (rowId == null || !rowId.startsWith(FILE_PREFIX) || !(answer.get() instanceof PlanChangesCaptured)) {
            return null;
        }
        var wanted = rowId.substring(FILE_PREFIX.length());
        var file = ((PlanChangesCaptured) answer.get()).files().stream()
                            .filter(candidate -> candidate.path().equals(wanted))
                            .findFirst().orElse(null);
        // A binary file answers no lines: its row shows `binary` and opens nothing.
        return file != null && !file.binary() ? wanted : null;
    }

    /**
     * Shows a file's hunks below its row, while the list it was read against is still the one this
     * level holds. A capture that landed between the read and this call replaces the list, so the
     * older read is dropped rather than shown under the new rows
     * ({@code doc/design/terminal-client/16-plan-view.adoc#changes}).
     *
     * @param file              the file the runtime answered
     * @param answerReadAgainst the list that was held when the read started
     * @return {@code true} when the list is unchanged, names the file, and the file is now the open one
     */
    public boolean showFile(PlanChangeFile file, PlanChangesAnswer answerReadAgainst) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(answerReadAgainst, "answerReadAgainst");
        if (answer.get() != answerReadAgainst) {
            return false;
        }
        if (!(answer.get() instanceof PlanChangesCaptured captured)) {
            return false;
        }
        var row = rowOf(captured, file.path());
        if (row == null) {
            return false;
        }
        openPath = file.path();
        openFile = file;
        openRow = row;
        return true;
    }

    /**
     * @param captured the list
     * @param path     the file's path
     * @return the row the list serves for the path, or {@code null} when it names none
     */
    private static @Nullable PlanChangedFile rowOf(PlanChangesCaptured captured, String path) {
        return captured.files().stream()
                            .filter(candidate -> candidate.path().equals(path))
                            .findFirst().orElse(null);
    }

    /**
     * @return {@code true} when a file's hunks were closed
     */
    public boolean closeFile() {
        if (openPath == null) {
            return false;
        }
        openPath = null;
        openFile = null;
        openRow = null;
        return true;
    }

    /**
     * @return the row of the open file, or {@code null} when no file is open
     */
    public @Nullable String openFileRowId() {
        return openPath != null ? FILE_PREFIX + openPath : null;
    }

    /** @return the path of the open file, or {@code null} when no file is open */
    public @Nullable String openFilePath() {
        return openPath;
    }

    /**
     * The section the scrollback prints for one file in its printed form: the file's full path and
     * its hunks with their own text, one ASCII marker and no indent ({@code plan <id> --changes
     * --file <path>}).
     *
     * @param locale the interface locale
     * @return the open file's row and hunks in their printed form, or an empty list when none is open
     */
    public List<TuiRow> openFilePrintableRows(String locale) {
        if (openPath == null || openFile == null || !(answer.get() instanceof PlanChangesCaptured)) {
            return List.of();
        }
        var rows = new ArrayList<TuiRow>();
        var opened = printableFileRowOf(openPath, locale);
        if (opened != null) {
            rows.add(opened);
        }
        appendPrintableHunkRows(rows, openFile, locale);
        return List.copyOf(rows);
    }

    private static String shortHead(PlanChangesCaptured captured) {
        var head = PlanViewFormatting.clean(captured.head());
        return head.length() <= SHORT_HEAD ? head : head.substring(0, SHORT_HEAD);
    }

    private static TuiRow row(PlanChangedFile file, String line) {
        return file.binary() ? TuiRow.leaf(FILE_PREFIX + file.path(), line)
                            : TuiRow.openable(FILE_PREFIX + file.path(), line, null);
    }

    /**
     * The columns the rows of one list share: the two figures end at the same place in every row, and the path
     * gives way before the figures and the mark of an unplanned file do.
     *
     * @param path     the cells of the path column
     * @param added    the cells of the added lines
     * @param removed  the cells of the removed lines
     * @param binary   the word a binary file has in place of the figures
     * @param notInPlan the mark of a file the plan did not name
     * @param ascii    whether the cells are written in the ASCII table
     */
    private record Grid(int path, int added, int removed, String binary, String notInPlan, boolean ascii) {

        static Grid of(List<PlanChangedFile> files, int room, String locale, boolean ascii) {
            var binary = written(MessageCatalogue.format(locale, "plan.changes.binary", Map.of()), ascii);
            var notInPlan = written(MessageCatalogue.format(locale, "plan.changes.unplanned", Map.of()), ascii);
            int added = widest(files.stream().filter(file -> !file.binary()).map(Grid::addedOf));
            int removed = widest(files.stream().filter(file -> !file.binary()).map(Grid::removedOf));
            if (files.stream().anyMatch(PlanChangedFile::binary)) {
                added = Math.max(added, TuiLayout.displayWidth(binary) - removed - (removed > 0 ? 1 : 0));
            }
            boolean unplanned = files.stream().anyMatch(PlanChangedFile::unplanned);
            int rest = MARK_ADDED.length() + COLUMN_GAP.length() * 2 + added + (removed > 0 ? 1 + removed : 0)
                                + (unplanned ? COLUMN_GAP.length() + TuiLayout.displayWidth(notInPlan) : 0);
            int path = Math.clamp((long) room - rest, 1, Math.max(1, widest(files.stream().map(file -> written(pathOf(file), ascii)))));
            return new Grid(path, added, removed, binary, notInPlan, ascii);
        }

        private static int widest(Stream<String> cells) {
            return cells.mapToInt(TuiLayout::displayWidth).max().orElse(0);
        }

        private static String addedOf(PlanChangedFile file) {
            return ADDED + file.added();
        }

        private static String removedOf(PlanChangedFile file) {
            return file.removed() > 0 ? REMOVED + file.removed() : "";
        }

        private static String pathOf(PlanChangedFile file) {
            var from = file.renamedFrom();
            var path = TuiLayout.sanitizeCell(file.path());
            return from == null ? path : path + ARROW + TuiLayout.sanitizeCell(from);
        }

        /** The path as its column holds it: cut in its folders, so that the file's name stays. */
        private String fittedPath(PlanChangedFile file) {
            var whole = written(pathOf(file), ascii);
            var from = file.renamedFrom();
            if (TuiLayout.displayWidth(whole) <= path) {
                return whole;
            }
            if (from == null) {
                return cut(file.path(), path);
            }
            var arrow = written(ARROW, ascii);
            int both = path - TuiLayout.displayWidth(arrow);
            return cut(file.path(), both - both / 2) + arrow + cut(from, both / 2);
        }

        private String cut(String path, int columns) {
            var whole = written(TuiLayout.sanitizeCell(path), ascii);
            if (!ascii || TuiLayout.displayWidth(whole) <= columns) {
                return TuiLayout.truncatePath(whole, columns);
            }
            // The sign of the cut is written as three.
            return written(TuiLayout.truncatePath(whole, Math.max(1, columns - ELLIPSIS_GROWS)), true);
        }

        private static String written(String cell, boolean ascii) {
            return ascii ? Glyphs.ascii(cell) : cell;
        }

        private String figures(PlanChangedFile file) {
            int width = added + (removed > 0 ? 1 + removed : 0);
            if (file.binary()) {
                return left(binary, width);
            }
            return left(addedOf(file), added) + (removed > 0 ? " " + left(removedOf(file), removed) : "");
        }

        private static String left(String cell, int columns) {
            return " ".repeat(Math.max(0, columns - TuiLayout.displayWidth(cell))) + cell;
        }

        private String unplannedMark(PlanChangedFile file) {
            return file.unplanned() ? COLUMN_GAP + notInPlan : "";
        }

        private static String mark(PlanChangedFile file) {
            if (file.binary()) {
                return MARK_BINARY;
            }
            return switch (file.status()) {
                case ADDED -> MARK_ADDED;
                case MODIFIED -> MARK_MODIFIED;
                case DELETED -> MARK_DELETED;
                case RENAMED -> MARK_RENAMED;
            };
        }

        /** The row of the full-screen list: the path first, the figures at one place behind it. */
        String line(PlanChangedFile file) {
            return mark(file) + COLUMN_GAP + TuiLayout.pad(fittedPath(file), path) + COLUMN_GAP + figures(file)
                                + unplannedMark(file);
        }

        /** The printed row: the figures first, so that the path behind them stays whole and unpadded. */
        String printed(PlanChangedFile file) {
            return mark(file) + COLUMN_GAP + figures(file) + COLUMN_GAP + pathOf(file) + unplannedMark(file);
        }
    }

    private void appendHunkRows(List<TuiRow> rows, PlanChangeFile file, String locale) {
        int hunkIndex = 0;
        for (var hunk : file.hunks()) {
            rows.add(TuiRow.leaf(HUNK_PREFIX + hunkIndex, hunkHeader(hunk)));
            int lineIndex = 0;
            for (var line : hunk.lines()) {
                rows.add(TuiRow.leaf(LINE_PREFIX + hunkIndex + ":" + lineIndex++,
                                    marker(line.kind()) + TuiLayout.sanitizeCell(line.text())));
            }
            hunkIndex++;
        }
        if (file.truncated()) {
            rows.add(TuiRow.message(TRUNCATED_ROW_ID, MessageCatalogue.format(locale, "plan.changes.truncated",
                                Map.of("lines", file.linesOmitted()))));
        }
    }

    private void appendPrintableHunkRows(List<TuiRow> rows, PlanChangeFile file, String locale) {
        int hunkIndex = 0;
        for (var hunk : file.hunks()) {
            rows.add(TuiRow.leaf(HUNK_PREFIX + hunkIndex, hunkHeader(hunk)));
            int lineIndex = 0;
            for (var line : hunk.lines()) {
                rows.add(TuiRow.leaf(LINE_PREFIX + hunkIndex + ":" + lineIndex++,
                                    printableMarker(line.kind()) + pipedText(line.text())));
            }
            hunkIndex++;
        }
        if (file.truncated()) {
            rows.add(TuiRow.message(TRUNCATED_ROW_ID, MessageCatalogue.format(locale, "plan.changes.truncated",
                                Map.of("lines", file.linesOmitted()))));
        }
    }

    /**
     * @param text the line the runtime answered
     * @return the line's original text, its control sequences removed and its tabs kept, so that the
     *         printed hunk can be piped
     */
    private static String pipedText(String text) {
        return OutputSafety.stripControlSequences(text);
    }

    private static String printableMarker(PlanChangeLineKind kind) {
        return switch (kind) {
            case ADDED -> ADDED;
            case REMOVED -> PIPED_REMOVED;
            case CONTEXT -> CONTEXT;
        };
    }

    private static String hunkHeader(PlanChangeHunk hunk) {
        return HUNK_HEADER + hunk.oldStart() + RANGE + hunk.oldLen()
                            + " +" + hunk.newStart() + RANGE + hunk.newLen() + HUNK_MARKER;
    }

    private static String marker(PlanChangeLineKind kind) {
        return switch (kind) {
            case ADDED -> ADDED;
            case REMOVED -> REMOVED;
            case CONTEXT -> CONTEXT;
        };
    }
}
