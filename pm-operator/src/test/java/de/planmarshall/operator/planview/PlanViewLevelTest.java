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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.time.PlanResource;
import de.planmarshall.api.time.TimeGroup;
import de.planmarshall.operator.planview.PlanViewLevel.EndedInfo;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiHead;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests {@link PlanViewLevel}: the head above the route, the route with what is done folded, and what the
 * operator opens and folds in it ({@code doc/design/terminal-client/16-plan-view.adoc#full-screen}).
 */
@DisplayName("PlanViewLevel")
@EnableGeneratorController
class PlanViewLevelTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);

    private static final String POSITION = "\"current_position_path\": [\"execute\", \"execute.envelope\", \"TASK-004\"]";

    private static final String TREE = """
                        {
                          "plan_id": "fix-relay",
                          "title": "Fix Relay Transport",
                          "project": {"project_id": "pm-mcp-clients", "display_name": "pm-mcp-clients"},
                          "epic": {"epic_id": "relay-hardening", "title": "Relay Hardening"},
                          "current_phase": "execute",
                          "phase_state": "running",
                          "needs_operator": false,
                          "duration_seconds": 7800,
                          "pull_request_number": 214,
                          "pull_request_url": "https://github.com/plan-marshall/pm-mcp-clients/pull/214",
                          "tokens_so_far": {
                            "total": 412000, "input": 380000, "output": 32000,
                            "floor": true, "tasks_total": 4, "tasks_measured": 3,
                            "none_yet": false, "not_measured": false
                          },
                          "nodes": [
                            {"node_id": "init", "title": "phase init", "kind": "phase", "state": "done",
                             "run_count": 1, "current_run": 1, "duration_seconds": 120},
                            {"node_id": "refine", "title": "phase refine", "kind": "phase", "state": "done",
                             "run_count": 1, "current_run": 1, "duration_seconds": 840, "sub_nodes": [
                               {"node_id": "refine.read", "title": "Read the sources", "kind": "state", "state": "done",
                                "run_count": 1, "current_run": 1, "duration_seconds": 600},
                               {"node_id": "refine.note", "title": "Write the note", "kind": "state", "state": "done",
                                "run_count": 1, "current_run": 1, "duration_seconds": 2}]},
                            {"node_id": "execute", "title": "phase execute", "kind": "phase", "state": "running",
                             "run_count": 1, "current_run": 1, "duration_seconds": 1500,
                             "sub_nodes": [
                               {"node_id": "execute.envelope", "title": "Execute the envelope", "kind": "tasks",
                                "state": "running", "run_count": 3, "current_run": 3, "duration_seconds": 360,
                                "leaf_tasks": [
                                  {"task_id": "TASK-001", "role": "implement", "harness": "claude",
                                   "model": "sonnet", "attempt": 1, "status": "done", "outcome": "success",
                                   "duration_seconds": 240, "tokens_so_far": 25000},
                                  {"task_id": "TASK-002", "role": "implement", "harness": "claude",
                                   "model": "sonnet", "attempt": 1, "status": "done", "outcome": "success",
                                   "duration_seconds": 180, "tokens_so_far": 20000},
                                  {"task_id": "TASK-004", "role": "tester", "harness": "opencode",
                                   "model": "deepseek", "attempt": 2, "status": "running",
                                   "duration_seconds": 360, "tokens_so_far": 48000},
                                  {"task_id": "TASK-005", "role": "implement", "harness": "claude",
                                   "model": "sonnet", "attempt": 1, "status": "planned",
                                   "duration_seconds": 0, "tokens_so_far": 0}
                                ]},
                               {"node_id": "remediation", "title": "CI failure", "kind": "sub_workflow",
                                "state": "planned", "run_count": 0, "current_run": 0}
                             ]},
                            {"node_id": "finalize", "title": "phase finalize", "kind": "phase", "state": "planned"},
                            {"node_id": "sanity", "title": "phase sanity-check", "kind": "phase",
                             "state": "not_in_plan", "prune_reason": "other_lane"}
                          ],
                          "current_position_path": ["execute", "execute.envelope", "TASK-004"]
                        }
                        """;

    private static PlanViewLevel view() throws Exception {
        return view(TREE);
    }

    private static PlanViewLevel view(String tree) throws Exception {
        return view(tree, null, PlanFacts.NONE);
    }

    private static PlanViewLevel view(String tree, @Nullable EndedInfo ended, PlanFacts facts) throws Exception {
        return new PlanViewLevel(ProcessTree.fromJson(tree), ended, facts, CLOCK, false);
    }

    /** What the runtime says of the plan's time: where the plan is now, and what it waits for. */
    private static PlanFacts facts(String nodeId, String waits, PlanFacts.@Nullable Asked asked) throws Exception {
        return factsNow("\"waits\": [" + waits + "]", nodeId, asked, false);
    }

    private static PlanFacts factsNow(String now, String nodeId, PlanFacts.@Nullable Asked asked, boolean overdue) throws Exception {
        return new PlanFacts(PlanResource.fromJson("""
                            {"plan_id": "fix-relay", "phase_entered_at": "2026-10-20T11:00:00Z",
                             "time": {"started_at": "2026-10-20T08:05:00Z", "as_of": "2026-10-20T12:00:00Z",
                               "total_seconds": 14100,
                               "now": {"node_id": "%s", "entered_at": "2026-10-20T11:30:00Z", %s},
                               "split": [], "reasons": [], "phases": []}}
                            """.formatted(nodeId, now)), CLOCK.instant(), asked, null, overdue);
    }

    private static List<String> drawn(PlanViewLevel view, String locale) {
        return view.rows(locale).stream().map(row -> line(row, 78)).toList();
    }

    private static String line(TuiRow row, int columns) {
        var segments = row.layout() == null ? row.segments() : row.layout().compose(columns, false);
        return segments.stream().map(TuiSegment::text).collect(Collectors.joining()).stripTrailing();
    }

    /** A line of the route with its time at the right end of 78 columns. */
    private static String at(String text, String time) {
        return text + " ".repeat(78 - text.length() - time.length()) + time;
    }

    private static List<String> head(PlanViewLevel view, String locale, int columns) {
        return view.head(locale, columns).lines().stream().map(line -> line.segments().stream().map(TuiSegment::text)
                            .collect(Collectors.joining()) + (line.right().isEmpty() ? "" : " | " + line.right())).toList();
    }

    private static List<String> ids(PlanViewLevel view) {
        return view.rows("en").stream().map(TuiRow::id).toList();
    }

    private static TuiRow row(PlanViewLevel view, String locale, String id) {
        return view.rows(locale).stream().filter(row -> id.equals(row.id())).findFirst().orElseThrow();
    }

    @Nested
    @DisplayName("the route")
    class Route {

        @Test
        @DisplayName("folds what is done, opens where the plan is, and has the time at the right end (DR-22, DR-31)")
        void foldsWhatIsDone() throws Exception {
            assertEquals(List.of(
                                at("\u2713 init and refine", "16 min"),
                                at("\u25b6 execute  2 of 4 tasks", "25 min"),
                                at("  \u2713 2 tasks done", "7 min"),
                                at("  \u25b6 TASK-004 tester", "6 min"),
                                "  \u25cb TASK-005 implement",
                                "  \u25cb 1 step not reached",
                                "\u25cb finalize",
                                "\u25b8 All steps, in the order of the process"), drawn(view(), "en"));
        }

        @ParameterizedTest
        @CsvSource({"2026-10-20T11:20:00Z, 40 min", "2026-10-20T13:10:00Z, 25 min"})
        @DisplayName("says how long the plan is in its phase; a beginning after the reading leaves the phase's own time")
        void presentPhaseTime(String entered, String time) throws Exception {
            var facts = new PlanFacts(PlanResource.fromJson("""
                                {"plan_id": "fix-relay", "phase_entered_at": "%s",
                                 "time": {"started_at": "2026-10-20T08:05:00Z", "as_of": "2026-10-20T12:00:00Z",
                                   "total_seconds": 14100, "split": [], "reasons": [], "phases": []}}
                                """.formatted(entered)), CLOCK.instant(), null, null, false);

            assertEquals(at("\u25b6 execute  2 of 4 tasks", time), drawn(view(TREE, null, facts), "en").get(1));
        }

        @Test
        @DisplayName("speaks German in every word of its own")
        void german() throws Exception {
            assertEquals(List.of(
                                at("\u2713 init und refine", "16 min"),
                                at("\u25b6 execute  2 von 4 Aufgaben", "25 min"),
                                at("  \u2713 2 Aufgaben fertig", "7 min"),
                                at("  \u25b6 TASK-004 tester", "6 min"),
                                "  \u25cb TASK-005 implement",
                                "  \u25cb 1 Schritt nicht erreicht",
                                "\u25cb finalize",
                                "\u25b8 Alle Schritte, in der Reihenfolge des Prozesses"), drawn(view(), "de"));
        }

        @Test
        @DisplayName("says each of several waits on a line of its own, below the phase that waits (DR-07, DR-10)")
        void severalWaits() throws Exception {
            var view = view(TREE, null, facts("execute.envelope", WAITS, null));

            assertEquals(List.of(
                                at("\u2713 init and refine", "16 min"),
                                at("\u25b6 execute  2 of 4 tasks", "1 h"),
                                at("  \u2713 2 tasks done", "7 min"),
                                at("  \u25b6 TASK-004 tester", "6 min"),
                                "  \u25cb TASK-005 implement",
                                "  \u25cb 1 step not reached",
                                at("  \u2197 CI of #214  expected 15 min", "30 min"),
                                at("  \u2197 reviewer CodeRabbit", "20 min"),
                                "\u25cb finalize",
                                "\u25b8 All steps, in the order of the process"), drawn(view, "en"));
        }

        @Test
        @DisplayName("opens planning to its phases, and a phase to its steps that took longer than five seconds")
        void opensPlanning() throws Exception {
            var view = view();

            assertTrue(view.openRow("route:planning"));
            assertTrue(view.openRow("node:refine"));

            var ids = ids(view);
            assertAll(
                                () -> assertTrue(ids.containsAll(List.of("node:init", "node:refine", "node:refine.read")), ids.toString()),
                                () -> assertFalse(ids.contains("node:refine.note"), ids.toString()));
        }

        @Test
        @DisplayName("Space shows the worker of a task below it, and Space again hides it")
        void taskDetail() throws Exception {
            var view = view();

            assertTrue(view.toggleFoldRow("task:TASK-004"));
            assertEquals("        tester \u00b7 opencode deepseek \u00b7 attempt 2 \u00b7 tokens 48 k",
                                row(view, "en", "detail:task:TASK-004").line());

            assertTrue(view.toggleFoldRow("task:TASK-004"));
            assertFalse(ids(view).contains("detail:task:TASK-004"));
        }

        @ParameterizedTest(name = "a task {0} carries {1}")
        @CsvSource({"running, RUNNING", "executing, RUNNING", "done, DONE", "submitted, DONE", "failed, FAILED"})
        @DisplayName("gives a task the sign of its status; one at work, executing, is running")
        void taskSignFollowsItsStatus(String status, NodeState expected) throws Exception {
            var view = view(TREE.replace("\"attempt\": 2, \"status\": \"running\"", "\"attempt\": 2, \"status\": \"" + status + "\""));
            view.expandAll(null);

            var line = line(row(view, "en", "task:TASK-004"), 78).strip();

            assertTrue(line.startsWith(Glyphs.stateGlyph(expected)), line);
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"en, off track: repeating", "de, vom Weg ab: wiederholend"})
        @DisplayName("says the signal of a task off track whole at 80 columns (CR2-074)")
        void offTrackIsWholeAt80Columns(String locale, String signal) throws Exception {
            var view = view(TREE.replace("\"tokens_so_far\": 48000",
                                "\"tokens_so_far\": 48000, \"off_track\": {\"signal\": \"repeating\"}"));

            var line = line(row(view, locale, "task:TASK-004"), 78);

            assertTrue(line.contains(signal), line);
        }

        @Test
        @DisplayName("says an outcome only where the state does not say it (D2)")
        void outcomes() throws Exception {
            var failed = view(TREE.replace("\"attempt\": 2, \"status\": \"running\"",
                                "\"attempt\": 2, \"status\": \"failed\", \"outcome\": \"failure\""));
            var odd = view(TREE.replace("\"attempt\": 2, \"status\": \"running\"",
                                "\"attempt\": 2, \"status\": \"failed\", \"outcome\": \"success\""));

            assertAll(
                                () -> assertFalse(line(row(failed, "en", "task:TASK-004"), 78).contains("failure")),
                                () -> assertTrue(line(row(odd, "en", "task:TASK-004"), 78).contains("success")));
        }

        @Test
        @DisplayName("has a running job on a line of its own")
        void runningJob() throws Exception {
            var view = view(TREE.replace("\"title\": \"phase execute\", \"kind\": \"phase\", \"state\": \"running\",",
                                "\"title\": \"phase execute\", \"kind\": \"phase\", \"state\": \"running\","
                                                    + " \"leaf_job\": {\"kind\": \"compile\", \"status\": \"running\","
                                                    + " \"duration_seconds\": 45},"));

            var line = line(row(view, "en", "job:execute"), 78);

            assertAll(
                                () -> assertTrue(line.contains("compile"), line),
                                () -> assertTrue(line.endsWith("45 s"), line));
        }

        @Test
        @DisplayName("has a line of its own for the job of each entry of a phase")
        void jobsOfSeveralEntries() throws Exception {
            var job = " \"leaf_job\": {\"kind\": \"compile\", \"status\": \"running\", \"duration_seconds\": 45}";
            var ids = ids(view(TREE.replace("\"title\": \"phase execute\",", "\"title\": \"phase execute\"," + job + ",")
                                .replace("{\"node_id\": \"finalize\"", "{\"node_id\": \"execute.again\", \"title\": \"phase execute\","
                                                    + " \"kind\": \"phase\", \"state\": \"running\"," + job + "}, {\"node_id\": \"finalize\"")));

            assertEquals(List.of("job:execute", "job:execute.again"), ids.stream().filter(id -> id.startsWith("job:")).toList());
        }

        @ParameterizedTest(name = "a wait for {0} gives TASK-004 {1}")
        @CsvSource({"TASK-004, 30 min", "TASK-0041, 6 min"})
        @DisplayName("a running task takes its time from the wait for it, never from one for a task of a longer number")
        void timeOfTheTasksOwnWait(String task, String time) throws Exception {
            var wait = "{\"group\": \"models\", \"reason\": \"x\", \"since\": \"2026-10-20T11:30:00Z\", \"subject\": {\"kind\": \"task\","
                                + " \"address\": \"/api/v1/plans/fix-relay/tasks/" + task + "\", \"label\": \"" + task + "\"}}";

            var line = line(row(view(TREE, null, facts("execute.envelope", wait, null)), "en", "task:TASK-004"), 78);

            assertEquals(at("  \u25b6 TASK-004 tester", time), line);
        }

        @Test
        @DisplayName("a task the phase names beside its step stands and counts once")
        void taskOfThePhaseAndItsStep() throws Exception {
            var view = view(TREE.replace("\"run_count\": 1, \"current_run\": 1, \"duration_seconds\": 1500,",
                                "\"run_count\": 1, \"current_run\": 1, \"duration_seconds\": 1500, \"leaf_tasks\": [{\"task_id\": \"TASK-004\","
                                                    + " \"role\": \"tester\", \"harness\": \"opencode\", \"model\": \"deepseek\", \"attempt\": 2,"
                                                    + " \"status\": \"running\", \"duration_seconds\": 360, \"tokens_so_far\": 48000}],"));

            assertAll(
                                () -> assertEquals(at("\u25b6 execute  2 of 4 tasks", "25 min"), drawn(view, "en").get(1)),
                                () -> assertEquals(1, ids(view).stream().filter("task:TASK-004"::equals).count(), ids(view).toString()));
        }

        @ParameterizedTest(name = "the other step is {0}")
        @ValueSource(strings = {"done", "failed"})
        @DisplayName("a task two steps hold stands in the step at work, and the other one still only holds tasks")
        void taskOfTwoSteps(String state) throws Exception {
            var view = view(TREE.replace("{\"node_id\": \"execute.envelope\"", "{\"node_id\": \"execute.repair\", \"title\": \"Repair\","
                                + " \"kind\": \"tasks\", \"state\": \"" + state + "\", \"run_count\": 1, \"current_run\": 1, \"duration_seconds\": 60,"
                                + " \"leaf_tasks\": [{\"task_id\": \"TASK-004\", \"role\": \"tester\", \"harness\": \"opencode\","
                                + " \"model\": \"deepseek\", \"attempt\": 2, \"status\": \"running\", \"duration_seconds\": 360,"
                                + " \"tokens_so_far\": 48000}]}, {\"node_id\": \"execute.envelope\""));
            var route = drawn(view, "en");
            var place = view.openAllSteps();

            var all = ids(view);

            assertAll(
                                () -> assertEquals(drawn(view(), "en"), route),
                                () -> assertEquals("task:TASK-004", place),
                                () -> assertEquals(1, all.stream().filter("task:TASK-004"::equals).count(), all.toString()),
                                () -> assertTrue(all.indexOf("task:TASK-004") > all.indexOf("node:execute.envelope"), all.toString()));
        }

        private static final String WAITS = """
                            {"group": "external", "reason": "ci", "since": "2026-10-20T11:30:00Z", "expected_seconds": 900,
                             "subject": {"kind": "pr", "address": "https://github.com/plan-marshall/pm-mcp-clients/pull/214",
                                         "label": "CI of #214"}},
                            {"group": "external", "reason": "review_bot_window", "since": "2026-10-20T11:40:00Z",
                             "subject": {"kind": "reviewer", "label": "CodeRabbit"}}""";

        @Test
        @DisplayName("names in the head all a plan waits for at once")
        void severalWaitsInTheHead() throws Exception {
            var view = view(TREE, null, facts("execute.envelope", WAITS, null));

            assertEquals(List.of(
                                "\u2197 Waits for CI and reviews  30 min \u00b7 expected 15 min",
                                "  CI of #214, reviewer CodeRabbit",
                                "  execute 2/4 \u00b7 started 08:05 \u00b7 3 h 55 min in all \u00b7 #214"), head(view, "en", 80));
            assertEquals(List.of(
                                "\u2197 Wartet auf CI und Reviews  30 min \u00b7 erwartet 15 min",
                                "  CI von #214, Reviewer CodeRabbit",
                                "  execute 2/4 \u00b7 gestartet 08:05 \u00b7 insgesamt 3 h 55 min \u00b7 #214"), head(view, "de", 80));
        }
    }

    @Nested
    @DisplayName("what is open and where the plan is")
    class OpenAndFold {

        private static String withSteps(String workState, String path) {
            return TREE.replace("{\"node_id\": \"remediation\"", """
                                {"node_id": "execute.check", "title": "Check", "kind": "state", "state": "failed",
                                 "run_count": 1, "current_run": 1, "duration_seconds": 30, "sub_nodes": [
                                   {"node_id": "execute.check.log", "title": "Log", "kind": "state", "state": "planned"}]},
                                {"node_id": "execute.work", "title": "Work", "kind": "state", "state": "%s",
                                 "run_count": 1, "current_run": 1, "duration_seconds": 60},
                                {"node_id": "remediation\"""".formatted(workState))
                                .replace("\"execute\", \"execute.envelope\", \"TASK-004\"", path);
        }

        @Test
        @DisplayName("the plan is on its path: a step that failed before it is folded and not where the plan is")
        void failedStepIsNoPosition() throws Exception {
            var view = view(withSteps("running", "\"execute\", \"execute.work\""));

            assertAll(
                                () -> assertEquals("node:execute.work", view.initialRowId()),
                                () -> assertTrue(ids(view).contains("node:execute.check"), ids(view).toString()),
                                () -> assertFalse(ids(view).contains("open:execute.check"), ids(view).toString()));
        }

        @Test
        @DisplayName("without a path from the runtime the step that waits is where the plan is, on the route and in all steps")
        void positionWithoutAPath() {
            var tree = withSteps("waiting_for_operator", "").replace("\"attempt\": 2, \"status\": \"running\"",
                                "\"attempt\": 2, \"status\": \"done\"");

            assertAll(
                                () -> assertEquals("node:execute.work", view(tree).initialRowId()),
                                () -> assertEquals("node:execute.work", view(tree).openAllSteps()));
        }

        @Test
        @DisplayName("the view opens on the task the plan is at")
        void opensAtThePlace() throws Exception {
            assertEquals("task:TASK-004", view().initialRowId());
        }

        @Test
        @DisplayName("Enter opens a folded line once and never folds it")
        void enterNeverFolds() throws Exception {
            var view = view();

            assertTrue(view.openRow("tasks:execute"));
            assertTrue(ids(view).contains("task:TASK-001"));
            assertFalse(view.openRow("tasks:execute"));
            assertTrue(ids(view).contains("task:TASK-001"));
        }

        @Test
        @DisplayName("Enter on a line that holds nothing, an unknown line or none changes nothing")
        void nothingToOpen() throws Exception {
            var view = view();
            var before = ids(view);

            assertAll(
                                () -> assertFalse(view.openRow("node:finalize")),
                                () -> assertFalse(view.openRow("node:" + Generators.letterStrings(4, 9).next())),
                                () -> assertFalse(view.openRow(null)),
                                () -> assertFalse(view.toggleFoldRow("node:finalize")),
                                () -> assertFalse(view.toggleFoldRow(null)),
                                () -> assertEquals(before, ids(view)));
        }

        @Test
        @DisplayName("open all opens what is below the line, and everything without one")
        void expandAll() throws Exception {
            var view = view();
            view.expandAll("node:execute");
            assertTrue(ids(view).contains("task:TASK-001"));
            assertFalse(ids(view).contains("node:init"));

            view.expandAll(null);
            assertTrue(ids(view).contains("node:init"));
        }

        @Test
        @DisplayName("a fold stays while the plan goes on in the same part")
        void foldStays() throws Exception {
            var view = view();
            view.toggleFoldRow("node:execute");

            view.update(ProcessTree.fromJson(TREE.replace("\"TASK-004\"]", "\"TASK-005\"]")), PlanFacts.NONE);

            assertFalse(ids(view).contains("task:TASK-005"));
        }

        @Test
        @DisplayName("a fold is given up when the plan moves into another part, also when it comes back")
        void foldIsGivenUp() throws Exception {
            var view = view();
            view.toggleFoldRow("node:execute");

            view.update(ProcessTree.fromJson(TREE.replace(POSITION, "\"current_position_path\": [\"finalize\"]")), PlanFacts.NONE);
            view.update(ProcessTree.fromJson(TREE), PlanFacts.NONE);

            assertTrue(ids(view).contains("task:TASK-004"), ids(view).toString());
        }

        @Test
        @DisplayName("a fold opens when the plan moves into another part, and . opens the place again")
        void foldOpensWhenThePlanMoves() throws Exception {
            var view = view();
            view.openRow("tasks:execute");

            view.update(ProcessTree.fromJson(TREE.replace(POSITION, "\"current_position_path\": [\"finalize\"]")
                                                    .replace("\"title\": \"phase finalize\", \"kind\": \"phase\", \"state\": \"planned\"",
                                                                        "\"title\": \"phase finalize\", \"kind\": \"phase\", \"state\": \"running\", \"sub_nodes\": ["
                                                                                            + "{\"node_id\": \"push\", \"title\": \"Push\", \"kind\": \"state\", \"state\": \"running\"}]")),
                                PlanFacts.NONE);
            var moved = ids(view);
            view.toggleFoldRow("node:finalize");
            var folded = ids(view);
            var place = view.jumpToActive();

            assertAll(
                                () -> assertTrue(moved.contains("node:push"), moved.toString()),
                                () -> assertFalse(folded.contains("node:push"), folded.toString()),
                                () -> assertEquals("node:push", place),
                                () -> assertTrue(ids(view).contains("node:push")));
        }

        @Test
        @DisplayName("without a path the running phase is where the plan is, and with nothing running the first line")
        void placeWithoutAPath() {
            var pathless = TREE.replace(POSITION, "\"current_position_path\": []");
            var idle = pathless.replace("\"state\": \"running\"", "\"state\": \"done\"");

            assertAll(
                                () -> assertEquals("task:TASK-004", view(pathless).jumpToActive()),
                                () -> assertEquals("route:planning", view(idle).jumpToActive()));
        }

        @Test
        @DisplayName("a process without parts says that it could not be read, and has no place")
        void emptyProcess() throws Exception {
            var view = view(TREE.substring(0, TREE.indexOf("\"nodes\": [")) + "\"nodes\": [], \"current_position_path\": []}");

            assertEquals(List.of("plan:empty"), ids(view));
            assertEquals("plan:empty", view.initialRowId());
            assertEquals("plan:empty", view.openAllSteps());
        }
    }

    @Nested
    @DisplayName("all steps")
    class AllSteps {

        @Test
        @DisplayName("replace the route with every phase, what is not in the plan counted at the end (DR-22, DR-31)")
        void everyPhase() throws Exception {
            var view = view();

            var place = view.openAllSteps();

            assertAll(
                                () -> assertTrue(view.showsAllSteps()),
                                () -> assertEquals("task:TASK-004", place),
                                () -> assertEquals(List.of(
                                                    at("\u2713   init", "2 min"),
                                                    at("\u2713 \u25b8 refine", "14 min"),
                                                    at("\u25b6 \u25be execute", "25 min"),
                                                    at("  \u25b6 \u25be Execute the envelope  \u00d73", "6 min"),
                                                    at("    \u2713 TASK-001 implement", "4 min"),
                                                    at("    \u2713 TASK-002 implement", "3 min"),
                                                    at("    \u25b6 TASK-004 tester", "6 min"),
                                                    "    \u25cb TASK-005 implement",
                                                    "  \u25cb   CI failure  not reached",
                                                    "\u25cb   finalize  not reached",
                                                    "\u00b7 \u25b8 not in this plan  1"), drawn(view, "en")));
        }

        @Test
        @DisplayName("open at the phase that was folded, as the place of the plan below it is hidden")
        void openAtTheFold() throws Exception {
            var view = view();
            view.openAllSteps();
            view.toggleFoldRow("node:execute");
            view.closeAllSteps();

            var selected = view.openAllSteps();

            assertAll(
                                () -> assertEquals("node:execute", selected),
                                () -> assertTrue(ids(view).contains(selected), ids(view).toString()));
        }

        @Test
        @DisplayName("name the line of a reason alike in every language, as the folds are kept by it")
        void idOfAReason() throws Exception {
            var view = view();
            view.openAllSteps();
            view.expandAll(null);

            assertEquals(ids(view), view.rows("de").stream().map(TuiRow::id).toList());
            assertTrue(ids(view).contains("left:reason:other_lane"), ids(view).toString());
        }

        @Test
        @DisplayName("lead back to the line that opened them, with the route as it was")
        void backToTheRoute() throws Exception {
            var view = view();
            view.openRow("tasks:execute");
            var before = ids(view);
            view.openAllSteps();

            assertEquals(PlanViewLevel.ALL_STEPS_ROW_ID, view.closeAllSteps());

            assertEquals(before, ids(view));
            assertEquals(PlanViewLevel.ALL_STEPS_ROW_ID, before.getLast());
        }
    }

    @Nested
    @DisplayName("the head")
    class Head {

        @Test
        @DisplayName("says what the plan does and since when, what runs, and how far it is (CR2-055)")
        void running() throws Exception {
            assertEquals(List.of(
                                "\u25b6 A model works  6 min",
                                "  TASK-004 tester",
                                "  execute 2/4 \u00b7 2 h 10 min in all \u00b7 #214"), head(view(), "en", 80));
        }

        @Test
        @DisplayName("has the tokens and the change from 100 columns; where both have no room, the tokens lose their split, never the count of tasks not measured (CR2-057)")
        void wide() throws Exception {
            var tree = TREE.replace(POSITION, "\"change\": {\"files\": 12, \"insertions\": 340, \"deletions\": 27, \"unplanned\": 2}, " + POSITION);

            assertEquals(List.of(
                                "\u25b6 A model works  6 min",
                                "  TASK-004 tester",
                                "  execute 2/4 \u00b7 2 h 10 min in all \u00b7 #214",
                                "  tokens so far \u2265 412 k \u00b7 1 of 4 tasks not measured \u00b7 change so far 12 files \u00b7 +340 \u221227 \u00b7 2 unplanned"), head(view(tree), "en", 120));
            assertEquals("  Tokens bisher \u2265 412 Tsd. \u00b7 1 von 4 Aufgaben nicht gemessen \u00b7 \u00c4nderung bisher 12 Dateien \u00b7 +340 \u221227 \u00b7 2 ungeplant", head(view(tree), "de", 120).getLast());
            assertEquals("  tokens so far \u2265 412 k (\u2265 380 k in \u00b7 \u2265 32 k out) \u00b7 1 of 4 tasks not measured \u00b7 change so far 12 files \u00b7 +340 \u221227 \u00b7 2 unplanned",
                                head(view(tree), "en", 160).getLast());
            assertEquals(List.of(
                                                    "  tokens so far \u2265 412 k (\u2265 380 k in \u00b7 \u2265 32 k out) \u00b7 1 of 4 tasks not measured",
                                                    "  change so far 1234 files \u00b7 +340 \u221227 \u00b7 2 unplanned"),
                                head(view(tree.replace("\"files\": 12,", "\"files\": 1234,")), "en", 100).subList(3, 5));
            assertEquals(3, head(view(tree), "en", 99).size());
        }

        @Test
        @DisplayName("keeps the count of tasks not measured at 100 columns, also in German and with what the ASCII table makes longer (CR2-057)")
        void coverageStaysWhole() throws Exception {
            var large = TREE.replace("\"total\": 412000, \"input\": 380000, \"output\": 32000", "\"total\": 3720000, \"input\": 3385000, \"output\": 335000")
                                .replace("\"tasks_total\": 4, \"tasks_measured\": 3", "\"tasks_total\": 161, \"tasks_measured\": 143");
            var changed = TREE.replace(POSITION, "\"change\": {\"files\": 112, \"insertions\": 1340, \"deletions\": 27, \"unplanned\": 12}, " + POSITION);
            var ascii = new PlanViewLevel(ProcessTree.fromJson(changed), null, PlanFacts.NONE, CLOCK, true);

            assertAll(
                                () -> assertTrue(head(view(large), "de", 100).getLast().endsWith("\u00b7 18 von 161 Aufgaben nicht gemessen")),
                                () -> assertTrue(head(view(large), "de", 100).getLast().length() <= 97, head(view(large), "de", 100).getLast()),
                                () -> assertTrue(head(ascii, "de", 120).getLast().startsWith("  \u00c4nderung bisher 112 Dateien"), head(ascii, "de", 120).toString()));
        }

        @Test
        @DisplayName("says that nobody measured the tokens instead of a zero (CR2-002)")
        void notMeasured() throws Exception {
            var tree = TREE.replace("\"total\": 412000, \"input\": 380000, \"output\": 32000",
                                "\"total\": 0, \"input\": 0, \"output\": 0").replace("\"tasks_measured\": 3", "\"tasks_measured\": 0")
                                .replace("\"not_measured\": false", "\"not_measured\": true");

            assertEquals("  tokens so far not measured \u00b7 4 of 4 tasks not measured", head(view(tree), "en", 120).getLast());
        }

        @Test
        @DisplayName("has the question of a plan that waits for the operator, and the command that answers it")
        void asked() throws Exception {
            var asked = new PlanFacts.Asked(PlanFacts.Asked.What.DECISION, "Q-014 Which port may the relay use?", "answer Q-014",
                                Instant.parse("2026-10-20T09:28:00Z"));
            var view = view(TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"waiting_for_you\""), null,
                                facts("execute.envelope", "{\"group\": \"operator\", \"reason\": \"decision\","
                                                    + " \"since\": \"2026-10-20T09:28:00Z\"}", asked));

            assertEquals(List.of(
                                "! Waits for your decision  2 h 32 min | answer Q-014",
                                "  Q-014 Which port may the relay use?",
                                "  execute 2/4 \u00b7 started 08:05 \u00b7 3 h 55 min in all \u00b7 #214"), head(view, "en", 80));
            assertEquals(List.of(
                                "! Wartet auf deine Entscheidung  2 h 32 min | answer Q-014",
                                "  Q-014 Which port may the relay use?",
                                "  execute 2/4 \u00b7 gestartet 08:05 \u00b7 insgesamt 3 h 55 min \u00b7 #214"), head(view, "de", 80));
        }

        @Test
        @DisplayName("has the pull request's number as a link to its address (CR2-043)")
        void pullRequestIsALink() throws Exception {
            var links = view().head("en", 80).lines().stream().map(TuiHead.Line::link).filter(Objects::nonNull).toList();

            assertAll(
                                () -> assertEquals(1, links.size()),
                                () -> assertEquals("#214", links.getFirst().label()),
                                () -> assertEquals("https://github.com/plan-marshall/pm-mcp-clients/pull/214", links.getFirst().url()));
        }

        @Test
        @DisplayName("lets whole facts go on a narrow terminal, the number first")
        void factsGiveWayWhole() throws Exception {
            var view = view(TREE, null, facts("execute.envelope", "", null));

            assertEquals(List.of(
                                "  execute 2/4 \u00b7 started 08:05 \u00b7 3 h 55 min in all \u00b7 #214",
                                "  execute 2/4 \u00b7 started 08:05 \u00b7 3 h 55 min in all \u00b7 #214",
                                "  execute 2/4 \u00b7 3 h 55 min in all"), List.of(head(view, "en", 80).getLast(), head(view, "en", 60).getLast(), head(view, "en", 40).getLast()));
        }

        @ParameterizedTest
        @CsvSource({"now, en, \u25b6 Pausing \u00b7 a model works  6 min", "task, en, \u25b6 Pausing after the task \u00b7 a model works  6 min", "phase, en, \u25b6 Pausing after the phase \u00b7 a model works  6 min",
                            "'', en, \u25b6 Pausing \u00b7 a model works  6 min",
                            "task, de, \u25b6 H\u00e4lt nach der Aufgabe an \u00b7 ein Modell arbeitet  6 min"})
        @DisplayName("says that the plan is pausing, and where when the runtime names it, before what still runs (CR2-108)")
        void pausing(String point, String locale, String sentence) throws Exception {
            var facts = new PlanFacts(null, CLOCK.instant(), null, point, false);

            assertEquals(sentence, head(view(TREE, null, facts), locale, 80).getFirst());
        }

        @Test
        @DisplayName("each thing that waits for the operator says what it is, never what another one asks")
        void severalWaitsForTheOperator() throws Exception {
            var waits = """
                                {"group": "operator", "reason": "decision", "since": "2026-10-20T11:30:00Z",
                                 "subject": {"kind": "decision", "address": "/api/v1/plans/fix-relay/decisions/Q-1", "label": "Which port"}},
                                {"group": "operator", "reason": "decision", "since": "2026-10-20T11:40:00Z",
                                 "subject": {"kind": "decision", "address": "/api/v1/plans/fix-relay/decisions/Q-10", "label": "Which host"}},
                                {"group": "operator", "reason": "integrity_hold", "since": "2026-10-20T11:50:00Z"}""";
            var asked = new PlanFacts.Asked(PlanFacts.Asked.What.DECISION, "Q-10 The asked one", "", null);

            var lines = drawn(view(TREE, null, facts("execute", waits, asked)), "en");

            assertTrue(lines.containsAll(List.of(at("  ! Q-1 Which port", "30 min"), at("  ! Q-10 The asked one", "20 min"),
                                at("  ! held, waits for you", "10 min"))), lines.toString());
        }

        @Test
        @DisplayName("a wait nobody recorded has the sign of its own part, not that of plan-marshall")
        void unrecordedWait() throws Exception {
            var view = view(TREE, null, factsNow("\"waits\": [], \"unmeasured\": true", "execute", null, false));

            assertEquals("? Waits, not recorded for what  30 min", head(view, "en", 80).getFirst());
        }

        @Test
        @DisplayName("a step that is tried again and a build without a slot say so, whatever an earlier build came to")
        void retryAndBuildSlot() throws Exception {
            var wait = "{\"group\": \"%s\", \"reason\": \"%s\", \"since\": \"2026-10-20T11:30:00Z\"}";
            var build = facts("execute", wait.formatted("build", "build"), null);
            var job = "\"run_count\": 3, \"leaf_job\": {\"kind\": \"compile\", \"status\": \"running\", \"waits_slot\": %s},";
            var besideAQuestion = facts("execute", wait.formatted("operator", "decision") + "," + wait.formatted("build", "build"), null);
            var failedBefore = TREE.replace("\"duration_seconds\": 600}", "\"duration_seconds\": 600,"
                                + " \"leaf_job\": {\"kind\": \"compile\", \"status\": \"failed\"}}").replace("\"run_count\": 3,", job.formatted(true));
            var beside = head(view(failedBefore, null, besideAQuestion), "en", 80);
            var retry = head(view(TREE, null, facts("execute", wait.formatted("runtime", "server_retry"), null)), "en", 80).getFirst();
            var waiting = head(view(TREE.replace("\"run_count\": 3,", job.formatted(true)), null, build), "en", 80).getFirst();
            var running = head(view(TREE.replace("\"run_count\": 3,", job.formatted(false)), null, build), "en", 80).getFirst();

            assertAll(
                                () -> assertTrue(retry.endsWith(" Tries a step again  30 min"), retry),
                                () -> assertTrue(waiting.endsWith(" Waits for a build slot  30 min"), waiting),
                                () -> assertTrue(beside.stream().anyMatch(line -> line.endsWith(" waits for a build slot")), beside.toString()),
                                () -> assertTrue(running.endsWith(" A build runs  30 min"), running));
        }

        @Test
        @DisplayName("a wait that takes too long keeps its sentence, with what is overdue beside it")
        void overdue() throws Exception {
            var wait = "\"waits\": [{\"group\": \"external\", \"reason\": \"ci\", \"since\": \"2026-10-20T11:30:00Z\"}]";

            var head = head(view(TREE, null, factsNow(wait, "execute", null, true)), "en", 80);

            assertAll(
                                () -> assertTrue(head.getFirst().endsWith(" Waits for CI  30 min"), head.toString()),
                                () -> assertTrue(head.stream().anyMatch(line -> "! overdue".equals(line.strip())), head.toString()));
        }

        @Test
        @DisplayName("an item that needs the operator gives a plan at work no time of its own")
        void timeOfAnotherItem() {
            var asked = new PlanFacts.Asked(PlanFacts.Asked.What.OTHER, "a build", "", Instant.parse("2026-10-20T11:13:00Z"));
            var facts = new PlanFacts(null, CLOCK.instant(), asked, null, false);
            var held = TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"held\"");

            assertAll(
                                () -> assertEquals("\u25b6 A model works  6 min", head(view(TREE, null, facts), "en", 80).getFirst()),
                                () -> assertFalse(head(view(held), "en", 80).getFirst().contains("6 min")));
        }

        @Test
        @DisplayName("a wait for the operator with a reason this client does not know still says that it waits for you")
        void unknownReasonOfTheOperator() throws Exception {
            var wait = "{\"group\": \"operator\", \"reason\": \"" + Generators.letterStrings(10, 12).next()
                                + "\", \"since\": \"2026-10-20T11:30:00Z\"}";
            var view = view(TREE, null, facts("execute", wait, null));

            assertAll(
                                () -> assertEquals("! Waits for you  30 min", head(view, "en", 80).getFirst()),
                                () -> assertTrue(drawn(view, "en").contains(at("  ! waits for you", "30 min")), drawn(view, "en").toString()));
        }

        @Test
        @DisplayName("a held plan does not take the time a build beside it may need for its own")
        void holdBesideABuild() throws Exception {
            var build = "{\"group\": \"build\", \"reason\": \"build\", \"since\": \"2026-10-20T11:30:00Z\", \"expected_seconds\": 900}";
            var held = TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"held\"");
            var known = facts("execute", build, null);
            var asked = new PlanFacts.Asked(PlanFacts.Asked.What.HOLD, "a file changed", "", Instant.parse("2026-10-20T11:13:00Z"));

            var line = head(view(held, null, new PlanFacts(known.resource(), known.readAt(), asked, null, false)), "en", 80).getFirst();

            assertTrue(line.endsWith("  47 min"), line);
        }

        @Test
        @DisplayName("a held plan says that it is held, not the usage limit a model beside it waits for")
        void holdBesideAUsageLimit() throws Exception {
            var harness = Generators.letterStrings(10, 12).next();
            var limit = "{\"group\": \"models\", \"reason\": \"usage_limit\", \"since\": \"2026-10-20T11:30:00Z\","
                                + " \"usage_limit\": {\"harness\": \"" + harness + "\", \"resets_at\": \"2026-10-20T18:00:00Z\", \"text\": \"limit\"}}";
            var known = facts("execute", limit, null);
            var asked = new PlanFacts.Asked(PlanFacts.Asked.What.HOLD, "a file changed", "", Instant.parse("2026-10-20T11:13:00Z"));
            var facts = new PlanFacts(known.resource(), known.readAt(), asked, null, false);

            var held = head(view(TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"held\""), null, facts), "en", 80).getFirst();
            var running = head(view(TREE, null, facts), "en", 80).getFirst();

            assertAll(
                                () -> assertFalse(held.contains(harness), held),
                                () -> assertTrue(held.endsWith("  47 min"), held),
                                () -> assertTrue(running.contains(harness), running));
        }

        @Test
        @DisplayName("a pausing plan whose wait has an unknown group says once that it pauses")
        void pausingInAnUnknownGroup() throws Exception {
            var wait = "{\"group\": \"" + Generators.letterStrings(10, 12).next() + "\", \"reason\": \"x\", \"since\": \"2026-10-20T11:30:00Z\"}";
            var known = facts("execute", wait, null);
            var facts = new PlanFacts(known.resource(), known.readAt(), null, "", false);
            var view = view(TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"pausing\""), null, facts);

            assertTrue(head(view, "en", 80).getFirst().endsWith("Pausing \u00b7 running  30 min"), head(view, "en", 80).getFirst());
        }

        @Test
        @DisplayName("a wait of a group this client does not know leaves the plan its state, never a key or a control sequence")
        void unknownGroup() throws Exception {
            var state = Generators.letterStrings(4, 9).next();
            var wait = "{\"group\": \"" + Generators.letterStrings(10, 12).next() + "\", \"reason\": \"x\", \"since\": \"2026-10-20T11:30:00Z\"}";
            var odd = TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"\\u001b[31m" + state + "\"");

            var known = head(view(TREE, null, facts("execute", wait, null)), "en", 80).getFirst();
            var unknown = head(view(odd, null, facts("execute", wait, null)), "en", 80).getFirst();

            assertAll(
                                () -> assertTrue(known.contains("Running  30 min"), known),
                                () -> assertTrue(unknown.toLowerCase(Locale.ROOT).contains(state.toLowerCase(Locale.ROOT) + "  30 min"), unknown),
                                () -> assertFalse(unknown.contains("\u001b") || unknown.contains("state.plan"), unknown));
        }

        @ParameterizedTest
        @CsvSource({"paused, PAUSED", "waiting_for_you, OPERATOR"})
        @DisplayName("a plan at rest keeps the sign of its rest while it waits in a group this client does not know")
        void restInAnUnknownGroup(String state, TimeGroup group) throws Exception {
            var wait = "{\"group\": \"" + Generators.letterStrings(10, 12).next() + "\", \"reason\": \"x\", \"since\": \"2026-10-20T11:30:00Z\"}";
            var view = view(TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"" + state + "\""), null,
                                facts("execute", wait, null));

            var line = head(view, "en", 80).getFirst();

            assertAll(
                                () -> assertTrue(line.startsWith(group.sign()), line),
                                () -> assertTrue(line.endsWith("  30 min"), line));
        }

        @Test
        @DisplayName("has the revision the chat queued, and lets it go with it")
        void queuedRevision() throws Exception {
            var task = "TASK-" + Generators.integers(10, 99).next();
            var view = view(TREE.replace(POSITION, "\"queued_revision\": {\"chat_id\": \"chat-1\", \"turn_id\": \"turn-3\","
                                + " \"subject\": {\"kind\": \"plan\", \"id\": \"fix-relay\"}, \"chat_open\": true,"
                                + " \"applies\": {\"key\": \"chat.applies.after_task\", \"args\": {\"task_id\": \"" + task + "\"}}}, " + POSITION));
            var en = head(view, "en", 80).getLast();
            var de = head(view, "de", 80).getLast();

            view.update(ProcessTree.fromJson(TREE), PlanFacts.NONE);

            assertAll(
                                () -> assertTrue(en.contains("Revision from the chat queued \u00b7 applies after " + task), en),
                                () -> assertTrue(de.contains("Revision aus dem Chat vorgemerkt \u00b7 gilt nach " + task), de),
                                () -> assertFalse(head(view, "en", 80).getLast().contains("Revision")));
        }
    }

    @Nested
    @DisplayName("an ended plan")
    class Ended {

        private static final Instant END = Instant.parse("2026-10-20T10:44:00Z");

        @Test
        @DisplayName("says in its head how and when it ended and why, and opens at its end (CR2-009)")
        void endedByItsRow() throws Exception {
            var view = view(TREE, new EndedInfo("cancelled", "the approach is replaced by plan relay-v2", END), PlanFacts.NONE);

            assertAll(
                                () -> assertTrue(view.isEnded()),
                                () -> assertEquals(List.of(
                                                    "\u2717 Cancelled  today 10:44",
                                                    "  the approach is replaced by plan relay-v2",
                                                    "  2 h 10 min in all \u00b7 #214"), head(view, "en", 80)),
                                () -> assertEquals(List.of(
                                                    "\u2717 Abgebrochen  heute 10:44",
                                                    "  the approach is replaced by plan relay-v2",
                                                    "  insgesamt 2 h 10 min \u00b7 #214"), head(view, "de", 80)),
                                () -> assertEquals("route:end", view.initialRowId()),
                                () -> assertEquals(List.of(
                                                    at("\u2713 init and refine", "16 min"),
                                                    at("\u25b6 execute  4 tasks", "25 min"),
                                                    at("\u2717 cancelled  the approach is replaced by plan relay-v2", "today 10:44"),
                                                    "\u25b8 All steps, in the order of the process"), drawn(view, "en")));
        }

        @Test
        @DisplayName("says the same where its process names the end, without a list it was opened from (CR2-009)")
        void endedByItsProcess() throws Exception {
            var view = view(TREE.replace(POSITION, "\"ended\": {\"outcome\": \"merged\", \"reason\": \"the change landed\","
                                + " \"ended_at\": \"2026-10-20T10:44:00Z\"}, " + POSITION));

            assertTrue(view.isEnded());
            assertEquals(List.of(
                                "\u2713 Merged  today 10:44",
                                "  the change landed",
                                "  2 h 10 min in all \u00b7 #214"), head(view, "en", 80));
        }

        @Test
        @DisplayName("has no time and no reason where nobody gave one")
        void bare() throws Exception {
            var view = view(TREE, new EndedInfo("abandoned", " ", null), PlanFacts.NONE);

            assertEquals("\u2717 Abandoned", head(view, "en", 80).getFirst());
        }

        @ParameterizedTest
        @ValueSource(strings = {"ended", "parked"})
        @DisplayName("an end that is neither success nor failure has a neutral sign")
        void neutral(String outcome) throws Exception {
            assertEquals(Glyphs.SQUARE + " Ended", head(view(TREE, new EndedInfo(outcome, null, null), PlanFacts.NONE), "en", 80).getFirst());
        }

        @Test
        @DisplayName("what its process leaves out of the end, the list it was opened from says")
        void endFromBoth() throws Exception {
            var view = view(TREE.replace(POSITION, "\"ended\": {\"ended_at\": \"yesterday\"}, " + POSITION),
                                new EndedInfo("merged", "the change landed", END), PlanFacts.NONE);

            assertEquals(List.of("\u2713 Merged  today 10:44", "  the change landed"), head(view, "en", 80).subList(0, 2));
        }

        @Test
        @DisplayName("without a time and a pull request its head has no empty line")
        void noEmptyLine() throws Exception {
            var view = view(TREE.replace("\"duration_seconds\": 7800,", "").replaceAll("\"pull_request_[a-z]+\": [^\n]+\n", ""),
                                new EndedInfo("merged", null, null), PlanFacts.NONE);

            assertEquals(List.of("\u2713 Merged"), head(view, "en", 80));
        }
    }

    @Nested
    @DisplayName("the path")
    class Path {

        @Test
        @DisplayName("leads from the project through the epic and the plan to the step, and ends at the plan elsewhere (CR2-351)")
        void breadcrumb() throws Exception {
            var view = view();
            var plan = "pm-mcp-clients \u203a Relay Hardening \u203a Fix Relay Transport";

            assertAll(
                                () -> assertEquals(plan + " \u203a execute", view.breadcrumb("en", "task:TASK-004")),
                                () -> assertEquals(plan + " \u203a execute", view.pathOfTask("en", "TASK-001")),
                                () -> assertEquals(plan + " \u203a finalize", view.breadcrumb("en", "node:finalize")),
                                () -> assertEquals(plan, view.breadcrumb("en", PlanViewLevel.ALL_STEPS_ROW_ID)),
                                () -> assertEquals(plan, view.breadcrumb("en", null)));
        }

        @Test
        @DisplayName("of a task is the same from all steps as from the route (CR2-110)")
        void taskFromAllSteps() throws Exception {
            var view = view();
            var fromTheRoute = view.pathOfTask("en", "TASK-004");

            view.openAllSteps();

            assertEquals(fromTheRoute, view.pathOfTask("en", "TASK-004"));
        }

        @Test
        @DisplayName("of a question the engine asked and of a task still to come names their phase (CR2-110)")
        void whatTheRouteDoesNotList() throws Exception {
            var question = "qt-" + Generators.letterStrings(4, 8).next();
            var leaf = "\"leaf_tasks\": [{\"task_id\": \"%s\", \"role\": \"judge\", \"harness\": \"claude\", \"model\": \"sonnet\","
                                + " \"attempt\": 1, \"status\": \"%s\", \"duration_seconds\": 0, \"tokens_so_far\": 0}]";
            var view = view(TREE.replace("\"duration_seconds\": 600}", "\"duration_seconds\": 600, " + leaf.formatted(question, "done") + "}")
                                .replace("\"title\": \"phase finalize\", \"kind\": \"phase\", \"state\": \"planned\"",
                                                    "\"title\": \"phase finalize\", \"kind\": \"phase\", \"state\": \"planned\", " + leaf.formatted("TASK-077", "planned")));

            assertAll(
                                () -> assertTrue(view.pathOfTask("en", question).endsWith(" \u203a refine"), view.pathOfTask("en", question)),
                                () -> assertTrue(view.pathOfTask("en", "TASK-077").endsWith(" \u203a finalize"), view.pathOfTask("en", "TASK-077")));
        }

        @Test
        @DisplayName("has no epic for a plan of none")
        void withoutEpic() throws Exception {
            var view = view(TREE.replaceAll("(?s),\\s*\"epic\": \\{[^}]*\\}", ""));

            assertNull(view.epicId());
            assertEquals("pm-mcp-clients \u203a Fix Relay Transport", view.breadcrumb("en", null));
        }
    }

    @Nested
    @DisplayName("what a row leads to")
    class Lookups {

        @Test
        @DisplayName("a task leads to its worker; nothing else does")
        void tasks() throws Exception {
            var view = view();
            assertAll(
                                () -> assertEquals("TASK-004", view.taskIdOf("task:TASK-004")),
                                () -> assertNull(view.taskIdOf("node:execute")),
                                () -> assertNull(view.taskIdOf("task:" + Generators.letterStrings(4, 9).next())),
                                () -> assertNull(view.taskIdOf(null)),
                                () -> assertEquals("done", view.taskStatusOf("TASK-001")),
                                () -> assertEquals("running", view.taskStatusOf("TASK-004")),
                                () -> assertNull(view.taskStatusOf(Generators.letterStrings(4, 9).next())));
        }

        @Test
        @DisplayName("a line that waits for the operator leads to what waits")
        void waitingLine() throws Exception {
            var view = view(TREE.replace("\"phase_state\": \"running\"", "\"phase_state\": \"waiting_for_you\""));

            assertAll(
                                () -> assertEquals("fix-relay", view.waitingPlanOf("node:execute")),
                                () -> assertNull(view.waitingPlanOf("node:finalize")),
                                () -> assertNull(view.waitingPlanOf(null)),
                                () -> assertNull(view().waitingPlanOf("node:execute")));
        }
    }

    @Test
    @DisplayName("t shows the tokens by phase and by role above the route, and hides them")
    void tokens() throws Exception {
        var view = view();
        var before = ids(view);

        var first = view.toggleTokens("task:TASK-004");
        var shown = drawn(view, "en");
        var after = view.toggleTokens(first);
        view.toggleTokens(null);
        var kept = view.toggleTokens("node:finalize");

        assertAll(
                            () -> assertEquals("tokens:0", first),
                            () -> assertEquals(List.of(
                                                "tokens so far \u2265 412 k (\u2265 380 k in \u00b7 \u2265 32 k out)",
                                                "1 of 4 tasks not measured",
                                                "by phase",
                                                "  execute  \u2265 93 k",
                                                "by role",
                                                "  implement  \u2265 45 k",
                                                "  tester  \u2265 48 k",
                                                "input \u2265 380 k \u00b7 output \u2265 32 k"), shown.subList(0, shown.size() - before.size())),
                            () -> assertEquals("task:TASK-004", after),
                            () -> assertEquals("node:finalize", kept, "the row selected before stays selected"),
                            () -> assertEquals(before, ids(view)),
                            () -> assertNotEquals(before.size(), shown.size()));
    }

    @Test
    @DisplayName("a task two entries of a phase name counts its tokens once, and an ended plan has no tokens so far")
    void tokensOfOneTaskCountOnce() throws Exception {
        var again = TREE.replace("{\"node_id\": \"finalize\"", "{\"node_id\": \"execute.again\", \"title\": \"phase execute\","
                            + " \"kind\": \"phase\", \"state\": \"planned\", \"leaf_tasks\": [{\"task_id\": \"TASK-004\","
                            + " \"role\": \"tester\", \"harness\": \"opencode\", \"model\": \"deepseek\", \"attempt\": 2,"
                            + " \"status\": \"running\", \"duration_seconds\": 360, \"tokens_so_far\": 48000}]}, {\"node_id\": \"finalize\"");
        var view = view(again, new EndedInfo("merged", null, null), PlanFacts.NONE);
        view.toggleTokens(null);

        var shown = drawn(view, "en");

        assertAll(
                            () -> assertTrue(shown.getFirst().startsWith("tokens \u2265 412 k"), shown.toString()),
                            () -> assertTrue(shown.contains("  execute  \u2265 93 k"), shown.toString()),
                            () -> assertTrue(shown.contains("  tester  \u2265 48 k"), shown.toString()));
    }

    @Test
    @DisplayName("entries of a phase that never ran are no runs")
    void plannedEntriesAreNoRuns() throws Exception {
        var view = view(TREE.replace("{\"node_id\": \"finalize\"", "{\"node_id\": \"finalize.again\", \"title\": \"phase finalize\","
                            + " \"kind\": \"phase\", \"state\": \"planned\"}, {\"node_id\": \"finalize\""));

        assertEquals("\u25cb finalize", line(view.rows("en").stream().filter(row -> row.id().startsWith("node:finalize"))
                            .findFirst().orElseThrow(), 78));
    }

    @Test
    @DisplayName("a phase that is over lists each task once, also the one of a step that stands on a line")
    void tasksStandOnce() throws Exception {
        var view = view(TREE.replace("\"duration_seconds\": 600}", "\"duration_seconds\": 600, \"leaf_job\": {\"kind\": \"compile\","
                            + " \"status\": \"done\"}, \"leaf_tasks\": [{\"task_id\": \"TASK-009\", \"role\": \"reader\","
                            + " \"harness\": \"claude\", \"model\": \"sonnet\", \"attempt\": 1, \"status\": \"done\","
                            + " \"duration_seconds\": 60, \"tokens_so_far\": 10}]}"));
        view.expandAll(null);

        var ids = ids(view);

        assertAll(
                            () -> assertTrue(ids.contains("node:refine.read"), ids.toString()),
                            () -> assertEquals(1, ids.stream().filter("task:TASK-009"::equals).count(), ids.toString()));
    }
}
