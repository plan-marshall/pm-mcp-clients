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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

@DisplayName("WorkerActivityLevel")
class WorkerActivityLevelTest {

    private static final String ACTIVITY = """
                        {
                          "task_id": "TASK-003",
                          "role": "implement",
                          "harness": "claude",
                          "model": "sonnet",
                          "attempt": 1,
                          "duration_seconds": 360,
                          "tokens_so_far": 48000,
                          "entries": [
                            {"timestamp": "14:02:11", "kind": "text",
                             "content": "Reading the relay's transport before changing it."},
                            {"timestamp": "14:02:14", "kind": "tool_call", "tool_name": "read",
                             "tool_target": "pm-relay/src/main/java/Transport.java"},
                            {"timestamp": "14:02:20", "kind": "tool_call", "tool_name": "bash",
                             "tool_target": "./mvnw test", "tool_failed": true, "size": "4 KiB"},
                            {"timestamp": "14:03:41", "kind": "question",
                             "content": "Retain v1 token compatibility?"}
                          ],
                          "off_track": {"signal": "repeating", "action": "show", "value": 5, "threshold": 5}
                        }
                        """;

    private static WorkerActivityLevel level() throws Exception {
        return new WorkerActivityLevel("fix-relay", "execute.envelope", TaskActivity.fromJson(ACTIVITY));
    }

    private static String text(WorkerActivityLevel level) {
        return level.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
    }

    @Test
    @DisplayName("the head names role, harness, model, attempt, duration and tokens")
    void head() throws Exception {
        var text = text(level());
        assertAll(
                            () -> assertTrue(text.contains("implement \u00b7 claude sonnet \u00b7 attempt 1")),
                            () -> assertTrue(text.contains("6 min")),
                            () -> assertTrue(text.contains("48 k tokens"))
        );
    }

    @Test
    @DisplayName("the entries are plain text with their kind, target, failure and size")
    void entries() throws Exception {
        var text = text(level());
        assertAll(
                            () -> assertTrue(text.contains("wrote")),
                            () -> assertTrue(text.contains("Reading the relay's transport")),
                            () -> assertTrue(text.contains("read pm-relay/src/main/java/Transport.java")),
                            () -> assertTrue(text.contains("failed \u00b7 4 KiB")),
                            () -> assertTrue(text.contains("asked")),
                            () -> assertTrue(text.contains("Retain v1 token compatibility?"))
        );
    }

    @Test
    @DisplayName("an off-track task names the signal, its value and what the server did")
    void offTrack() throws Exception {
        var text = text(level());
        assertTrue(text.contains("off track"), text);
        assertTrue(text.contains("repeating"), text);
        assertTrue(text.contains("5 of 5"), text);
        assertTrue(text.contains("shown"), text);
    }

    @Test
    @DisplayName("a control sequence in any entry is stripped, never interpreted")
    void sanitizesControlSequences() throws Exception {
        var injected = ACTIVITY.replace("Reading the relay's transport",
                            "\\u001B[31mInjected\\u001B[0m Reading");
        var text = text(new WorkerActivityLevel("fix-relay", "execute.envelope", TaskActivity.fromJson(injected)));
        assertAll(
                            () -> assertFalse(text.contains("\u001B[31m"), "control sequence must be stripped"),
                            () -> assertFalse(text.contains("\u001B]"), "OSC sequence must be stripped"),
                            () -> assertTrue(text.contains("Injected Reading"))
        );
    }


    @Test
    @DisplayName("a live update replaces the stream and keeps the task id")
    void updates() throws Exception {
        var level = level();
        var fresh = TaskActivity.fromJson(ACTIVITY.replace("14:02:11", "14:09:00"));
        level.update(fresh);
        assertAll(
                            () -> assertTrue(text(level).contains("14:09:00")),
                            () -> assertTrue(level.breadcrumb().startsWith("fix-relay")),
                            () -> assertTrue(level.breadcrumb().endsWith("TASK-003")),
                            () -> assertEquals("fix-relay", level.planId()),
                            () -> assertEquals("execute.envelope", level.nodeId()),
                            () -> assertEquals("TASK-003", level.taskId())
        );
    }

    @Test
    @DisplayName("the head shows the selected task's state and refreshes it with the task")
    void headUsesTaskState() throws Exception {
        var done = new WorkerActivityLevel("fix-relay", "Fix Relay Transport", "execute.envelope",
                            TaskActivity.fromJson(ACTIVITY), "done");
        var initial = text(done);
        done.update(TaskActivity.fromJson(ACTIVITY), "failed");
        var failed = text(done);
        done.update(TaskActivity.fromJson(ACTIVITY), null);
        var unchanged = text(done);

        assertAll(
                            () -> assertTrue(initial.contains("done 6 min"), initial),
                            () -> assertFalse(initial.contains("running 6 min"), initial),
                            () -> assertTrue(failed.contains("failed 6 min"), failed),
                            () -> assertTrue(unchanged.contains("failed 6 min"), unchanged)
        );
    }

    @Test
    @DisplayName("the gap and the server-only note are named, and the rich kinds render")
    void gapServerOnlyAndKinds() throws Exception {
        var json = """
                            {
                              "task_id": "TASK-9", "role": "audit", "harness": "opencode", "model": "deepseek",
                              "attempt": 2, "duration_seconds": 120, "tokens_so_far": 100,
                              "entries": [
                                {"timestamp": "12:00:00", "kind": "file_changed", "files": ["pom.xml", "README.md"]},
                                {"timestamp": "12:00:01", "kind": "link", "tool_target": "submit:TASK-9"},
                                {"timestamp": "12:00:02", "kind": "answer_ack", "content": "received"},
                                {"timestamp": "12:00:03", "kind": "model_differs", "launch_model": "deepseek",
                                 "served_model": "gemini"},
                                {"timestamp": "12:00:04", "kind": "tool_call", "tool_name": "pytest",
                                 "tool_target": "tests/"}
                              ],
                              "server_only": true, "gap_count": 3
                            }
                            """;
        var level = new WorkerActivityLevel("fix-relay", "execute", TaskActivity.fromJson(json));
        var text = text(level);
        assertAll(
                            () -> assertTrue(text.contains("3 older entries gave way"), text),
                            () -> assertTrue(text.contains("This harness reports no steps"), text),
                            () -> assertTrue(text.contains("pom.xml, README.md"), text),
                            () -> assertTrue(text.contains("submits TASK-9"), text),
                            () -> assertTrue(text.contains("answer received"), text),
                            () -> assertTrue(text.contains("answered by gemini instead of deepseek"), text),
                            () -> assertTrue(text.contains("pytest tests/"), text)
        );
    }

    @Test
    @DisplayName("the PLAN-162 fixture names both models, and the head keeps the launch model")
    void fixtureModels() throws Exception {
        var level = new WorkerActivityLevel("fix-relay", "execute",
                            TaskActivity.fromJson(fixtureActivity()));
        var text = text(level);

        assertAll(
                            () -> assertTrue(text.contains("implement \u00b7 claude sonnet \u00b7 attempt 1"),
                                                "the head keeps the model the worker was launched with: " + text),
                            () -> assertTrue(text.contains("answered by sonnet-5.5 instead of sonnet"), text));
    }

    /**
     * @return the activity the PLAN-162 fixture serves for {@code TASK-003}, as the wire spells it
     * @throws IOException when the fixture is not on the classpath
     */
    private static String fixtureActivity() throws IOException {
        try (var in = WorkerActivityLevelTest.class.getClassLoader()
                                 .getResourceAsStream("scenarios/running-work.json")) {
            assertNotNull(in, "the running-work fixture is on the classpath");
            var root = JsonTree.asObject(JsonTree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            var route = JsonTree.object(JsonTree.object(root, "routes"),
                                "GET /api/v1/plans/fix-relay/tasks/TASK-003/activity");
            return JsonTree.write(JsonTree.object(route, "representation"));
        }
    }

    @Test
    @DisplayName("an entry's expansion follows its surviving occurrence across trimming, equal occurrences open apart, and details rewrap")
    void expansionIdentitySurvivesTrimmingAndRewraps() throws Exception {
        var longText = "word ".repeat(30).strip();
        var duplicate = "{\"timestamp\":\"14:02:11\",\"kind\":\"text\",\"content\":\"" + longText + "\"}";
        var tail = "{\"timestamp\":\"14:02:12\",\"kind\":\"text\",\"content\":\"tail\"}";
        var json = "{\"task_id\":\"T-1\",\"role\":\"implement\",\"harness\":\"claude\",\"model\":\"sonnet\","
                            + "\"attempt\":1,\"duration_seconds\":60,\"tokens_so_far\":100,\"entries\":["
                            + duplicate + "," + duplicate + "," + tail + "]}";
        var level = new WorkerActivityLevel("fix-relay", "execute", TaskActivity.fromJson(json));

        assertAll(
                            () -> assertFalse(level.openRow(null)),
                            () -> assertFalse(level.openRow("activity:subheader")),
                            () -> assertFalse(level.openRow("activity:entry:bad")),
                            () -> assertFalse(level.openRow("activity:entry:9")),
                            () -> assertTrue(level.openRow("activity:entry:1")),
                            () -> assertFalse(level.openRow("activity:entry:1")),
                            () -> assertTrue(level.openRow("activity:entry:0"))
        );
        var wide = row(level.rows("en", 120), "activity:entry:1");
        var narrow = row(level.rows("en", 40), "activity:entry:1");
        assertAll(
                            () -> assertNotNull(wide.details()),
                            () -> assertNotNull(narrow.details()),
                            () -> assertNotEquals(wide.details(), narrow.details()),
                            () -> assertTrue(narrow.details().lines()
                                                                    .allMatch(line -> TuiLayout.displayWidth(line) <= 34),
                                                narrow.details()),
                            () -> assertNotNull(row(level.rows("en", 120), "activity:entry:0").details()),
                            () -> assertNull(row(level.rows("en", 120), "activity:entry:2").details())
        );

        var trimmed = "{\"task_id\":\"T-1\",\"role\":\"implement\",\"harness\":\"claude\",\"model\":\"sonnet\","
                            + "\"attempt\":1,\"duration_seconds\":60,\"tokens_so_far\":100,\"entries\":["
                            + duplicate + "," + tail + "]}";
        level.update(TaskActivity.fromJson(trimmed));
        var afterTrim = level.rows("en", 120);
        assertAll(
                            () -> assertNotNull(row(afterTrim, "activity:entry:0").details(),
                                                "the surviving duplicate keeps the expansion of its newer occurrence"),
                            () -> assertNull(row(afterTrim, "activity:entry:1").details())
        );

        var onlyTail = "{\"task_id\":\"T-1\",\"role\":\"implement\",\"harness\":\"claude\",\"model\":\"sonnet\","
                            + "\"attempt\":1,\"duration_seconds\":60,\"tokens_so_far\":100,\"entries\":["
                            + tail + "]}";
        level.update(TaskActivity.fromJson(onlyTail), "done");
        assertAll(
                            () -> assertNull(row(level.rows("en", 120), "activity:entry:0").details(),
                                                "a trimmed entry's expansion is released"),
                            () -> assertTrue(text(level).contains("done 1 min"), text(level))
        );
    }

    private static TuiRow row(List<TuiRow> rows, String id) {
        return rows.stream().filter(row -> row.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("an empty stream says so, and the last row is the newest entry")
    void emptyAndLastRow() throws Exception {
        var empty = new WorkerActivityLevel("fix-relay", "execute",
                            TaskActivity.fromJson("{\"task_id\":\"T-1\",\"entries\":[]}"));
        assertTrue(text(empty).contains("No activity entries yet."));
        var level = level();
        assertTrue(level.lastRowId().startsWith("activity:entry:"));
    }

    @Test
    @DisplayName("a link event prints what the link does and the target's title, never the relation and id")
    void linkEventUsesActionAndTargetTitle() throws Exception {
        var json = """
                            {
                              "task_id": "TASK-003", "role": "implement", "harness": "claude", "model": "sonnet",
                              "attempt": 1, "duration_seconds": 60, "tokens_so_far": 100,
                              "entries": [
                                {"timestamp": "14:03:40", "kind": "link", "tool_target": "submit:TASK-003",
                                 "target_title": "Fix Relay Transport"}
                              ]
                            }
                            """;
        var level = new WorkerActivityLevel("fix-relay", "execute", TaskActivity.fromJson(json));
        var en = text(level);
        var de = level.rows("de").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
        assertAll(
                            () -> assertTrue(en.contains("submits Fix Relay Transport"), en),
                            () -> assertFalse(en.contains("submit:TASK-003"), en),
                            () -> assertTrue(de.contains("\u00fcbergibt Fix Relay Transport"), de),
                            () -> assertFalse(de.contains("submit:TASK-003"), de));
    }

    @Test
    @DisplayName("a link target sharing its title with another entry adds the id in brackets")
    void linkEventSharedTitleAddsIdInBrackets() throws Exception {
        var json = """
                            {
                              "task_id": "TASK-003", "role": "implement", "harness": "claude", "model": "sonnet",
                              "attempt": 1, "duration_seconds": 60, "tokens_so_far": 100,
                              "entries": [
                                {"timestamp": "14:03:40", "kind": "link", "tool_target": "submit:TASK-003",
                                 "target_title": "Fix Relay Transport"},
                                {"timestamp": "14:03:41", "kind": "link", "tool_target": "submit:TASK-004",
                                 "target_title": "Fix Relay Transport"}
                              ]
                            }
                            """;
        var text = text(new WorkerActivityLevel("fix-relay", "execute", TaskActivity.fromJson(json)));
        assertAll(
                            () -> assertTrue(text.contains("submits Fix Relay Transport [TASK-003]"), text),
                            () -> assertTrue(text.contains("submits Fix Relay Transport [TASK-004]"), text));
    }

    @Test
    @DisplayName("a link target without a title falls back to its id under the action phrase")
    void linkEventWithoutTitleFallsBackToId() throws Exception {
        var json = """
                            {
                              "task_id": "TASK-003", "role": "implement", "harness": "claude", "model": "sonnet",
                              "attempt": 1, "duration_seconds": 60, "tokens_so_far": 100,
                              "entries": [
                                {"timestamp": "14:03:40", "kind": "link", "tool_target": "submit:TASK-003"}
                              ]
                            }
                            """;
        var text = text(new WorkerActivityLevel("fix-relay", "execute", TaskActivity.fromJson(json)));
        assertAll(
                            () -> assertTrue(text.contains("submits TASK-003"), text),
                            () -> assertFalse(text.contains("submit:TASK-003"), text));
    }

    @Test
    @DisplayName("the activity pads the kind into a column and the head names the state word")
    void kindColumnAndHeadState() throws Exception {
        var json = """
                            {
                              "task_id": "TASK-9", "role": "implement", "harness": "claude", "model": "sonnet",
                              "attempt": 1, "duration_seconds": 360, "tokens_so_far": 48000,
                              "entries": [
                                {"timestamp": "14:02:11", "kind": "text", "content": "Reading the code"},
                                {"timestamp": "14:02:14", "kind": "tool_call", "tool_name": "read",
                                 "tool_target": "A.java"},
                                {"timestamp": "14:02:20", "kind": "file_changed", "files": ["A.java"]},
                                {"timestamp": "14:02:21", "kind": "question", "content": "Why?"}
                              ]
                            }
                            """;
        var level = new WorkerActivityLevel("fix-relay", "Fix Relay Transport", "execute", TaskActivity.fromJson(json));
        var en = level.rows("en").stream().map(TuiRow::line).toList();
        var de = level.rows("de").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
        var kindColumn = en.stream().filter(line -> line.contains("wrote") || line.contains("tool")
                            || line.contains("changed") || line.contains("asked"))
                            .map(WorkerActivityLevelTest::kindColumnOf)
                            .distinct().toList();
        assertAll(
                            () -> assertTrue(en.get(0).contains("running 6 min"), en.get(0)),
                            () -> assertEquals(1, kindColumn.size(), "kinds share one column: " + en),
                            () -> assertTrue(de.contains("l\u00e4uft"), de),
                            () -> assertTrue(de.contains("Tokens"), de)
        );
    }

    @Test
    @DisplayName("the activity breadcrumb names the plan by its title")
    void breadcrumbUsesPlanTitle() throws Exception {
        var level = new WorkerActivityLevel("fix-relay", "Fix Relay Transport", "execute", level().activity());
        assertAll(
                            () -> assertTrue(level.breadcrumb().startsWith("Fix Relay Transport"), level.breadcrumb()),
                            () -> assertFalse(level.breadcrumb().contains("fix-relay"), level.breadcrumb()));
    }

    @Test
    @EnabledOnOs({OS.MAC, OS.LINUX})
    @DisplayName("renders the mock's agent_started task with its catalogue word and restart action")
    void rendersMockAgentStartedTask() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
            var response = new UnixSocketHttpClient(runtime.socketPath()).send(
                                HttpRequest.get("/api/v1/plans/storage-v2/tasks/TASK-002/activity")
                                                    .withHeader("Authorization", "Bearer " + runtime.token()));
            assertEquals(200, response.status(), response.bodyText());

            var activity = TaskActivity.fromJson(response.bodyText());
            var level = new WorkerActivityLevel("storage-v2", "execute.storage", activity);
            var enText = level.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
            var deText = level.rows("de").stream().map(TuiRow::line).collect(Collectors.joining("\n"));

            assertAll(
                                () -> assertTrue(enText.contains("agent started"), enText),
                                () -> assertTrue(enText.contains("restarted"), enText),
                                () -> assertTrue(deText.contains("Agent gestartet"), deText),
                                () -> assertTrue(deText.contains("neu gestartet"), deText));
        }
    }

    private static int kindColumnOf(String line) {
        int column = -1;
        for (var marker : List.of("wrote", "tool", "changed", "asked")) {
            int index = line.indexOf(marker);
            if (index >= 0 && (column < 0 || index < column)) {
                column = index;
            }
        }
        return column;
    }
}
