/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.epicview;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.EpicResource;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("EpicViewLevel")
@EnableGeneratorController
class EpicViewLevelTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"),
                        ZoneId.of("Pacific/Auckland"));

    private static final String EPIC = """
                        {"epic_id":"relay-hardening","project_id":"pm-mcp-clients",
                         "display_name":"pm-mcp-clients","state":"running","auto_start":true,
                         "overlap_max_files":0,"scope":3,"running":3,
                         "workstreams":[
                           {"id":"WS-1","name":"Reconnect","open":true,"rows":[
                             {"plan_id":"relay-reconnect-backoff","title":"relay-reconnect-backoff",
                              "status":"shipped","pull_request_number":211},
                             {"plan_id":"relay-cursor-order","title":"relay-cursor-order","status":"running"},
                             {"plan_id":"relay-reconnect-docs","title":"relay-reconnect-docs","status":"paused"},
                             {"plan_id":"relay-reconnect-metrics","title":"relay-reconnect-metrics",
                              "status":"staged","wait_reason":"none","objective":"measure the reconnect",
                              "deliverables":["the reconnect metrics"],"surface":["pm-relay/src/metrics"]}]},
                           {"id":"WS-2","name":"Authentication","open":true,"rows":[
                             {"plan_id":"relay-auth-v2","title":"relay-auth-v2","status":"waiting for you"},
                             {"plan_id":"relay-token-rotation","title":"relay-token-rotation","status":"staged",
                              "wait_reason":"dependency","wait_plan_id":"relay-auth-v2"},
                             {"plan_id":"relay-docs","title":"relay-docs","status":"staged",
                              "wait_reason":"overlap","wait_plan_id":"relay-auth-v2",
                              "overlap_files":["pm-api/src/store/Docs.java"]}]}],
                         "sources":["2 documents","1 issue"],"landings":2,
                         "findings":{"new":3,"open":4,"kept":2},
                         "watches":{"new":1,"open":4,"kept":0},
                         "tokens":{"total":{"total":3860000,"input":3520000,"output":340000,"measured":true,
                                            "floor":true,"measured_tasks":4,"not_measured_tasks":1},
                                   "own":{"total":120000,"input":110000,"output":10000,"measured":true,
                                          "floor":false,"measured_tasks":1,"not_measured_tasks":0},
                                   "plans":[{"plan_id":"relay-reconnect-backoff",
                                             "figure":{"total":1400000,"input":1300000,"output":100000,
                                                       "measured":true,"floor":false,"measured_tasks":2,
                                                       "not_measured_tasks":0}}]},
                         "events":[
                           {"at":"2026-10-16T12:40:00Z","text":"relay-auth-v2 asks a decision"},
                           {"at":"2026-10-16T12:05:00Z",
                            "text":"relay-reconnect-backoff landed; relay-reconnect-metrics re-ordered"},
                           {"at":"2026-10-16T11:55:00Z","text":"you paused relay-reconnect-docs"}]}
                        """;

    @Test
    @DisplayName("the events show their time in the clock's zone, not the system zone")
    void eventsUseTheClockZone() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());

        var text = text(view);

        assertTrue(text.contains("01:40"), text);
        assertTrue(text.contains("01:05"), text);
        assertFalse(text.contains("12:40"), text);
    }

    private static EpicResource epic() throws Exception {
        return EpicResource.fromJson(EPIC);
    }

    private static String text(EpicViewLevel view) {
        return view.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
    }

    @Test
    @DisplayName("why no plan can start names each staged plan that waits, never one without a wait")
    void waitReasonsNameOnlyWaitingPlans() throws Exception {
        var free = "free-" + Generators.letterStrings(4, 8).next().toLowerCase();
        var view = new EpicViewLevel(CLOCK, EpicResource.fromJson(EPIC.replace(
                            "\"overlap_files\":[\"pm-api/src/store/Docs.java\"]}",
                            "\"overlap_files\":[\"pm-api/src/store/Docs.java\"]},\n{\"plan_id\":\"" + free
                                                + "\",\"title\":\"" + free + "\",\"status\":\"staged\"}")));

        var reasons = view.waitReasons("en");

        assertEquals(2, reasons.size(), reasons.toString());
        assertTrue(reasons.getFirst().contains("relay-token-rotation"), reasons.toString());
        assertTrue(reasons.getLast().contains("relay-docs"), reasons.toString());
        assertTrue(reasons.stream().noneMatch(line -> line.contains(free)), reasons.toString());
    }

    @Test
    @DisplayName("the head names the state, the mode, how many run at once, and what needs you")
    void head() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());
        var text = text(view);
        assertTrue(text.contains("relay-hardening \u00b7 epic"), text);
        assertTrue(text.contains("running"), text);
        assertTrue(text.contains("automatic"), text);
        assertTrue(text.contains("3 of 3 at once"), text);
        assertTrue(text.contains("! 3"), text);
        assertTrue(view.rows("en").getFirst().details() != null
                            && view.rows("en").getFirst().details().contains("3 new findings"));
        assertTrue(view.rows("en").getFirst().needsOperator(), text);
    }

    @Test
    @DisplayName("the workstreams open to their plans with status, waits, and counts")
    void workstreams() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());
        var text = text(view);
        assertTrue(text.contains("WS-1  Reconnect"), text);
        assertTrue(text.contains("2 shipped") || text.contains("1 shipped"), text);
        assertTrue(text.contains("relay-reconnect-backoff"), text);
        assertTrue(text.contains("shipped"), text);
        assertTrue(text.contains("#211"), text);
        assertTrue(text.contains("paused"), text);
        assertTrue(text.contains("staged"), text);
        assertTrue(text.contains("can start"), text);
        assertTrue(text.contains("after relay-auth-v2"), text);
        assertTrue(text.contains("waits: overlap with relay-auth-v2"), text);
        var overlap = view.rows("en").stream().filter(row -> row.id().equals(
                            EpicViewLevel.PLAN_PREFIX + "relay-docs")).findFirst().orElseThrow();
        assertTrue(overlap.details() != null && overlap.details().contains("1 file in common with relay-auth-v2"),
                            String.valueOf(overlap.details()));
    }

    @Test
    @DisplayName("a plan row draws its status in the state cell with its role, the title and the facts")
    void planRowsUseTheGrid() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());
        var row = view.rows("en").stream()
                            .filter(candidate -> candidate.id().equals(
                                                EpicViewLevel.PLAN_PREFIX + "relay-reconnect-backoff"))
                            .findFirst().orElseThrow();
        var layout = row.layout();
        assertNotNull(layout, "the plan row carries a layout");
        for (var columns : new int[]{100, 160}) {
            var drawn = text(layout.compose(columns, true));
            assertAll(
                                () -> assertTrue(drawn.indexOf("shipped") < drawn.indexOf("relay-reconnect-backoff"),
                                                    drawn),
                                () -> assertTrue(drawn.indexOf("relay-reconnect-backoff") < drawn.indexOf("#211"),
                                                    drawn),
                                () -> assertEquals(Style.Role.DONE,
                                                    roleOf(layout.compose(columns, true), "shipped")));
        }
        var at80 = layout.compose(80, false);
        assertAll(
                            () -> assertTrue(displayWidth(at80) <= 80,
                                                "the row's cells add up to at most eighty columns: " + text(at80)),
                            () -> assertTrue(text(at80).startsWith(stateText(layout)), text(at80)),
                            () -> assertTrue(text(at80).contains("relay-reconnect-backoff"), text(at80)));
        var longTitle = Generators.letterStrings(70, 90).next();
        var wide = new EpicViewLevel(CLOCK, EpicResource.fromJson(EPIC.replace(
                            "\"overlap_files\":[\"pm-api/src/store/Docs.java\"]}",
                            "\"overlap_files\":[\"pm-api/src/store/Docs.java\"]},\n"
                                                + "{\"plan_id\":\"relay-long-title\",\"title\":\"" + longTitle
                                                + "\",\"status\":\"paused\"}")));
        var wideLayout = wide.rows("en").stream()
                            .filter(candidate -> candidate.id().equals(
                                                EpicViewLevel.PLAN_PREFIX + "relay-long-title"))
                            .findFirst().orElseThrow().layout();
        assertNotNull(wideLayout, "the long plan row carries a layout");
        var wideAt80 = wideLayout.compose(80, false);
        var wideDrawn = text(wideAt80);
        assertAll(
                            () -> assertTrue(displayWidth(wideAt80) <= 80,
                                                "the row's cells add up to at most eighty columns: " + wideDrawn),
                            () -> assertTrue(wideDrawn.startsWith(stateText(wideLayout)),
                                                "no cell before the title is cut: " + wideDrawn),
                            () -> assertTrue(wideDrawn.endsWith("\u2026"),
                                                "the title is the cell that carries the ellipsis: " + wideDrawn));
        var staged = view.rows("en").stream()                            .filter(candidate -> candidate.id().equals(
                                                EpicViewLevel.PLAN_PREFIX + "relay-reconnect-metrics"))
                            .findFirst().orElseThrow();
        var stagedDrawn = text(staged.layout().compose(120, true));
        assertAll(
                            () -> assertTrue(stagedDrawn.indexOf("staged") < stagedDrawn.indexOf(
                                                "relay-reconnect-metrics"), stagedDrawn),
                            () -> assertTrue(stagedDrawn.indexOf("relay-reconnect-metrics") < stagedDrawn.indexOf(
                                                "can start"), stagedDrawn));
        for (var planId : List.of("relay-reconnect-docs", "relay-auth-v2")) {
            var de = view.rows("de").stream()
                                .filter(candidate -> candidate.id().equals(EpicViewLevel.PLAN_PREFIX + planId))
                                .findFirst().orElseThrow();
            var state = de.layout().compose(120, true).getFirst().text();
            assertFalse(state.contains("\u2026"), "the German state word fits the column: " + state);
        }
    }

    private static String text(List<TuiSegment> segments) {
        var text = new StringBuilder();
        for (var segment : segments) {
            text.append(segment.text());
        }
        return text.toString();
    }

    private static int displayWidth(List<TuiSegment> segments) {
        int width = 0;
        for (var segment : segments) {
            width += TuiLayout.displayWidth(segment.text());
        }
        return width;
    }

    private static String stateText(RowLayout layout) {
        return layout.cells().stream().filter(cell -> cell.kind() == RowLayout.Kind.STATE)
                            .map(RowLayout.Cell::text).findFirst().orElseThrow();
    }

    private static Style.@Nullable Role roleOf(List<TuiSegment> segments, String part) {
        for (var segment : segments) {
            if (segment.text().contains(part)) {
                return segment.role();
            }
        }
        return null;
    }

    @Test
    @DisplayName("sources, landings, registers, tokens, and every event are there")
    void sections() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());
        var text = text(view);
        assertTrue(text.contains("Sources   2 documents, 1 issue"), text);
        assertTrue(text.contains("Landings"), text);
        assertTrue(text.contains("Findings   3 new \u00b7 4 open \u00b7 2 kept"), text);
        assertTrue(text.contains("Watches   4 open \u00b7 0 kept"), text);
        assertTrue(text.contains("3.86 M"), text);
        assertTrue(text.contains("3.52 M in"), text);
        assertTrue(text.contains("Events"), text);
        assertTrue(text.contains("newest first"), text);
        assertTrue(text.contains("relay-auth-v2 asks a decision"), text);
        assertTrue(text.contains("you paused relay-reconnect-docs"), text);
    }

    @Test
    @DisplayName("a section opens and closes, and its children appear")
    void toggles() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());
        assertFalse(text(view).contains("doc/concepts/relay-hardening/"));
        view.toggle(EpicViewLevel.SOURCES_ID, "en");
        assertTrue(text(view).contains("2 documents"), text(view));
        view.toggle(EpicViewLevel.SOURCES_ID, "en");
        assertFalse(text(view).contains("\u25be Sources"), text(view));

        view.toggle(EpicViewLevel.LANDINGS_ID, "en");
        assertTrue(text(view).contains("relay-reconnect-backoff  #211"), text(view));

        view.toggle(EpicViewLevel.TOKENS_ID, "en");
        assertTrue(text(view).contains("the epic's own tasks"), text(view));
        assertTrue(text(view).contains("1.40 M"), text(view));
    }

    @Test
    @DisplayName("a staged plan opens to its objective, deliverables, and surface")
    void stagedPlanOpens() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());
        var rowId = EpicViewLevel.PLAN_PREFIX + "relay-reconnect-metrics";
        assertTrue(view.isStagedPlanRow(rowId));
        view.toggle(rowId, "en");
        var text = text(view);
        assertTrue(text.contains("Objective     measure the reconnect"), text);
        assertTrue(text.contains("Deliverables  the reconnect metrics"), text);
        assertTrue(text.contains("Surface       pm-relay/src/metrics"), text);
    }

    @Test
    @DisplayName("Enter names the plan and the register")
    void lookups() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());
        assertEquals("relay-cursor-order",
                            view.planIdOf(EpicViewLevel.PLAN_PREFIX + "relay-cursor-order"));
        assertEquals("findings", view.registerOf(EpicViewLevel.FINDINGS_ID));
        assertEquals("watches", view.registerOf(EpicViewLevel.WATCHES_ID));
        assertNull(view.planIdOf("sources"));
        assertEquals(2, view.waitReasons("en").size());
        assertTrue(view.waitReasons("en").stream().anyMatch(line -> line.contains("waits for relay-auth-v2")));
    }

    @Test
    @DisplayName("the level's breadcrumb is the path from the project and the footer names the keys")
    void breadcrumbAndFooter() throws Exception {
        var view = new EpicViewLevel(CLOCK, epic());
        TuiLevel level = view.level("en");
        assertEquals(TuiLevel.Kind.EPIC, level.kind());
        assertEquals("relay-hardening", level.id());
        assertEquals("pm-mcp-clients \u203a relay-hardening", level.title());
        var footer = view.footer("en");
        assertTrue(footer.contains("a actions"), footer);
        assertTrue(footer.contains("p project"), footer);
        assertTrue(footer.contains("Esc back"), footer);
        assertTrue(footer.contains("q leave"), footer);
    }

    @Test
    @DisplayName("an ended epic whose resource is gone shows how it ended, read-only")
    void endedNote() {
        var view = EpicViewLevel.ended(CLOCK, "relay-docs", "pm-mcp-clients", "relay-docs",
                            new EpicViewLevel.EndedNote("completed", "all plans shipped", "2 d ago"));
        assertTrue(view.isEnded());
        assertFalse(view.hasResource());
        var text = text(view);
        assertTrue(text.contains("ended"), text);
        assertTrue(view.rows("en").stream().anyMatch(row -> row.details() != null
                            && row.details().contains("all plans shipped")), text);
        assertTrue(text.contains("completed"), text);
    }

    @Test
    @DisplayName("an absent running count shows ? of 3 at once")
    void unknownRunning() throws Exception {
        var view = new EpicViewLevel(CLOCK,
                            EpicResource.fromJson(EPIC.replace("\"scope\":3,\"running\":3", "\"scope\":3")));

        assertTrue(text(view).contains("? of 3 at once"), text(view));
    }

    @Test
    @DisplayName("an unknown running count never prints a taken place in a wait text")
    void unknownWaitText() throws Exception {
        var unknown = EPIC.replace("\"scope\":3,\"running\":3", "\"scope\":3")
                            .replace("\"wait_reason\":\"none\"", "\"wait_reason\":\"scope\"");
        var view = new EpicViewLevel(CLOCK, EpicResource.fromJson(unknown));

        assertTrue(text(view).contains("waits for a free place: ? of 3 taken"), text(view));
    }

    @Test
    @DisplayName("a known running count names the taken places in a wait text")
    void knownWaitText() throws Exception {
        var known = EPIC.replace("\"wait_reason\":\"none\"", "\"wait_reason\":\"scope\"");
        var view = new EpicViewLevel(CLOCK, EpicResource.fromJson(known));

        assertTrue(text(view).contains("waits for a free place: 3 of 3 taken"), text(view));
    }

    @Test
    @DisplayName("a known running count shows 2 of 3 at once")
    void knownRunning() throws Exception {
        var view = new EpicViewLevel(CLOCK, EpicResource.fromJson(
                            EPIC.replace("\"scope\":3,\"running\":3", "\"scope\":3,\"running\":2")));

        assertTrue(text(view).contains("2 of 3 at once"), text(view));
    }

    @Test
    @DisplayName("an epic whose collection is empty says so")
    void empty() {
        var resource = new EpicResource("e-1", "p", "p", null, "running", true, 0, 1, 0,
                            null, List.of(), List.of(), 0, null, null, null, List.of());
        var view = new EpicViewLevel(CLOCK, resource);
        assertTrue(text(view).contains("Nothing runs in this epic."), text(view));
    }

    @Nested
    @DisplayName("Enter and ← on the rows")
    class OpenAndClose {

        private static final String STAGED = EpicViewLevel.PLAN_PREFIX + "relay-reconnect-metrics";
        private static final String RUNNING = EpicViewLevel.PLAN_PREFIX + "relay-cursor-order";
        private static final String WS_1 = "ws:WS-1";

        private EpicViewLevel view;

        @BeforeEach
        void view() throws Exception {
            view = new EpicViewLevel(CLOCK, epic());
            assertTrue(rowIds().contains(WS_1), rowIds().toString());
        }

        private List<String> rowIds() {
            return view.rows("en").stream().map(TuiRow::id).toList();
        }

        @Test
        @DisplayName("a staged plan, the sections and the workstreams open; another plan, a register and the head do not")
        void openable() {
            for (var rowId : List.of(STAGED, RUNNING, EpicViewLevel.SOURCES_ID, EpicViewLevel.LANDINGS_ID,
                                EpicViewLevel.TOKENS_ID, WS_1)) {
                assertTrue(view.openable(rowId), rowId);
            }
            for (var rowId : List.of(EpicViewLevel.FINDINGS_ID, EpicViewLevel.WATCHES_ID, view.initialRowId())) {
                assertFalse(view.openable(rowId), rowId);
            }
        }

        @Test
        @DisplayName("Enter on a plan that is not staged, an unknown plan, a register or nothing opens nothing")
        void toggleOpensNothing() {
            var before = rowIds();

            assertNull(view.toggle(RUNNING, "en"));
            assertNull(view.toggle(EpicViewLevel.PLAN_PREFIX + "no-such-plan", "en"));
            assertNull(view.toggle(EpicViewLevel.FINDINGS_ID, "en"));
            assertNull(view.toggle(null, "en"));

            assertEquals(before, rowIds());
        }

        @Test
        @DisplayName("Enter on an open workstream closes it and its plans leave the view")
        void workstreamCloses() {
            assertTrue(rowIds().contains(RUNNING));

            assertEquals(WS_1, view.toggle(WS_1, "en"));

            assertFalse(rowIds().contains(RUNNING), rowIds().toString());
            assertTrue(rowIds().contains(WS_1));
        }

        @Test
        @DisplayName("← on an open staged plan closes it and keeps it selected")
        void closesOpenPlan() {
            view.toggle(STAGED, "en");
            assertTrue(rowIds().stream().anyMatch(id -> id.endsWith("relay-reconnect-metrics:objective")));

            assertEquals(STAGED, view.closeRow(STAGED));

            assertFalse(rowIds().stream().anyMatch(id -> id.endsWith("relay-reconnect-metrics:objective")));
        }

        @Test
        @DisplayName("← on a closed plan goes to its workstream, on an unknown plan to the head")
        void closedPlanGoesUp() {
            assertEquals(WS_1, view.closeRow(RUNNING));
            assertEquals(view.initialRowId(), view.closeRow(EpicViewLevel.PLAN_PREFIX + "no-such-plan"));
        }

        @Test
        @DisplayName("← on an open section closes it, on a closed one goes to the head, on nothing stays")
        void closesSection() {
            view.toggle(EpicViewLevel.SOURCES_ID, "en");

            assertEquals(EpicViewLevel.SOURCES_ID, view.closeRow(EpicViewLevel.SOURCES_ID));
            assertEquals(view.initialRowId(), view.closeRow(EpicViewLevel.SOURCES_ID));
            assertNull(view.closeRow(null));
        }

        @Test
        @DisplayName("only a known plan row names a plan or a staged plan")
        void planLookups() {
            assertNull(view.planIdOf(EpicViewLevel.PLAN_PREFIX + "no-such-plan"));
            assertNull(view.planIdOf(null));
            assertFalse(view.isStagedPlanRow(null));
            assertFalse(view.isStagedPlanRow(EpicViewLevel.SOURCES_ID));
            assertFalse(view.isStagedPlanRow(EpicViewLevel.PLAN_PREFIX + "no-such-plan"));
            assertFalse(view.isStagedPlanRow(RUNNING));
        }

        @Test
        @DisplayName("x opens every workstream, section and staged plan")
        void expandAll() {
            view.toggle(WS_1, "en");

            view.expandAll();

            var text = text(view);
            assertTrue(rowIds().contains(RUNNING));
            assertTrue(text.contains("Objective     measure the reconnect"), text);
            assertTrue(text.contains("relay-reconnect-backoff  #211"), text);
            assertTrue(text.contains("the epic's own tasks"), text);
        }
    }

    @Test
    @DisplayName("a landing shows the analysis of its own plan's event, not of a plan whose id it begins")
    void landingAnalysis() throws Exception {
        var events = "\"events\":["
                            + "{\"at\":\"2026-10-16T12:10:00Z\",\"text\":\"relay-reconnect-backoff-v2 landed · analysis: other plan\"},"
                            + "{\"at\":\"2026-10-16T12:05:00Z\",\"text\":\"relay-reconnect-backoff landed · analysis: clean merge\"},"
                            + "{\"at\":\"2026-10-16T12:00:00Z\",\"text\":\"relay-reconnect-backoff\"}]}";
        var view = new EpicViewLevel(CLOCK, EpicResource.fromJson(EPIC.substring(0, EPIC.indexOf("\"events\":"))
                            + events));
        view.toggle(EpicViewLevel.LANDINGS_ID, "en");

        var landing = view.rows("en").stream()
                            .filter(row -> row.line().contains("relay-reconnect-backoff  #211")).findFirst().orElseThrow();

        assertTrue(landing.details() != null && landing.details().contains("clean merge"),
                            String.valueOf(landing.details()));
        assertFalse(landing.details().contains("other plan"), landing.details());
    }

    @Test
    @DisplayName("a landing without an analysis event shows no analysis")
    void landingWithoutAnalysis() throws Exception {
        var events = "\"events\":[{\"at\":\"2026-10-16T12:05:00Z\",\"text\":\"relay-reconnect-backoff landed\"}]}";
        var view = new EpicViewLevel(CLOCK, EpicResource.fromJson(EPIC.substring(0, EPIC.indexOf("\"events\":"))
                            + events));
        view.toggle(EpicViewLevel.LANDINGS_ID, "en");

        var landing = view.rows("en").stream()
                            .filter(row -> row.line().contains("relay-reconnect-backoff  #211")).findFirst().orElseThrow();

        assertNull(landing.details());
    }
}
