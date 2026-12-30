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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.operator.OperatorRefusedException;

/**
 * The pages of a task's activity ({@code 16-plan-view.adoc#activity}): the runtime serves the journal
 * page by page, each page with the position of its last entry ({@code next_cursor}) and whether
 * entries follow ({@code has_more}). The first page is asked without a position, every further one
 * and the live stream at the last position held.
 */
public final class ActivityPages {

    private static final String CURSOR_QUERY = "?cursor=";

    private ActivityPages() {
    }

    /**
     * Sends one request to the runtime.
     */
    @FunctionalInterface
    public interface Sender {

        /**
         * @param request the request
         * @return the answer
         * @throws IOException when the runtime cannot be reached
         */
        HttpResponse send(HttpRequest request) throws IOException;
    }

    /**
     * Reads the pages that follow the first one and joins their entries below it, in the order
     * served. The reading ends with a page after which nothing follows, with one that holds no entry,
     * and with one that does not move the position on, so that a runtime that names the same position
     * again is not asked without end. A further page the runtime refuses fails the reading: the pages
     * held so far are a cut journal and are never returned as the whole one.
     *
     * @param first  the first page, as it was read without a position
     * @param path   the path of the task's activity, without a query
     * @param sender sends the requests for the further pages
     * @return the activity with the entries of every page read
     * @throws OperatorRefusedException when the runtime answers a further page with another status than 200
     * @throws IOException when a further page cannot be read or parsed
     */
    public static TaskActivity readFurther(TaskActivity first, String path, Sender sender) throws IOException {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(sender, "sender");
        var entries = new ArrayList<>(first.entries());
        var cursor = first.nextCursor();
        var hasMore = first.hasMore();
        while (hasMore && cursor != null) {
            var page = furtherPage(path, cursor, sender);
            if (page == null) {
                break;
            }
            entries.addAll(page.entries());
            cursor = page.nextCursor();
            hasMore = page.hasMore();
        }
        return new TaskActivity(first.taskId(), first.role(), first.harness(), first.model(), first.attempt(),
                            first.durationSeconds(), first.tokensSoFar(), entries, first.offTrack(), first.serverOnly(),
                            cursor, hasMore);
    }

    /**
     * @param path   the path of the task's activity, without a query
     * @param cursor the last position held
     * @param sender sends the request
     * @return the page after that position, or {@code null} where it holds no entry or does not move
     *         the position on
     * @throws OperatorRefusedException when the runtime answers with another status than 200
     * @throws IOException when the page cannot be read or parsed
     */
    private static @Nullable TaskActivity furtherPage(String path, long cursor, Sender sender) throws IOException {
        var response = sender.send(HttpRequest.get(path + CURSOR_QUERY + cursor));
        if (response.status() != 200) {
            throw new OperatorRefusedException("plan activity", response);
        }
        var page = TaskActivity.fromJson(response.bodyText());
        var next = page.nextCursor();
        return page.entries().isEmpty() || next == null || next <= cursor ? null : page;
    }

    /**
     * @param activity the activity held
     * @return how many older entries gave way to the journal's bound: the positions before the first
     *         one held, {@code 0} for a journal that starts at its first position or names none
     */
    public static long gap(TaskActivity activity) {
        long first = activity.entries().stream().mapToLong(ActivityEntry::seq).filter(seq -> seq > 0).min()
                            .orElse(0L);
        return Math.max(0L, first - 1);
    }

    /**
     * @param path     the path of the task's activity, without a query
     * @param activity the activity held
     * @return the path of the live stream, opened at the last position held where one is known
     */
    public static String streamPath(String path, TaskActivity activity) {
        long held = activity.entries().stream().mapToLong(ActivityEntry::seq).max().orElse(0L);
        var cursor = activity.nextCursor();
        long position = cursor != null ? Math.max(held, cursor) : held;
        var events = path + "/events";
        return position > 0 ? events + CURSOR_QUERY + position : events;
    }
}
