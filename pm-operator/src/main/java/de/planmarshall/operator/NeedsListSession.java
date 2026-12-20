/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.overview.NeedsOperatorItem;

/**
 * The console session's memory of the last {@code needs} list printed in it: a number typed at the
 * console refers to a line of that list, and a list from an earlier session is none.
 */
public final class NeedsListSession {

    /**
     * One numbered line of the last printed list.
     *
     * @param number the 1-based line number
     * @param item   the item the runtime served on that line
     */
    public record Entry(int number, NeedsOperatorItem item) {
    }

    /**
     * The last printed list: its lines, when it was printed, and the query that served it.
     *
     * @param entries   the lines in the runtime's order
     * @param printedAt the local time the list was printed
     * @param page      the page that was printed
     * @param all       whether every page was printed
     */
    public record Snapshot(List<Entry> entries, LocalTime printedAt, int page, boolean all) {

        public Snapshot {
            entries = entries != null ? List.copyOf(entries) : List.of();
        }

        /**
         * @param number the 1-based line number
         * @return the entry at that line, or {@code null} when the list has no such line
         */
        public @Nullable Entry entry(int number) {
            return number >= 1 && number <= entries.size() ? entries.get(number - 1) : null;
        }
    }

    private final AtomicReference<@Nullable Snapshot> last = new AtomicReference<>();

    /**
     * @return the last printed list, or {@code null} when nothing was printed in this session
     */
    public @Nullable Snapshot snapshot() {
        return last.get();
    }

    /**
     * Records the list a {@code needs} call just printed, replacing any earlier one.
     *
     * @param items     the items printed, in order
     * @param printedAt the local time of the print
     * @param page      the page printed
     * @param all       whether every page was printed
     */
    public void remember(List<NeedsOperatorItem> items, LocalTime printedAt, int page, boolean all) {
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(printedAt, "printedAt");
        var entries = new ArrayList<Entry>();
        int number = 1;
        for (var item : items) {
            entries.add(new Entry(number++, item));
        }
        last.set(new Snapshot(entries, printedAt, page, all));
    }

    /**
     * @param live the items the runtime serves now
     * @return {@code true} when the last printed list no longer matches the live list
     */
    public boolean isStale(List<NeedsOperatorItem> live) {
        var snapshot = last.get();
        if (snapshot == null) {
            return true;
        }
        return !keys(snapshot.entries().stream().map(Entry::item).toList()).equals(keys(live));
    }

    /**
     * @param live the items the runtime serves now
     * @return how many items changed between the last printed list and the live list
     */
    public int changedCount(List<NeedsOperatorItem> live) {
        var snapshot = last.get();
        if (snapshot == null) {
            return 0;
        }
        var remaining = new ArrayList<>(keys(live));
        int removed = 0;
        for (var key : keys(snapshot.entries().stream().map(Entry::item).toList())) {
            if (!remaining.remove(key)) {
                removed++;
            }
        }
        return removed + remaining.size();
    }

    /**
     * @param item the item a number referred to
     * @return the id the fix line names: the item's decision or waiver id, its plan, epic or
     *         project id, or the tail of its link
     */
    public static String idOf(NeedsOperatorItem item) {
        var linkTail = tailOf(item.link());
        if (!linkTail.isBlank()) {
            return linkTail;
        }
        if (item.plan() != null && !item.plan().id().isBlank()) {
            return item.plan().id();
        }
        if (item.epic() != null && !item.epic().id().isBlank()) {
            return item.epic().id();
        }
        return item.project() != null ? item.project().id() : "";
    }

    /**
     * @param link the item's link
     * @return the last path segment of the link, or an empty string
     */
    static String tailOf(@Nullable String link) {
        if (link == null || link.isBlank()) {
            return "";
        }
        var trimmed = link.endsWith("/") ? link.substring(0, link.length() - 1) : link;
        var slash = trimmed.lastIndexOf('/');
        return slash >= 0 ? trimmed.substring(slash + 1) : trimmed;
    }

    private static List<String> keys(List<NeedsOperatorItem> items) {
        var keys = new ArrayList<String>();
        for (var item : items) {
            keys.add(item.kind().value() + "|" + (item.link() != null ? item.link() : "")
                                + "|" + (item.project() != null ? item.project().id() : "")
                                + "|" + (item.epic() != null ? item.epic().id() : "")
                                + "|" + (item.plan() != null ? item.plan().id() : "")
                                + "|" + (item.since() != null ? item.since() : "")
                                + "|" + item.blocks());
        }
        return keys;
    }
}
