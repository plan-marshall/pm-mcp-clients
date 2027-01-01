/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.EndedWorkItem;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.operator.OperatorStyle;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiLink;
import de.planmarshall.operator.tui.TuiRow;

/**
 * Ended work level of the full-screen overview ({@code doc/design/terminal-client/15-overview.adoc#ended-work}).
 * Supports incremental auto-pagination on scroll.
 */
public final class EndedWorkLevel {

    /** Empty ended work row ID. */
    public static final String EMPTY_ENDED_ROW_ID = "__ended_empty__";
    /** The last row while the runtime holds entries the list does not show. */
    public static final String OLDER_ROW_ID = "__ended_older__";

    private static final String DOT_SEPARATOR = Glyphs.SEP;

    private final String projectId;
    private final List<EndedWorkItem> items = new ArrayList<>();
    private int currentPage;
    private int totalPages;
    private boolean hasOlder;
    private @Nullable IdentityMark mark;

    /**
     * @param initial the first page response
     */
    public EndedWorkLevel(EndedWorkPage initial) {
        Objects.requireNonNull(initial, "initial");
        this.projectId = initial.projectId();
        this.currentPage = initial.page();
        this.totalPages = initial.totalPages();
        this.hasOlder = initial.hasOlder();
        this.mark = initial.mark();
        this.items.addAll(initial.items());
    }

    /** @return the level where no project was named and none has ended work */
    static EndedWorkLevel ofNoProject() {
        return new EndedWorkLevel(new EndedWorkPage("", List.of(), 1, 1, false, false, null));
    }

    /** @return project ID of this ended work level, empty where none was named */
    public String projectId() {
        return projectId;
    }

    /** @return accumulated items across all loaded pages */
    public List<EndedWorkItem> items() {
        return List.copyOf(items);
    }

    /** @return current page number */
    public int currentPage() {
        return currentPage;
    }

    /** @return total pages reported by the runtime */
    public int totalPages() {
        return totalPages;
    }

    /** @return {@code true} if older pages remain on the server */
    public boolean hasOlder() {
        return hasOlder;
    }

    /**
     * Appends a newly fetched older page of items.
     *
     * @param olderPage the older page response
     */
    public void appendOlderPage(EndedWorkPage olderPage) {
        Objects.requireNonNull(olderPage, "olderPage");
        this.currentPage = olderPage.page();
        this.totalPages = olderPage.totalPages();
        this.hasOlder = olderPage.hasOlder();
        for (var item : olderPage.items()) {
            if (items.stream().noneMatch(existing -> existing.id().equals(item.id()))) {
                items.add(item);
            }
        }
    }

    /** @return the project's identity mark, or {@code null} when the runtime sends none */
    @Nullable
    IdentityMark mark() {
        return mark;
    }

    /**
     * Refreshes the first page of items, preserving any previously loaded older pages.
     *
     * @param freshPage page 1 response
     */
    public void refreshFirstPage(EndedWorkPage freshPage) {
        Objects.requireNonNull(freshPage, "freshPage");
        this.totalPages = Math.max(this.totalPages, freshPage.totalPages());
        this.mark = freshPage.mark();
        if (this.currentPage <= 1) {
            this.hasOlder = freshPage.hasOlder();
        }
        var existingById = new LinkedHashMap<String, EndedWorkItem>();
        for (var item : freshPage.items()) {
            existingById.put(item.id(), item);
        }
        for (var item : items) {
            existingById.putIfAbsent(item.id(), item);
        }
        items.clear();
        items.addAll(existingById.values());
    }

    /**
     * Creates the {@link TuiLevel} representation.
     *
     * @param locale target locale
     * @return the ended work level
     */
    public TuiLevel level(String locale) {
        var title = MessageCatalogue.format(locale, "overview.ended.title", Map.of());
        return TuiLevel.of(TuiLevel.Kind.ENDED, projectId, projectId.isEmpty() ? title
                            : title + DOT_SEPARATOR + OverviewFormatting.marked(mark, OverviewFormatting.clean(projectId)));
    }

    /**
     * Builds the visible {@link TuiRow} items.
     *
     * @param locale      target locale
     * @param clock       reference clock
     * @param helpVisible whether the help overlay is active (to reveal plain PR URLs)
     * @param ascii       whether the rows are written in the ASCII table, in which a word can be longer
     * @return list of TUI rows
     */
    public List<TuiRow> rows(String locale, Clock clock, boolean helpVisible, boolean ascii) {
        if (items.isEmpty()) {
            var emptyText = projectId.isEmpty() ? MessageCatalogue.format(locale, "overview.ended.empty_all", Map.of())
                                : MessageCatalogue.format(locale, "overview.ended.empty",
                                                    Map.of("project", OverviewFormatting.clean(projectId)));
            return List.of(TuiRow.message(EMPTY_ENDED_ROW_ID, emptyText));
        }

        // The outcome is what the list is read for: its column takes the longest one of the list.
        var outcomeColumns = items.stream()
                            .map(item -> formatOutcome(locale, item, isEpic(item)))
                            .mapToInt(outcome -> TuiLayout.displayWidth(ascii ? Glyphs.ascii(outcome) : outcome))
                            .max().orElse(RowLayout.STATE_COLUMNS);
        var rows = new ArrayList<TuiRow>();
        for (var item : items) {
            rows.add(formatItemRow(locale, clock, helpVisible, item, Math.max(RowLayout.STATE_COLUMNS, outcomeColumns)));
        }
        if (hasOlder) {
            rows.add(TuiRow.openable(OLDER_ROW_ID,
                                MessageCatalogue.format(locale, "operator.overview.ended.older", Map.of()), null));
        }
        return List.copyOf(rows);
    }

    private static boolean isEpic(EndedWorkItem item) {
        return "epic".equalsIgnoreCase(item.kind());
    }

    private static TuiRow formatItemRow(String locale, Clock clock, boolean helpVisible, EndedWorkItem item,
                        int outcomeColumns) {
        boolean isEpic = isEpic(item);
        var kindText = formatKind(locale, isEpic);
        var title = OverviewFormatting.clean(item.title());
        var outcomeText = formatOutcome(locale, item, isEpic);
        var endedTime = OverviewFormatting.formatEndedTime(locale, item.endedAt(), clock);
        var prText = item.pullRequestNumber() != null ? "#" + item.pullRequestNumber() : null;
        var right = formatRight(endedTime, prText);
        var details = formatDetails(item, helpVisible);
        var layout = RowLayout.builder()
                            .state(outcomeText, OperatorStyle.stateRole(outcomeKey(item, isEpic)), outcomeColumns)
                            .title(OverviewFormatting.marked(item.mark(), kindText + "  " + title))
                            .facts(right)
                            .build();
        return TuiRow.laidOut(item.id(), layout, details, false, true)
                            .linked(TuiLink.of("#" + item.pullRequestNumber(), item.pullRequestUrl()));
    }

    private static String formatKind(String locale, boolean isEpic) {
        var glyph = isEpic ? OverviewFormatting.EPIC_GLYPH : OverviewFormatting.PLAN_KIND_CELL;
        var key = isEpic ? "common.kind.epic" : "common.kind.plan";
        return glyph + " " + MessageCatalogue.format(locale, key, Map.of());
    }

    private static String formatOutcome(String locale, EndedWorkItem item, boolean isEpic) {
        var raw = outcomeKey(item, isEpic);
        var shortKey = "overview.ended.short." + raw;
        if (MessageCatalogue.hasKey(locale, shortKey)) {
            return MessageCatalogue.format(locale, shortKey, Map.of());
        }
        var key = OverviewFormatting.clean(raw);
        return isEpic
                            ? MessageCatalogue.format(locale, "overview.ended.epic_end", Map.of("end", key))
                            : MessageCatalogue.format(locale, "overview.ended.outcome", Map.of("outcome", key));
    }

    private static String outcomeKey(EndedWorkItem item, boolean isEpic) {
        var raw = isEpic ? item.terminalReason() : item.outcome();
        return raw != null
                            ? raw.trim().toLowerCase(Locale.ROOT).replace('-', '_')
                            : "completed";
    }

    private static String formatRight(String endedTime, @Nullable String prText) {
        if (prText != null && !endedTime.isEmpty()) {
            return prText + DOT_SEPARATOR + endedTime;
        }
        if (prText != null) {
            return prText;
        }
        return endedTime;
    }

    private static @Nullable String formatDetails(EndedWorkItem item, boolean helpVisible) {
        var detailParts = new ArrayList<String>();
        if (item.reason() != null && !item.reason().isBlank()) {
            detailParts.add(OverviewFormatting.clean(item.reason()));
        }
        if (helpVisible && item.pullRequestUrl() != null && !item.pullRequestUrl().isBlank()) {
            detailParts.add(OverviewFormatting.clean(item.pullRequestUrl()));
        }
        return detailParts.isEmpty() ? null : String.join(DOT_SEPARATOR, detailParts);
    }
}
