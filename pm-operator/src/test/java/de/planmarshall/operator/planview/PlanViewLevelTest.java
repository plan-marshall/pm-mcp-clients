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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiKeyRegistry;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("PlanViewLevel")
@EnableGeneratorController
class PlanViewLevelTest {

    private static final String TREE = """
                        {
                          "plan_id": "fix-relay",
                          "title": "Fix Relay Transport",
                          "project": {"project_id": "pm-mcp-clients", "display_name": "pm-mcp-clients"},
                          "epic": {"epic_id": "relay-hardening", "title": "relay-hardening"},
                          "current_phase": "execute",
                          "phase_state": "running",
                          "duration_seconds": 7800,
                          "pull_request_number": 214,
                          "needs_operator": false,
                          "tokens_so_far": {
                            "total": 412000, "input": 380000, "output": 32000,
                            "floor": true, "tasks_total": 4, "tasks_measured": 3,
                            "none_yet": false, "not_measured": false
                          },
                          "nodes": [
                            {"node_id": "init", "title": "phase init", "kind": "phase", "state": "done",
                             "run_count": 1, "current_run": 1, "duration_seconds": 120},
                            {"node_id": "execute", "title": "phase execute", "kind": "phase", "state": "running",
                             "run_count": 1, "current_run": 1, "duration_seconds": 1500,
                             "sub_nodes": [
                               {"node_id": "execute.envelope", "title": "execute.envelope", "kind": "tasks",
                                "state": "running", "run_count": 3, "current_run": 3, "duration_seconds": 360,
                                "leaf_tasks": [
                                  {"task_id": "TASK-001", "role": "implement", "harness": "claude",
                                   "model": "sonnet", "attempt": 1, "status": "done", "outcome": "success",
                                   "duration_seconds": 240, "tokens_so_far": 25000},
                                  {"task_id": "TASK-003", "role": "tester", "harness": "opencode",
                                   "model": "deepseek", "attempt": 2, "status": "running",
                                   "duration_seconds": 360, "tokens_so_far": 48000}
                                ]},
                               {"node_id": "remediation", "title": "sub-workflow remediation", "kind": "sub_workflow",
                                "state": "planned", "run_count": 0, "current_run": 0}
                             ]},
                            {"node_id": "finalize", "title": "phase finalize", "kind": "phase", "state": "planned"},
                            {"node_id": "refine", "title": "refine, outline, plan", "kind": "phase",
                             "state": "not_in_plan", "prune_reason": "other_lane"}
                          ],
                          "current_position_path": ["execute", "execute.envelope", "TASK-003"]
                        }
                        """;

    private static PlanViewLevel view() throws Exception {
        return new PlanViewLevel(ProcessTree.fromJson(TREE));
    }

    private static final String TREE_WITH_CHANGE = TREE.replace(
                        "\"current_position_path\"",
                        "\"change\": {\"files\": 12, \"insertions\": 340, \"deletions\": 27, \"unplanned\": 2},\n"
                                            + "  \"current_position_path\"");

    @Test
    @DisplayName("the plan view shows the size of change when the plan carries one and no line without")
    void changeSizeLine() throws Exception {
        var withChange = new PlanViewLevel(ProcessTree.fromJson(TREE_WITH_CHANGE));
        var line = withChange.rows("en").stream()
                            .filter(row -> PlanViewLevel.CHANGE_ROW_ID.equals(row.id()))
                            .map(TuiRow::line)
                            .findFirst()
                            .orElse("");
        assertAll(
                            () -> assertTrue(line.contains("change so far"), line),
                            () -> assertTrue(line.contains("12 files"), line),
                            () -> assertTrue(line.contains("+340"), line),
                            () -> assertTrue(line.contains("\u221227"), line),
                            () -> assertTrue(line.contains("2 unplanned"), line),
                            () -> assertFalse(ids(view()).contains(PlanViewLevel.CHANGE_ROW_ID)),
                            () -> assertTrue(germanChangeLine(withChange).contains("Änderung bisher"),
                                                germanChangeLine(withChange)));
    }

    private static String germanChangeLine(PlanViewLevel level) {
        return level.rows("de").stream()
                            .filter(row -> PlanViewLevel.CHANGE_ROW_ID.equals(row.id()))
                            .map(TuiRow::line)
                            .findFirst()
                            .orElse("");
    }

    @Test
    @DisplayName("a queued revision shows its line in en and de and goes when none is queued")
    void queuedRevisionRow() throws Exception {
        var queued = TREE.replace("\"current_position_path\"",
                            "\"queued_revision\": {\"chat_id\": \"chat-1\", \"turn_id\": \"turn-3\","
                                                + " \"subject\": {\"kind\": \"plan\", \"id\": \"fix-relay\"},"
                                                + " \"chat_open\": true, \"applies\": {\"key\": \"chat.applies.after_task\","
                                                + " \"args\": {\"task_id\": \"TASK-4\"}}},\n"
                                                + "  \"current_position_path\"");
        var level = new PlanViewLevel(ProcessTree.fromJson(queued));
        var en = level.rows("en").stream().filter(row -> PlanViewLevel.REVISION_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElse("");
        var de = level.rows("de").stream().filter(row -> PlanViewLevel.REVISION_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElse("");
        assertAll(
                            () -> assertTrue(en.contains("Revision from the chat queued \u00b7 applies after TASK-4"),
                                                en),
                            () -> assertTrue(en.contains("a actions"), en),
                            () -> assertTrue(de.contains("Revision aus dem Chat vorgemerkt \u00b7 gilt nach TASK-4"),
                                                de),
                            () -> assertFalse(ids(view()).contains(PlanViewLevel.REVISION_ROW_ID)));
    }

    @Test
    @DisplayName("a queued revision whose chat has ended names the decision it came from")
    void queuedRevisionOrigin() throws Exception {
        var line = revisionLine("""
                            {"chat_id": "chat-1", "turn_id": "turn-3",
                             "subject": {"kind": "decision", "id": "fix-relay/Q-016"},
                             "chat_open": false,
                             "applies": {"key": "chat.applies.after_task", "args": {"task_id": "TASK-4"}}}""");
        assertAll(
                            () -> assertTrue(line.contains(
                                                "Revision from the chat queued \u00b7 applies after TASK-4"), line),
                            () -> assertTrue(line.contains("from the chat of Q-016"), line),
                            () -> assertFalse(line.contains("a actions"), line));
    }

    @Test
    @DisplayName("a queued revision of a plan that starts again says when it applies")
    void queuedRevisionWhenThePlanStartsAgain() throws Exception {
        var line = revisionLine("""
                            {"chat_id": "chat-1", "turn_id": "turn-3",
                             "subject": {"kind": "plan", "id": "fix-relay"}, "chat_open": true,
                             "applies": {"key": "chat.applies.on_start", "args": {}}}""");
        assertAll(
                            () -> assertTrue(line.contains(
                                                                    "Revision from the chat queued \u00b7 applies when fix-relay starts again"),
                                                line),
                            () -> assertTrue(line.contains("a actions"), line));
    }

    @Test
    @DisplayName("a queued revision with no task bound is called just queued, never after null")
    void queuedRevisionUnscheduled() throws Exception {
        var line = revisionLine("""
                            {"chat_id": "chat-1", "turn_id": "turn-3",
                             "subject": {"kind": "plan", "id": "fix-relay"}, "chat_open": true,
                             "applies": {"key": "chat.applies.after_task", "args": {}}}""");
        assertAll(
                            () -> assertTrue(line.startsWith("Revision from the chat queued   a actions"), line),
                            () -> assertFalse(line.contains("null"), line));
    }

    @Test
    @DisplayName("a paused plan's queued revision prints the point the runtime names")
    void queuedRevisionOfAPausedPlan() throws Exception {
        var chatId = "chat-" + Generators.letterStrings(4, 8).next();
        var turnId = "T-" + Generators.letterStrings(4, 8).next();
        var paused = TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"paused\"")
                            .replace("\"current_position_path\"",
                                                "\"queued_revision\": {\"chat_id\": \"" + chatId + "\", \"turn_id\": \""
                                                                    + turnId + "\","
                                                                    + " \"subject\": {\"kind\": \"plan\", \"id\": \"fix-relay\"},"
                                                                    + " \"chat_open\": true, \"applies\": {\"key\": \"chat.applies.on_start\","
                                                                    + " \"args\": {}}},\n"
                                                                    + "  \"current_position_path\"");
        var line = new PlanViewLevel(ProcessTree.fromJson(paused)).rows("en").stream()
                            .filter(row -> PlanViewLevel.REVISION_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElse("");

        assertAll(
                            () -> assertTrue(line.contains("applies when fix-relay starts again"), line),
                            () -> assertTrue(line.contains("a actions"), line),
                            () -> assertFalse(line.contains("after TASK-4"), line));
    }

    @Test
    @DisplayName("a paused plan's revision that names a task boundary keeps it")
    void queuedRevisionOfAPausedPlanKeepsItsTaskBoundary() throws Exception {
        var chatId = "chat-" + Generators.letterStrings(4, 8).next();
        var turnId = "T-" + Generators.letterStrings(4, 8).next();
        var paused = TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"paused\"")
                            .replace("\"current_position_path\"",
                                                "\"queued_revision\": {\"chat_id\": \"" + chatId + "\", \"turn_id\": \""
                                                                    + turnId + "\","
                                                                    + " \"subject\": {\"kind\": \"plan\", \"id\": \"fix-relay\"},"
                                                                    + " \"chat_open\": true, \"applies\": {\"key\": \"chat.applies.after_task\","
                                                                    + " \"args\": {\"task_id\": \"TASK-4\"}}},\n"
                                                                    + "  \"current_position_path\"");
        var line = new PlanViewLevel(ProcessTree.fromJson(paused)).rows("en").stream()
                            .filter(row -> PlanViewLevel.REVISION_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElse("");

        // The runtime's point decides, not the plan's state (the old override would print on_start).
        assertAll(
                            () -> assertTrue(line.contains("applies after TASK-4"), line),
                            () -> assertFalse(line.contains("starts again"), line));
    }

    @Test
    @DisplayName("a queued revision refused or lapsed at the runtime leaves no row")
    void queuedRevisionRemoved() throws Exception {
        var chatId = "chat-" + Generators.letterStrings(4, 8).next();
        var turnId = "T-" + Generators.integers(1, 99).next();
        var taskId = "TASK-" + Generators.integers(1, 99).next();
        var queued = TREE.replace("\"current_position_path\"",
                            "\"queued_revision\": {\"chat_id\": \"" + chatId + "\", \"turn_id\": \"" + turnId + "\","
                                                + " \"subject\": {\"kind\": \"plan\", \"id\": \"fix-relay\"},"
                                                + " \"chat_open\": true, \"applies\": {\"key\": \"chat.applies.after_task\","
                                                + " \"args\": {\"task_id\": \"" + taskId + "\"}}},\n"
                                                + "  \"current_position_path\"");
        var level = new PlanViewLevel(ProcessTree.fromJson(queued));
        var before = ids(level).contains(PlanViewLevel.REVISION_ROW_ID);

        // The reload the level handles (OverviewFullScreenApp refreshes the plan view this way): the
        // runtime answered a tree whose revision was refused or lapsed, so the row goes with it.
        level.update(ProcessTree.fromJson(TREE));

        assertAll(
                            () -> assertTrue(before, "the revision row is there before the reload"),
                            () -> assertFalse(ids(level).contains(PlanViewLevel.REVISION_ROW_ID), ids(level).toString()),
                            () -> assertFalse(level.rows("en").stream().map(TuiRow::line)
                                                                    .anyMatch(line -> line.contains("Revision from the chat")),
                                                level.rows("en").toString()));
    }

    private static String revisionLine(String revisionJson) throws Exception {
        var queued = TREE.replace("\"current_position_path\"",
                            "\"queued_revision\": " + revisionJson + ",\n  \"current_position_path\"");
        return new PlanViewLevel(ProcessTree.fromJson(queued)).rows("en").stream()
                            .filter(row -> PlanViewLevel.REVISION_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElse("");
    }

    @Test
    @DisplayName("two days renders as 2 d in English and 2 T in German")
    void twoDaysRendersInBothLanguages() throws Exception {
        var twoDays = new PlanViewLevel(ProcessTree.fromJson(
                            TREE.replace("\"duration_seconds\": 7800", "\"duration_seconds\": 172800")));

        var enLine = twoDays.rows("en").getFirst().line();
        var deLine = twoDays.rows("de").getFirst().line();

        assertTrue(enLine.contains("2 d"), enLine);
        assertTrue(deLine.contains("2 T"), deLine);
    }

    @Test
    @DisplayName("no row repeats a fact of its own row or its details line (D2)")
    void noRowRepeatsAFact() throws Exception {
        var rows = view().rows("en");

        var doneTask = row(rows, "task:TASK-001");
        assertAll(
                            () -> assertEquals(1, occurrences(doneTask.line(), "done"), doneTask.line()),
                            () -> assertFalse(doneTask.line().contains("success"),
                                                "an implied success is not said again: " + doneTask.line()));

        var failed = new PlanViewLevel(ProcessTree.fromJson(TREE.replace(
                            "\"status\": \"done\", \"outcome\": \"success\"",
                            "\"status\": \"failed\", \"outcome\": \"failure\""))).rows("en");
        var failedTask = row(failed, "task:TASK-001");
        assertAll(
                            () -> assertEquals(1, occurrences(failedTask.line(), "failed"), failedTask.line()),
                            () -> assertFalse(failedTask.line().contains("failure"),
                                                "an implied failure is not said again: " + failedTask.line()));

        var envelope = row(rows, "node:execute.envelope");
        assertFalse(envelope.line().contains("tasks done"), envelope.line());
        var tasks = row(rows, "detail:execute.envelope:tasks");
        assertTrue(tasks.line().contains("1 of 2 tasks done"), tasks.line());
    }

    @Test
    @DisplayName("one task is counted in the singular (CR2-343)")
    void oneTaskIsSingular() {
        int done = Generators.integers(0, 1).next();

        assertAll(
                            () -> assertEquals(done + " of 1 task done", MessageCatalogue.format("en",
                                                "plan.leaf.tasks_done", Map.of("done", done, "total", 1))),
                            () -> assertEquals(done + " von 1 Aufgabe fertig", MessageCatalogue.format("de",
                                                "plan.leaf.tasks_done", Map.of("done", done, "total", 1))),
                            () -> assertEquals("1 of 2 tasks done", MessageCatalogue.format("en",
                                                "plan.leaf.tasks_done", Map.of("done", 1, "total", 2))),
                            () -> assertEquals(done + " of 1 task", MessageCatalogue.format("en",
                                                "overview.progress.tasks", Map.of("done", done, "total", 1))),
                            () -> assertEquals(done + " von 1 Aufgabe", MessageCatalogue.format("de",
                                                "overview.progress.tasks", Map.of("done", done, "total", 1))));
    }

    private static TuiRow row(List<TuiRow> rows, String id) {
        return rows.stream().filter(row -> id.equals(row.id())).findFirst().orElseThrow();
    }

    private static int occurrences(String text, String part) {
        int count = 0;
        int index = text.indexOf(part);
        while (index >= 0) {
            count++;
            index = text.indexOf(part, index + part.length());
        }
        return count;
    }

    private static List<String> ids(PlanViewLevel view) {
        return view.rows("en").stream().map(TuiRow::id).toList();
    }

    @Test
    @DisplayName("opens the path to the plan's current position and selects its running leaf")
    void opensCurrentPath() throws Exception {
        var view = view();
        var rows = view.rows("en");
        var text = rows.stream().map(TuiRow::line).collect(Collectors.joining("\n"));
        assertAll(
                            () -> assertEquals("task:TASK-003", view.initialRowId()),
                            () -> assertTrue(ids(view).contains("node:execute")),
                            () -> assertTrue(ids(view).contains("node:execute.envelope")),
                            () -> assertTrue(ids(view).contains("task:TASK-003")),
                            () -> assertTrue(text.contains("phase execute")),
                            () -> assertTrue(text.contains("execute.envelope")),
                            () -> assertTrue(text.contains("tester")),
                            () -> assertTrue(text.contains("run 3")),
                            () -> assertTrue(text.contains("1 of 2 tasks done"))
        );
    }

    @Test
    @DisplayName("a task off track carries its localized signal in the task facts")
    void taskOffTrackFact() throws Exception {
        var tree = TREE.replace("\"tokens_so_far\": 48000",
                            "\"tokens_so_far\": 48000, \"off_track\": {\"signal\": \"repeating\"}");
        var en = row(new PlanViewLevel(ProcessTree.fromJson(tree)).rows("en"), "task:TASK-003");
        var de = row(new PlanViewLevel(ProcessTree.fromJson(tree)).rows("de"), "task:TASK-003");

        assertAll(
                            () -> assertTrue(en.line().contains("off track: repeating"), en.line()),
                            () -> assertTrue(de.line().contains("vom Weg ab: wiederholend"), de.line())
        );
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"en, off track: repeating", "de, vom Weg ab: wiederholend"})
    @DisplayName("the signal of a task off track stands whole in its row at 80 columns (CR2-074)")
    void offTrackIsWholeAt80Columns(String locale, String signal) throws Exception {
        var tree = TREE.replace("\"tokens_so_far\": 48000",
                            "\"tokens_so_far\": 48000, \"duration_seconds\": 360, \"off_track\": {\"signal\": \"repeating\"}");

        var row = row(new PlanViewLevel(ProcessTree.fromJson(tree)).rows(locale), "task:TASK-003");

        var drawn = row.layout().compose(78, false).stream().map(TuiSegment::text).collect(Collectors.joining());
        assertTrue(drawn.contains(signal), drawn);
    }

    @ParameterizedTest(name = "a task {0} carries {1}")
    @CsvSource({"running, RUNNING", "executing, RUNNING", "done, DONE", "submitted, DONE"})
    @DisplayName("a task of a leaf carries the glyph of its status; one at work, executing, is running")
    void taskGlyphFollowsItsStatus(String status, NodeState expected) throws Exception {
        var view = new PlanViewLevel(ProcessTree.fromJson(TREE.replace("\"attempt\": 2, \"status\": \"running\"",
                            "\"attempt\": 2, \"status\": \"" + status + "\"")));

        var line = view.rows("en").stream().filter(row -> "task:TASK-003".equals(row.id())).map(TuiRow::line)
                            .findFirst().orElseThrow().strip();

        assertTrue(line.startsWith(Glyphs.stateGlyph(expected)), line);
    }

    @Test
    @DisplayName("the header carries the path from the project through the epic and the plan to the node")
    void breadcrumb() throws Exception {
        var view = view();
        assertEquals("pm-mcp-clients \u203a relay-hardening \u203a Fix Relay Transport \u203a execute.envelope",
                            view.breadcrumb("en", "node:execute.envelope"));
        assertEquals("pm-mcp-clients \u203a relay-hardening \u203a Fix Relay Transport \u203a Fix Relay Transport",
                            view.breadcrumb("en", "summary:plan"));
    }

    @Test
    @DisplayName("open and close walk the tree and the close of a closed node moves to its parent")
    void openAndClose() throws Exception {
        var view = view();
        assertTrue(view.closeRow("task:TASK-003").contains("node:execute.envelope"));
        assertNull(view.closeRow("node:execute.envelope"));
        assertTrue(ids(view).contains("node:execute.envelope"));
        assertFalse(ids(view).contains("task:TASK-003"));
        assertTrue(view.openRow("node:execute.envelope"));
        assertTrue(ids(view).contains("task:TASK-003"));
        assertNull(view.closeRow("node:init"));
    }

    @Test
    @DisplayName("open all opens every descendant of the selected node")
    void expandAll() throws Exception {
        var view = view();
        view.closeRow("node:execute.envelope");
        view.expandAll("node:execute");
        var ids = ids(view);
        assertTrue(ids.contains("node:execute.envelope"));
        assertTrue(ids.contains("task:TASK-003"));
        assertTrue(ids.contains("node:remediation"));
        assertTrue(ids.contains("node:finalize"));
    }

    @Test
    @DisplayName("where it is reopens the path and returns the active row")
    void whereItIs() throws Exception {
        var view = view();
        view.closeRow("node:execute.envelope");
        assertEquals("task:TASK-003", view.jumpToActive());
        assertTrue(ids(view).contains("task:TASK-003"));
    }

    @Test
    @DisplayName("n hides and shows the nodes not in this plan's lane")
    void notInPlanToggle() throws Exception {
        var view = view();
        assertTrue(ids(view).contains("node:refine"));
        assertTrue(view.rows("en").stream().map(TuiRow::line)
                                                .anyMatch(line -> line.contains("(the planning lane this plan did not take)")),
                            "the row names the reason in the words of the catalogue");
        view.toggleNonLane();
        assertFalse(ids(view).contains("node:refine"));
        view.toggleNonLane();
        assertTrue(ids(view).contains("node:refine"));
    }

    @Test
    @DisplayName("t shows and hides the token breakdown by phase and by role with coverage")
    void tokensToggle() throws Exception {
        var view = view();
        assertFalse(view.tokensVisible());
        view.toggleTokens();
        var text = view.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
        assertAll(
                            () -> assertTrue(view.tokensVisible()),
                            () -> assertTrue(text.contains("by phase")),
                            () -> assertTrue(text.contains("by role")),
                            () -> assertTrue(text.contains("tester")),
                            () -> assertTrue(text.contains("1 of 4 tasks not measured")),
                            () -> assertTrue(text.contains("\u2265") || text.contains("412 k"))
        );
        view.toggleTokens();
        assertFalse(view.rows("en").stream().anyMatch(row -> row.line().contains("by phase")));
    }

    @Test
    @DisplayName("a plan of an epic offers e; an ended plan offers c")
    void footerKeys() throws Exception {
        var view = view();
        assertTrue(footer(view, "en").contains("e epic"), footer(view, "en"));
        assertFalse(footer(view, "en").contains("c completion"), footer(view, "en"));
        var ended = new PlanViewLevel(ProcessTree.fromJson(TREE), new PlanViewLevel.EndedInfo("merged", "done", "2 d ago"));
        assertTrue(footer(ended, "en").contains("c completion"), footer(ended, "en"));
    }

    private static String footer(PlanViewLevel view, String locale) {
        var omitted = EnumSet.noneOf(TuiKeyAction.class);
        if (view.epicId() == null) {
            omitted.add(TuiKeyAction.EPIC);
        }
        if (!view.isEnded()) {
            omitted.add(TuiKeyAction.COMPLETION);
        }
        return TuiKeyRegistry.footer(TuiLevel.Kind.PLAN, locale, 0, omitted);
    }

    private static String summary(PlanViewLevel view) {
        return view.rows("en").stream().filter(row -> PlanViewLevel.SUMMARY_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("the summary of an ended plan without a time or a reason ends with its outcome alone")
    void endedSummaryWithoutTimeOrReason() throws Exception {
        var ended = new PlanViewLevel(ProcessTree.fromJson(TREE), new PlanViewLevel.EndedInfo("merged", "done", "2 d ago"));
        var bare = new PlanViewLevel(ProcessTree.fromJson(TREE), new PlanViewLevel.EndedInfo("abandoned", " ", null));

        assertTrue(summary(ended).endsWith("merged · 2 d ago · done"), summary(ended));
        assertTrue(summary(bare).endsWith("abandoned"), summary(bare));
    }

    @Test
    @DisplayName("the summary of a plan that waits says so, and leaves out a pull request and a time it has not")
    void waitingSummary() throws Exception {
        var tree = TREE.replace("\"needs_operator\": false", "\"needs_operator\": true")
                            .replace("\"duration_seconds\": 7800,", "\"duration_seconds\": 0,")
                            .replace("\"pull_request_number\": 214,", "");
        var line = summary(new PlanViewLevel(ProcessTree.fromJson(tree), "decision Q-009", null));

        assertTrue(line.endsWith("waits for decision Q-009"), line);
        assertFalse(line.contains("#214"), line);
        assertTrue(summary(view()).contains("#214"), summary(view()));
    }

    @Test
    @DisplayName("a plan of no epic leaves e out of the footer")
    void footerWithoutEpic() throws Exception {
        var tree = TREE.replaceAll("(?s),\\s*\"epic\": \\{[^}]*\\}", "");
        var view = new PlanViewLevel(ProcessTree.fromJson(tree));
        assertFalse(footer(view, "en").contains("e epic"), footer(view, "en"));
        assertNull(view.epicId());
    }


    @Test
    @DisplayName("a later process replaces the tree while the expansion and the path stay")
    void updatesTree() throws Exception {
        var view = view();
        var fresh = ProcessTree.fromJson(TREE.replace(
                            "\"current_position_path\": [\"execute\", \"execute.envelope\", \"TASK-003\"]",
                            "\"current_position_path\": [\"finalize\"]"));
        view.update(fresh);
        assertEquals("node:finalize", view.jumpToActive());
        assertTrue(ids(view).contains("node:execute.envelope"));
    }

    @Test
    @DisplayName("rows of a plan with no epic and no tokens still render the plan header")
    void noEpicNoTokens() throws Exception {
        var tree = """
                            {"plan_id":"docs-typo","title":"Docs",
                              "project":{"project_id":"pm-mcp-clients"},
                              "current_phase":"execute","phase_state":"running",
                              "tokens_so_far":{"total":0,"input":0,"output":0,"none_yet":true},
                              "nodes":[{"node_id":"execute","title":"phase execute","kind":"phase",
                                        "state":"running"}],
                              "current_position_path":["execute"]}
                            """;
        var view = new PlanViewLevel(ProcessTree.fromJson(tree));
        var text = view.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
        assertAll(
                            () -> assertTrue(text.contains("none yet"), text),
                            () -> assertTrue(view.breadcrumb("en", "node:execute").contains("Docs")),
                            () -> assertFalse(footer(view, "en").contains("e epic"))
        );
    }

    @Test
    @DisplayName("unknown, summary and null rows are not tasks, nodes, or waits")
    void lookups() throws Exception {
        var view = view();
        assertAll(
                            () -> assertNull(view.taskIdOf(null)),
                            () -> assertNull(view.taskIdOf("node:execute")),
                            () -> assertNull(view.taskIdOf("task:UNKNOWN")),
                            () -> assertNull(view.waitingPlanOf(null)),
                            () -> assertNull(view.waitingPlanOf("task:TASK-003")),
                            () -> assertNull(view.waitingPlanOf("node:unknown")),
                            () -> assertNull(view.closeRow(null)),
                            () -> assertNull(view.closeRow("summary:plan")),
                            () -> assertNull(view.nodeIdOfTask("UNKNOWN"))
        );
    }

    @Test
    @DisplayName("open all without a selection opens the whole tree")
    void expandAllWithoutSelection() throws Exception {
        var view = view();
        view.closeRow("node:execute.envelope");
        view.expandAll(null);
        assertTrue(ids(view).contains("task:TASK-001"));
    }

    @Test
    @DisplayName("a leaf job renders its kind, status, duration and an outcome its state does not imply")
    void leafJob() throws Exception {
        var tree = TREE.replace("\"node_id\": \"finalize\", \"title\": \"phase finalize\", \"kind\": \"phase\", \"state\": \"planned\"",
                            "\"node_id\": \"finalize\", \"title\": \"phase finalize\", \"kind\": \"phase\", \"state\": \"running\","
                                                + " \"leaf_job\": {\"kind\": \"compile\", \"status\": \"done\", \"outcome\": \"failure\","
                                                + " \"duration_seconds\": 45}");
        var view = new PlanViewLevel(ProcessTree.fromJson(tree));
        view.expandAll(null);
        var text = view.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
        assertAll(
                            () -> assertTrue(text.contains("compile"), text),
                            () -> assertTrue(text.contains("failure"),
                                                "a failure beside done is not implied and keeps its word: " + text),
                            () -> assertFalse(text.contains("success"), text));
    }

    @Test
    @DisplayName("an ended plan's summary names the outcome, the time and the reason")
    void endedSummary() throws Exception {
        var view = new PlanViewLevel(ProcessTree.fromJson(TREE),
                            new PlanViewLevel.EndedInfo("cancelled", "replaced", "2 d ago"));
        var text = view.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
        assertAll(
                            () -> assertTrue(text.contains("cancelled"), text),
                            () -> assertTrue(text.contains("2 d ago"), text),
                            () -> assertTrue(text.contains("replaced"), text),
                            () -> assertFalse(text.contains("tokens so far"), text)
        );
    }

    @Test
    @DisplayName("a waiting node names its plan for the decision hand-off")
    void waitingNode() throws Exception {
        var tree = TREE.replace("\"state\": \"running\", \"run_count\": 3", "\"state\": \"waiting_for_operator\", \"run_count\": 3");
        var view = new PlanViewLevel(ProcessTree.fromJson(tree));
        assertEquals("fix-relay", view.waitingPlanOf("node:execute.envelope"));
        assertNull(view.waitingPlanOf("node:execute"));
        assertEquals("execute.envelope", view.nodeIdOfTask("TASK-003"));
        assertNotNull(view.taskIdOf("task:TASK-003"));
    }

    @Test
    @DisplayName("a node that names what it waits for names its plan for the hand-off")
    void nodeWaitsFor() throws Exception {
        var tree = TREE.replace("\"node_id\": \"finalize\", \"title\": \"phase finalize\", \"kind\": \"phase\", \"state\": \"planned\"",
                            "\"node_id\": \"finalize\", \"title\": \"phase finalize\", \"kind\": \"phase\", \"state\": \"planned\","
                                                + " \"waits_for\": \"the review\"");
        var view = new PlanViewLevel(ProcessTree.fromJson(tree));

        assertEquals("fix-relay", view.waitingPlanOf("node:finalize"));
        assertNull(view.waitingPlanOf("node:init"));
    }

    @Nested
    @DisplayName("w finds where the plan is")
    class WhereItIs {

        private static final String PATH = "\"current_position_path\": [\"execute\", \"execute.envelope\", \"TASK-003\"]";

        private PlanViewLevel view(String tree) throws Exception {
            return new PlanViewLevel(ProcessTree.fromJson(tree));
        }

        @Test
        @DisplayName("a path that ends at a node selects the node and opens it")
        void pathEndsAtNode() throws Exception {
            var view = view(TREE.replace(PATH, "\"current_position_path\": [\"execute\", \"execute.envelope\"]"));
            view.closeRow("node:execute");

            assertEquals("node:execute.envelope", view.jumpToActive());

            assertTrue(ids(view).contains("task:TASK-003"));
        }

        @Test
        @DisplayName("without a path the running node is where the plan is, and it opens")
        void runningNodeWithoutPath() throws Exception {
            var view = view(TREE.replace(PATH, "\"current_position_path\": []"));
            view.closeRow("node:execute");

            assertEquals("node:execute", view.jumpToActive());

            assertTrue(ids(view).contains("node:execute.envelope"));
        }

        @Test
        @DisplayName("a path of ids the tree does not hold falls back to the running node")
        void unknownPath() throws Exception {
            var view = view(TREE.replace(PATH, "\"current_position_path\": [\"gone\", \"TASK-999\"]"));

            assertEquals("node:execute", view.jumpToActive());
        }

        @Test
        @DisplayName("with nothing running the first node is where the plan is, and without nodes the summary")
        void nothingRunning() throws Exception {
            var idle = TREE.replace(PATH, "\"current_position_path\": []").replace("\"state\": \"running\"",
                                "\"state\": \"done\"");
            assertEquals("node:init", view(idle).jumpToActive());

            var empty = idle.substring(0, idle.indexOf("\"nodes\": [")) + "\"nodes\": [], \"current_position_path\": []}";
            var emptyView = view(empty);
            assertEquals(emptyView.rows("en").getFirst().id(), emptyView.jumpToActive());
        }
    }

    @Test
    @DisplayName("Enter on a node without children, a task, an unknown node or nothing changes nothing")
    void openRowChangesNothing() throws Exception {
        var view = view();
        var before = ids(view);

        assertFalse(view.openRow("node:init"));
        assertFalse(view.openRow("task:TASK-003"));
        assertFalse(view.openRow("node:unknown"));
        assertFalse(view.openRow(null));

        assertEquals(before, ids(view));
    }

    @Test
    @DisplayName("← on a task the tree does not hold has no parent to go to")
    void closeUnknownTask() throws Exception {
        assertNull(view().closeRow("task:UNKNOWN"));
    }

    @Test
    @DisplayName("x on a row that is no node of the tree opens the whole tree")
    void expandAllFromUnknownRow() throws Exception {
        var view = view();
        view.closeRow("node:execute.envelope");

        view.expandAll(Generators.fixedValues("node:unknown", "task:TASK-003", "summary:plan").next());

        assertTrue(ids(view).contains("task:TASK-001"));
        assertTrue(ids(view).contains("node:remediation"));
    }

    @Test
    @DisplayName("the plan line names what a waiting plan waits for, once, and selects the waiting phase")
    void waitingPlanLineAndSelection() throws Exception {
        var tree = """
                            {"plan_id":"drop-legacy-api","title":"Drop the legacy endpoints",
                              "project":{"project_id":"pm-mcp-clients"},
                              "current_phase":"finalize","phase_state":"waiting_for_you",
                              "needs_operator":true,
                              "nodes":[
                                {"node_id":"init","title":"phase init","kind":"phase","state":"done"},
                                {"node_id":"finalize","title":"phase finalize","kind":"phase",
                                 "state":"waiting_for_operator","waits_for":"decision Q-009"}],
                              "current_position_path":[]}
                            """;
        var view = new PlanViewLevel(ProcessTree.fromJson(tree), "decision Q-009", null);
        var line = view.rows("en").stream().filter(row -> PlanViewLevel.SUMMARY_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElse("");
        assertAll(
                            () -> assertTrue(line.contains("waits for decision Q-009"), line),
                            () -> assertFalse(line.contains("waiting for you \u00b7 waits for you"), line),
                            () -> assertEquals("node:finalize", view.initialRowId()));
    }

    @Test
    @DisplayName("the plan line of a held plan names its hold built from the production hold record")
    void heldPlanLineNamesHold() throws Exception {
        var tree = TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"held\"");
        var hold = HoldRecord.fromMap(JsonTree.asObject(JsonTree.parse("""
                            {"hold_id":"h-1","subject_id":"fix-relay","subject_kind":"plan",
                             "kind":"condition","cause":"waiting for the base",
                             "attempts":1,"acts":["release"]}
                            """)));
        var holdText = OverviewFormatting.holdText("en", hold);
        var view = new PlanViewLevel(ProcessTree.fromJson(tree), null, holdText);
        var line = view.rows("en").stream().filter(row -> PlanViewLevel.SUMMARY_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElse("");
        var unknownKind = new HoldRecord("h-2", "fix-relay", "plan", "mystery", "cause", 1, null, null, null,
                            null, null, null, List.of(), null, null, null, null);
        assertAll(
                            () -> assertTrue(holdText.contains("holds: a condition"), String.valueOf(holdText)),
                            () -> assertTrue(line.contains("holds: a condition"), line),
                            () -> assertEquals("holds: mystery", OverviewFormatting.holdText("en", unknownKind)),
                            () -> assertNull(OverviewFormatting.holdText("en", null)));
    }

    @Test
    @DisplayName("a live update replaces and clears the waits-for and hold summary details")
    void updateRefreshesWaitsAndHold() throws Exception {
        var view = new PlanViewLevel(ProcessTree.fromJson(TREE), "decision Q-009", "holds: a condition");
        var old = summaryLine(view);
        view.update(ProcessTree.fromJson(TREE), null, null);
        var cleared = summaryLine(view);
        view.update(ProcessTree.fromJson(TREE), "needs a fix", "holds: a resource");

        assertAll(
                            () -> assertTrue(old.contains("holds: a condition"), old),
                            () -> assertFalse(cleared.contains("holds:"), cleared),
                            () -> assertFalse(cleared.contains("decision Q-009"), cleared),
                            () -> assertTrue(summaryLine(view).contains("needs a fix"), summaryLine(view)),
                            () -> assertTrue(summaryLine(view).contains("holds: a resource"), summaryLine(view))
        );
    }

    private static String summaryLine(PlanViewLevel view) {
        return view.rows("en").stream().filter(row -> PlanViewLevel.SUMMARY_ROW_ID.equals(row.id()))
                            .map(TuiRow::line).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("the fallback selection opens every closed ancestor above the waiting leaf")
    void fallbackSelectionExpandsAncestors() throws Exception {
        var tree = """
                            {"plan_id":"deep-plan","title":"Deep Plan",
                              "project":{"project_id":"pm-mcp-clients"},
                              "current_phase":"execute","phase_state":"waiting_for_you","needs_operator":true,
                              "nodes":[{"node_id":"execute","title":"phase execute","kind":"phase","state":"running",
                                "sub_nodes":[{"node_id":"sub","title":"sub workflow","kind":"sub_workflow",
                                  "state":"running","sub_nodes":[{"node_id":"leaf","title":"leaf","kind":"tasks",
                                    "state":"waiting_for_operator"}]}]}],
                              "current_position_path":[]}
                            """;
        var view = new PlanViewLevel(ProcessTree.fromJson(tree));

        assertAll(
                            () -> assertEquals("node:leaf", view.initialRowId()),
                            () -> assertTrue(ids(view).contains("node:leaf"), ids(view).toString()),
                            () -> assertTrue(ids(view).contains("node:sub"), ids(view).toString())
        );
    }

    @Test
    @DisplayName("a task lookup returns the leaf task's wire status")
    void taskStatusOfLeafTask() throws Exception {
        var view = view();
        assertAll(
                            () -> assertEquals("done", view.taskStatusOf("TASK-001")),
                            () -> assertEquals("running", view.taskStatusOf("TASK-003")),
                            () -> assertNull(view.taskStatusOf("UNKNOWN"))
        );
    }
}
