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

import static de.planmarshall.operator.planview.ActivityKindsFixture.activity;
import static de.planmarshall.operator.planview.ActivityKindsFixture.entry;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.operator.OperatorRefusedException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("ActivityPages")
@EnableGeneratorController
class ActivityPagesTest {

    private static final String PATH = "/api/v1/plans/fix-relay/tasks/TASK-003/activity";

    private static String written(int seq) {
        return entry(seq, "14:02:1" + seq % 10, "harness", "text",
                            "\"text\":\"" + Generators.letterStrings(6, 12).next() + "\"");
    }

    private static String page(long cursor, boolean more, String... entries) {
        return activity("\"next_cursor\":" + cursor + ",\"has_more\":" + more, entries);
    }

    private static HttpResponse answer(String body) {
        return new HttpResponse(200, "application/json", body.getBytes(StandardCharsets.UTF_8));
    }

    private static List<Long> positions(TaskActivity activity) {
        return activity.entries().stream().map(ActivityEntry::seq).toList();
    }

    @Test
    @DisplayName("reads the pages that follow at the position of the page before and joins them in order")
    void readsTheFurtherPages() throws Exception {
        var first = TaskActivity.fromJson(page(2, true, written(1), written(2)));
        var pages = Map.of(PATH + "?cursor=2", page(4, true, written(3), written(4)),
                            PATH + "?cursor=4", page(5, false, written(5)));
        var asked = new ArrayList<String>();

        var whole = ActivityPages.readFurther(first, PATH, request -> {
            asked.add(request.target());
            return answer(pages.get(request.target()));
        });

        assertAll(
                            () -> assertEquals(List.of(PATH + "?cursor=2", PATH + "?cursor=4"), asked),
                            () -> assertEquals(List.of(1L, 2L, 3L, 4L, 5L), positions(whole)),
                            () -> assertEquals(5L, whole.nextCursor()),
                            () -> assertFalse(whole.hasMore()),
                            () -> assertEquals(first.taskId(), whole.taskId()));
    }

    @Test
    @DisplayName("asks for no page after one that says nothing follows")
    void asksNothingAfterTheLastPage() throws Exception {
        var first = TaskActivity.fromJson(page(2, false, written(1), written(2)));
        var asked = new ArrayList<String>();

        var whole = ActivityPages.readFurther(first, PATH, request -> {
            asked.add(request.target());
            return answer(page(2, false));
        });

        assertAll(
                            () -> assertTrue(asked.isEmpty(), asked.toString()),
                            () -> assertEquals(List.of(1L, 2L), positions(whole)));
    }

    @Test
    @DisplayName("ends the reading with a page that does not move the position on, and keeps what it held")
    void endsWhenThePositionDoesNotMove() throws Exception {
        var first = TaskActivity.fromJson(page(2, true, written(1), written(2)));
        var asked = new ArrayList<String>();

        var whole = ActivityPages.readFurther(first, PATH, request -> {
            asked.add(request.target());
            return answer(page(2, true, written(2)));
        });

        assertAll(
                            () -> assertEquals(List.of(PATH + "?cursor=2"), asked),
                            () -> assertEquals(List.of(1L, 2L), positions(whole)),
                            () -> assertEquals(2L, whole.nextCursor()),
                            () -> assertTrue(whole.hasMore()));
    }

    @Test
    @DisplayName("fails the reading with a page the runtime refuses, and returns no cut journal as the whole one")
    void failsWithARefusedPage() throws Exception {
        var first = TaskActivity.fromJson(page(1, true, written(1)));
        var status = Generators.fixedValues(400, 404, 410, 500, 503).next();
        ActivityPages.Sender refusing = _ -> new HttpResponse(status, null, new byte[0]);

        var refused = assertThrows(OperatorRefusedException.class,
                            () -> ActivityPages.readFurther(first, PATH, refusing));

        assertEquals(status, refused.status());
    }

    @Test
    @DisplayName("ends the reading with a page that holds no entry, and keeps what it held")
    void endsWithAnEmptyPage() throws Exception {
        var first = TaskActivity.fromJson(page(1, true, written(1)));

        var asked = new ArrayList<String>();

        var whole = ActivityPages.readFurther(first, PATH, request -> {
            asked.add(request.target());
            return answer(page(2, true));
        });

        assertAll(
                            () -> assertEquals(List.of(PATH + "?cursor=1"), asked, "a page without an entry is not followed"),
                            () -> assertEquals(List.of(1L), positions(whole)),
                            () -> assertEquals(1L, whole.nextCursor()),
                            () -> assertTrue(whole.hasMore()));
    }

    @ParameterizedTest(name = "first position {0}: {1} gave way")
    @CsvSource({"1, 0", "2, 1", "4, 3", "41, 40"})
    @DisplayName("counts the positions before the first entry held as the entries that gave way")
    void countsTheGap(int firstSeq, long gap) throws Exception {
        var held = TaskActivity.fromJson(activity("", written(firstSeq), written(firstSeq + 1)));

        assertEquals(gap, ActivityPages.gap(held));
    }

    @Test
    @DisplayName("counts no gap for a journal without an entry or without positions")
    void countsNoGapWithoutPositions() throws Exception {
        var empty = TaskActivity.fromJson(activity(""));
        var unplaced = TaskActivity.fromJson(activity("", written(0)));

        assertAll(
                            () -> assertEquals(0L, ActivityPages.gap(empty)),
                            () -> assertEquals(0L, ActivityPages.gap(unplaced)));
    }

    @Test
    @DisplayName("opens the stream at the last position held, and without a position while none is known")
    void opensTheStreamAtThePosition() throws Exception {
        var held = TaskActivity.fromJson(page(2, false, written(1), written(2)));
        var ahead = TaskActivity.fromJson(activity("", written(1), written(2), written(3)));
        var empty = TaskActivity.fromJson(activity(""));

        assertAll(
                            () -> assertEquals(PATH + "/events?cursor=2", ActivityPages.streamPath(PATH, held)),
                            () -> assertEquals(PATH + "/events?cursor=3", ActivityPages.streamPath(PATH, ahead)),
                            () -> assertEquals(PATH + "/events", ActivityPages.streamPath(PATH, empty)));
    }
}
