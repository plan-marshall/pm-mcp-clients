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
 * What one drawing of the full-screen view shows: the breadcrumb, the level's kind, its visible
 * rows and selection, the filter and the help overlay, and the connection state.
 *
 * @param breadcrumb    the header's left side, already localized
 * @param kind          the kind of level, which selects the footer
 * @param rows          the rows the filter leaves visible
 * @param selectedIndex the index of the selected row in {@code rows}, or {@code -1}
 * @param filter        the filter text, empty when none is set
 * @param help          whether the help overlay is shown
 * @param connected     whether the event stream is open
 * @param reportsCount  the number of unread reports
 * @param footerText    the footer to draw instead of the one the key registry generates, or
 *                      {@code null} for the registry's footer
 * @param menu          the modal actions menu drawn below a row or the header, or {@code null}
 * @param banner        a progress line drawn below the header, or {@code null}
 * @param needsCount    how many items need the operator, for the header's counts
 * @param runsCount     how many plans run, for the header's counts
 * @param pausedCount   how many plans are paused, for the header's counts
 * @param status        a refusal, disabled reason or dropped-mnemonic note drawn in the frame's
 *                      status row, or {@code null} when there is none
 * @param filterEditing whether the filter bar is being edited, even with an empty buffer
 * @param head          the lines that stand above the rows and never scroll, or {@code null}
 */
public record TuiScreen(String breadcrumb, TuiLevel.Kind kind, List<TuiRow> rows, int selectedIndex,
String filter, boolean help, boolean connected, int reportsCount, @Nullable String footerText,
@Nullable TuiMenu menu, @Nullable String banner, int needsCount, int runsCount, int pausedCount,
@Nullable String status, boolean filterEditing, @Nullable TuiHead head) {

    /**
     * @param breadcrumb    the header's left side
     * @param kind          the kind of level
     * @param rows          the visible rows
     * @param selectedIndex the index of the selected row, or {@code -1}
     * @param filter        the filter text
     * @param help          whether the help overlay is shown
     * @param connected     whether the event stream is open
     * @param reportsCount  the number of unread reports
     * @param footerText    the footer to draw, or {@code null}
     * @param menu          the modal menu, or {@code null}
     * @param banner        a progress line, or {@code null}
     * @param needsCount    how many items need the operator
     * @param runsCount     how many plans run
     * @param pausedCount   how many plans are paused
     * @param status        the text of the status row, or {@code null}
     * @param filterEditing whether the filter bar is being edited
     */
    public TuiScreen(String breadcrumb, TuiLevel.Kind kind, List<TuiRow> rows, int selectedIndex,
                        String filter, boolean help, boolean connected, int reportsCount,
                        @Nullable String footerText, @Nullable TuiMenu menu, @Nullable String banner,
                        int needsCount, int runsCount, int pausedCount, @Nullable String status,
                        boolean filterEditing) {
        this(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount, footerText, menu,
                            banner, needsCount, runsCount, pausedCount, status, filterEditing, null);
    }

    /**
     * @param breadcrumb    the header's left side
     * @param kind          the kind of level
     * @param rows          the visible rows
     * @param selectedIndex the index of the selected row, or {@code -1}
     * @param filter        the filter text
     * @param help          whether the help overlay is shown
     * @param connected     whether the event stream is open
     * @param reportsCount  the number of unread reports
     */
    public TuiScreen(String breadcrumb, TuiLevel.Kind kind, List<TuiRow> rows, int selectedIndex,
                        String filter, boolean help, boolean connected, int reportsCount) {
        this(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount, null, null, null,
                            0, 0, 0, null, false);
    }

    /**
     * @param breadcrumb    the header's left side
     * @param kind          the kind of level
     * @param rows          the visible rows
     * @param selectedIndex the index of the selected row, or {@code -1}
     * @param filter        the filter text
     * @param help          whether the help overlay is shown
     * @param connected     whether the event stream is open
     * @param reportsCount  the number of unread reports
     * @param footerText    the footer to draw, or {@code null}
     */
    public TuiScreen(String breadcrumb, TuiLevel.Kind kind, List<TuiRow> rows, int selectedIndex,
                        String filter, boolean help, boolean connected, int reportsCount,
                        @Nullable String footerText) {
        this(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount, footerText, null,
                            null, 0, 0, 0, null, false);
    }

    /**
     * @param breadcrumb    the header's left side
     * @param kind          the kind of level
     * @param rows          the visible rows
     * @param selectedIndex the index of the selected row, or {@code -1}
     * @param filter        the filter text
     * @param help          whether the help overlay is shown
     * @param connected     whether the event stream is open
     * @param reportsCount  the number of unread reports
     * @param footerText    the footer to draw, or {@code null}
     * @param menu          the modal menu, or {@code null}
     */
    public TuiScreen(String breadcrumb, TuiLevel.Kind kind, List<TuiRow> rows, int selectedIndex,
                        String filter, boolean help, boolean connected, int reportsCount,
                        @Nullable String footerText, @Nullable TuiMenu menu) {
        this(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount, footerText, menu, null,
                            0, 0, 0, null, false);
    }

    /**
     * @param breadcrumb    the header's left side
     * @param kind          the kind of level
     * @param rows          the visible rows
     * @param selectedIndex the index of the selected row, or {@code -1}
     * @param filter        the filter text
     * @param help          whether the help overlay is shown
     * @param connected     whether the event stream is open
     * @param reportsCount  the number of unread reports
     * @param footerText    the footer to draw, or {@code null}
     * @param menu          the modal menu, or {@code null}
     * @param banner        a progress line below the header, or {@code null}
     */
    public TuiScreen(String breadcrumb, TuiLevel.Kind kind, List<TuiRow> rows, int selectedIndex,
                        String filter, boolean help, boolean connected, int reportsCount,
                        @Nullable String footerText, @Nullable TuiMenu menu, @Nullable String banner) {
        this(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount, footerText, menu,
                            banner, 0, 0, 0, null, false);
    }

    /**
     * @param breadcrumb    the header's left side
     * @param kind          the kind of level
     * @param rows          the visible rows
     * @param selectedIndex the index of the selected row, or {@code -1}
     * @param filter        the filter text
     * @param help          whether the help overlay is shown
     * @param connected     whether the event stream is open
     * @param reportsCount  the number of unread reports
     * @param footerText    the footer to draw, or {@code null}
     * @param menu          the modal menu, or {@code null}
     * @param banner        a progress line below the header, or {@code null}
     * @param needsCount    how many items need the operator
     * @param runsCount     how many plans run
     * @param pausedCount   how many plans are paused
     */
    public TuiScreen(String breadcrumb, TuiLevel.Kind kind, List<TuiRow> rows, int selectedIndex,
                        String filter, boolean help, boolean connected, int reportsCount,
                        @Nullable String footerText, @Nullable TuiMenu menu, @Nullable String banner,
                        int needsCount, int runsCount, int pausedCount) {
        this(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount, footerText, menu,
                            banner, needsCount, runsCount, pausedCount, null, false);
    }

    /**
     * @param breadcrumb    the header's left side
     * @param kind          the kind of level
     * @param rows          the visible rows
     * @param selectedIndex the index of the selected row, or {@code -1}
     * @param filter        the filter text
     * @param help          whether the help overlay is shown
     * @param connected     whether the event stream is open
     * @param reportsCount  the number of unread reports
     * @param footerText    the footer to draw, or {@code null}
     * @param menu          the modal menu, or {@code null}
     * @param banner        a progress line below the header, or {@code null}
     * @param needsCount    how many items need the operator
     * @param runsCount     how many plans run
     * @param pausedCount   how many plans are paused
     * @param filterEditing whether the filter bar is being edited
     */
    public TuiScreen(String breadcrumb, TuiLevel.Kind kind, List<TuiRow> rows, int selectedIndex,
                        String filter, boolean help, boolean connected, int reportsCount,
                        @Nullable String footerText, @Nullable TuiMenu menu, @Nullable String banner,
                        int needsCount, int runsCount, int pausedCount, boolean filterEditing) {
        this(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount, footerText, menu,
                            banner, needsCount, runsCount, pausedCount, null, filterEditing);
    }

    /**
     * @param editing whether the filter bar is being edited
     * @return this screen with the filter editing flag set
     */
    public TuiScreen withFilterEditing(boolean editing) {
        if (filterEditing == editing) {
            return this;
        }
        return new TuiScreen(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount,
                            footerText, menu, banner, needsCount, runsCount, pausedCount, status, editing, head);
    }

    /**
     * @param lines the lines that stand above the rows and never scroll, or {@code null}
     * @return the screen with that head
     */
    public TuiScreen withHead(@Nullable TuiHead lines) {
        return new TuiScreen(breadcrumb, kind, rows, selectedIndex, filter, help, connected, reportsCount,
                            footerText, menu, banner, needsCount, runsCount, pausedCount, status, filterEditing, lines);
    }

    public TuiScreen {
        Objects.requireNonNull(breadcrumb, "breadcrumb");
        Objects.requireNonNull(kind, "kind");
        rows = List.copyOf(rows);
        filter = filter == null ? "" : filter;
    }

    /**
     * @return the selected row, or {@code null} when no row is visible or selected
     */
    public @Nullable TuiRow selected() {
        return selectedIndex >= 0 && selectedIndex < rows.size() ? rows.get(selectedIndex) : null;
    }
}
