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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.ActivityEntryKind;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;
import de.planmarshall.operator.tui.TuiViewStack;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("WorkerActivityLevel")
@EnableGeneratorController
class WorkerActivityLevelTest {

    /** The zone the expected times are written in. */
    private static final Clock UTC = Clock.fixed(Instant.parse("2026-12-23T15:00:00Z"), ZoneOffset.UTC);

    private static final String PATH = "pm-mcp-clients \u203a Fix Relay Transport \u203a execute";

    private static final String OFF_TRACK =
                        "\"off_track\":{\"signal\":\"repeating\",\"action\":\"show\",\"value\":5,\"threshold\":5}";

    private static final String ACTIVITY = activity(OFF_TRACK,
                        entry(1, "14:02:11", "harness", "text",
                                            "\"text\":\"Reading the relay's transport before changing it.\""),
                        entry(2, "14:02:14", "harness", "tool_call",
                                            "\"tool\":{\"name\":\"read\",\"target\":\"pm-relay/src/main/java/Transport.java\"}"),
                        entry(3, "14:02:20", "harness", "tool_call",
                                            "\"tool\":{\"name\":\"bash\",\"target\":\"./mvnw test\"}"),
                        entry(4, "14:02:21", "harness", "tool_result", "\"result\":{\"bytes\":2048,\"failed\":false}"),
                        entry(5, "14:02:58", "harness", "tool_result", "\"result\":{\"bytes\":4096,\"failed\":true}"),
                        entry(6, "14:03:41", "server", "question", "\"question_id\":\"Q-014\""));

    private static WorkerActivityLevel level(String json) throws IOException {
        return new WorkerActivityLevel("fix-relay", PATH, TaskActivity.fromJson(json), null, UTC, false);
    }

    private static WorkerActivityLevel level() throws IOException {
        return level(ACTIVITY);
    }

    private static String text(WorkerActivityLevel level) {
        return level.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
    }

    private static List<String> entryLines(WorkerActivityLevel level, String locale) {
        return level.rows(locale).stream().filter(row -> WorkerActivityLevel.isEntryRowId(row.id()))
                            .map(TuiRow::line).toList();
    }

    @Nested
    @DisplayName("one entry of each kind")
    class EachKind {

        @Test
        @DisplayName("draws in English: the result on the row of its call, nothing for a turn, a neutral word for an unknown kind")
        void english() throws Exception {
            assertEquals(ActivityKindsFixture.ENGLISH, entryLines(level(ActivityKindsFixture.ALL_KINDS), "en"));
        }

        @Test
        @DisplayName("draws every kind of the journal's list: a kind added to the list fails here until the fixture carries it")
        void carriesEveryKindOfTheList() throws Exception {
            var carried = TaskActivity.fromJson(ActivityKindsFixture.ALL_KINDS).entries().stream()
                                .map(ActivityEntry::knownKind).filter(Objects::nonNull)
                                .collect(Collectors.toSet());

            assertEquals(EnumSet.allOf(ActivityEntryKind.class), carried);
        }

        @Test
        @DisplayName("draws the same entries in German")
        void german() throws Exception {
            assertEquals(ActivityKindsFixture.GERMAN, entryLines(level(ActivityKindsFixture.ALL_KINDS), "de"));
        }

        @Test
        @DisplayName("keeps the row id of each entry's own position, so a result and a turn leave a gap")
        void rowIdsAreEntryPositions() throws Exception {
            var ids = level(ActivityKindsFixture.ALL_KINDS).rows("en").stream().map(TuiRow::id)
                                .filter(WorkerActivityLevel::isEntryRowId).toList();

            assertEquals(List.of("activity:entry:0", "activity:entry:1", "activity:entry:3", "activity:entry:5",
                                "activity:entry:6", "activity:entry:8", "activity:entry:9", "activity:entry:10",
                                "activity:entry:11", "activity:entry:12", "activity:entry:13", "activity:entry:14",
                                "activity:entry:15", "activity:entry:16"), ids);
        }

        @Test
        @DisplayName("never draws an unknown kind as what the model wrote")
        void unknownKindIsNotWrote() throws Exception {
            var lines = entryLines(level(activity("",
                                entry(1, "14:04:15", "harness", "assistant_text", "\"text\":\"hidden\""))), "en");

            assertEquals(List.of("  14:04:15  other     assistant_text"), lines);
        }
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
                            () -> assertTrue(text.contains("read pm-relay/src/main/java/Transport.java  2 KB")),
                            () -> assertTrue(text.contains("bash ./mvnw test  failed \u00b7 4 KB")),
                            () -> assertTrue(text.contains("asked")),
                            () -> assertTrue(text.contains("Q-014"))
        );
    }

    @Test
    @DisplayName("the warning sign of an off-track task carries the attention role, its text none")
    void offTrackSignIsAttention() throws Exception {
        var row = level().rows("en").stream().filter(candidate -> "activity:off_track".equals(candidate.id()))
                            .findFirst().orElseThrow();

        assertAll(
                            () -> assertEquals(TuiSegment.styled("\u26a0 ", Style.Role.ATTENTION), row.segments().get(0)),
                            () -> assertEquals(TuiSegment.plain("off track  repeating (5 of 5): shown"),
                                                row.segments().get(1)),
                            () -> assertEquals("\u26a0 off track  repeating (5 of 5): shown", row.line())
        );
    }

    @Test
    @DisplayName("an off-track task without a measured value shows the banner of the printed view")
    void offTrackWithoutAValue() throws Exception {
        var unmeasured = level(activity("\"off_track\":{\"signal\":\"no_progress\",\"action\":\"yield\"}",
                            entry(1, "14:02:11", "harness", "text", "\"text\":\"Reading.\"")));

        var row = unmeasured.rows("en").stream().filter(candidate -> "activity:off_track".equals(candidate.id()))
                            .findFirst().orElseThrow();

        assertEquals("\u26a0 off track  no progress: yielded", row.line());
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
    @DisplayName("a control sequence in a text, a tool target, a path and a destination is removed, never interpreted")
    void sanitizesControlSequences() throws Exception {
        var esc = "\\u001B[31m";
        var osc = "\\u001B]0;title\\u0007";
        var lines = entryLines(level(activity("",
                            entry(1, "14:02:11", "harness", "text", "\"text\":\"" + esc + "Injected" + osc + " text\""),
                            entry(2, "14:02:14", "harness", "tool_call",
                                                "\"tool\":{\"name\":\"" + esc + "bash\",\"target\":\"" + esc + "rm" + osc + " -rf\"}"),
                            entry(3, "14:03:02", "runtime", "file_changed", "\"path\":\"" + esc + "a/" + osc + "b.java\""),
                            entry(4, "14:04:00", "server", "egress",
                                                "\"egress\":{\"destination\":\"" + esc + "evil.example" + osc + ":443\"}"),
                            entry(5, "14:04:01", "server", "link",
                                                "\"link\":{\"rel\":\"" + esc + "odd\",\"target\":\"" + esc + "TASK-1\"}"),
                            entry(6, "14:04:02", "server", "question", "\"question_id\":\"" + esc + "Q-001\""),
                            entry(7, "14:04:03", "server", "attempt_end", "\"end\":\"" + esc + "odd_end\""),
                            entry(8, "14:04:04", "harness", esc + "odd", ""))), "en");

        assertEquals(List.of(
                            "  14:02:11  wrote     Injected text",
                            "  14:02:14  tool      bash rm -rf",
                            "  14:03:02  changed   a/b.java",
                            "  14:04:00  refused   connection to evil.example:443",
                            "  14:04:01  link      odd TASK-1",
                            "  14:04:02  asked     Q-001",
                            "  14:04:03  ended     attempt 1: odd_end",
                            "  14:04:04  other     odd"), lines);
    }

    @Test
    @DisplayName("a generated text, tool, path, destination and size are drawn as they came")
    void generatedValues() throws Exception {
        var text = Generators.letterStrings(8, 24).next();
        var tool = Generators.letterStrings(3, 8).next();
        var path = Generators.letterStrings(4, 12).next() + "/" + Generators.letterStrings(4, 12).next();
        var host = Generators.letterStrings(4, 12).next() + ".example:" + Generators.integers(1, 65535).next();
        var kilobytes = Generators.integers(1, 900).next();
        var lines = entryLines(level(activity("",
                            entry(1, "09:00:01", "harness", "text", "\"text\":\"" + text + "\""),
                            entry(2, "09:00:02", "harness", "tool_call",
                                                "\"tool\":{\"name\":\"" + tool + "\",\"target\":\"" + path + "\"}"),
                            entry(3, "09:00:03", "harness", "tool_result",
                                                "\"result\":{\"bytes\":" + kilobytes * 1024L + ",\"failed\":false}"),
                            entry(4, "09:00:04", "runtime", "file_changed", "\"path\":\"" + path + "\""),
                            entry(5, "09:00:05", "server", "egress", "\"egress\":{\"destination\":\"" + host + "\"}"))),
                            "en");

        assertEquals(List.of(
                            "  09:00:01  wrote     " + text,
                            "  09:00:02  tool      " + tool + " " + path + "  " + kilobytes + " KB",
                            "  09:00:04  changed   " + path,
                            "  09:00:05  refused   connection to " + host), lines);
    }

    @Test
    @DisplayName("an entry whose time is no instant keeps its cleaned text as the time")
    void timeThatIsNoInstant() throws Exception {
        var json = activity("", entry(1, "14:02:11", "harness", "text", "\"text\":\"x\"")
                            .replace("2026-12-23T14:02:11Z", "\\u001B[31msoon"));

        assertEquals(List.of("  soon  wrote     x"), entryLines(level(json), "en"));
    }

    @Test
    @DisplayName("a live update replaces the stream and keeps the task id")
    void updates() throws Exception {
        var level = level();
        var fresh = TaskActivity.fromJson(ACTIVITY.replace("14:02:11", "14:09:00"));
        level.update(fresh);
        assertAll(
                            () -> assertTrue(text(level).contains("14:09:00")),
                            () -> assertTrue(level.breadcrumb().startsWith(PATH)),
                            () -> assertTrue(level.breadcrumb().endsWith("TASK-003")),
                            () -> assertEquals("fix-relay", level.planId()),
                            () -> assertEquals("TASK-003", level.taskId())
        );
    }

    @Test
    @DisplayName("a result that arrives with a live update stands on the row of its call")
    void resultArrivesLater() throws Exception {
        var call = entry(1, "14:02:20", "harness", "tool_call", "\"tool\":{\"name\":\"bash\",\"target\":\"./mvnw test\"}");
        var level = level(activity("", call));
        var before = entryLines(level, "en");

        level.update(TaskActivity.fromJson(activity("", call,
                            entry(2, "14:02:58", "harness", "tool_result", "\"result\":{\"bytes\":4096,\"failed\":true}"))));

        assertAll(
                            () -> assertEquals(List.of("  14:02:20  tool      bash ./mvnw test"), before),
                            () -> assertEquals(List.of("  14:02:20  tool      bash ./mvnw test  failed \u00b7 4 KB"),
                                                entryLines(level, "en")));
    }

    @Test
    @DisplayName("the head shows the selected task's state and refreshes it with the task")
    void headUsesTaskState() throws Exception {
        var done = new WorkerActivityLevel("fix-relay", PATH,
                            TaskActivity.fromJson(ACTIVITY), "done", UTC, false);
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
    @DisplayName("the gap and the server-only note are named above the entries")
    void gapAndServerOnly() throws Exception {
        var json = "{\"task_id\":\"TASK-9\",\"role\":\"audit\",\"harness\":\"opencode\",\"model\":\"deepseek\","
                            + "\"attempt\":2,\"duration_seconds\":120,\"tokens_so_far\":100,\"entries\":["
                            + entry(4, "12:00:00", "server", "link", "\"link\":{\"rel\":\"submit\",\"target\":\"TASK-9\"}")
                            + "],\"server_only\":true}";
        var text = text(new WorkerActivityLevel("fix-relay", PATH, TaskActivity.fromJson(json)));
        assertAll(
                            () -> assertTrue(text.contains("3 older entries gave way"), text),
                            () -> assertTrue(text.contains("This harness reports no steps"), text),
                            () -> assertTrue(text.contains("submits TASK-9"), text)
        );
    }

    @Test
    @DisplayName("the PLAN-162 fixture names both models, and the head keeps the launch model")
    void fixtureModels() throws Exception {
        var level = new WorkerActivityLevel("fix-relay", PATH,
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
    @DisplayName("an entry's expansion follows the entry across trimming, entries open apart, and details rewrap")
    void expansionIdentitySurvivesTrimmingAndRewraps() throws Exception {
        var longText = "word ".repeat(30).strip();
        var first = entry(1, "14:02:11", "harness", "text", "\"text\":\"" + longText + "\"");
        var second = entry(2, "14:02:11", "harness", "text", "\"text\":\"" + longText + "\"");
        var tail = entry(3, "14:02:12", "harness", "text", "\"text\":\"tail\"");
        var level = level(activity("", first, second, tail));

        assertAll(
                            () -> assertFalse(level.openRow(null, "en", 120)),
                            () -> assertFalse(level.openRow("activity:subheader", "en", 120)),
                            () -> assertFalse(level.openRow("activity:entry:bad", "en", 120)),
                            () -> assertFalse(level.openRow("activity:entry:9", "en", 120)),
                            () -> assertTrue(level.openRow("activity:entry:1", "en", 120)),
                            () -> assertFalse(level.openRow("activity:entry:1", "en", 120)),
                            () -> assertTrue(level.openRow("activity:entry:0", "en", 120))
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

        level.update(TaskActivity.fromJson(activity("", second, tail)));
        var afterTrim = level.rows("en", 120);
        assertAll(
                            () -> assertNotNull(row(afterTrim, "activity:entry:1").details(),
                                                "the entry that survived the trim keeps its expansion"),
                            () -> assertNull(row(afterTrim, "activity:entry:2").details())
        );

        level.update(TaskActivity.fromJson(activity("", tail)), "done");
        assertAll(
                            () -> assertNull(row(level.rows("en", 120), "activity:entry:2").details(),
                                                "a trimmed entry's expansion is released"),
                            () -> assertTrue(text(level).contains("done 6 min"), text(level))
        );
    }

    @ParameterizedTest(name = "{0} is gone, {1} are left: {2}")
    @CsvSource(nullValues = "none", value = {
                        "2, 0 1 3 4, 3",
                        "2, 0 1 4, 1",
                        "4, 0 1, 1",
                        "0, 3 4, 3",
                        "2, 7 8, 7",
                        "2, 1 2 3, none"})
    @DisplayName("the nearest entry left takes the selection, the later one of two as near, never the head")
    void nearestEntryLeft(int gone, String left, @Nullable Integer nearest) {
        var before = rowsOf("0 1 2 3 4");

        var found = WorkerActivityLevel.nearestEntryLeft(before, "activity:entry:" + gone, rowsOf(left));

        assertEquals(nearest == null ? null : "activity:entry:" + nearest, found);
    }

    @Test
    @DisplayName("no entry takes the selection when none is left, or when the row gone was no entry")
    void noEntryIsNearest() {
        var before = rowsOf("0 1");
        var headOnly = List.of(TuiRow.leaf(WorkerActivityLevel.SUBHEADER_ROW_ID, "head"));

        assertAll(
                            () -> assertNull(WorkerActivityLevel.nearestEntryLeft(before, "activity:entry:1", headOnly)),
                            () -> assertNull(WorkerActivityLevel.nearestEntryLeft(before, "activity:gap", before)));
    }

    private static List<TuiRow> rowsOf(String entries) {
        var rows = new ArrayList<TuiRow>();
        rows.add(TuiRow.leaf(WorkerActivityLevel.SUBHEADER_ROW_ID, "head"));
        for (var entry : entries.split(" ")) {
            rows.add(TuiRow.leaf("activity:entry:" + entry, entry));
        }
        return rows;
    }

    @Nested
    @DisplayName("an entry of the live stream")
    class LiveEntry {

        private static String written(int seq, String words) {
            return entry(seq, "14:0" + seq + ":00", "harness", "text", "\"text\":\"" + words + "\"");
        }

        private static String word() {
            return Generators.letterStrings(6, 12).next();
        }

        private static ActivityEntry read(String json) throws IOException {
            return ActivityEntry.fromJson(json);
        }

        @Test
        @DisplayName("is added below the last one when its position is the next")
        void addsTheNext() throws Exception {
            var one = word();
            var words = word();
            var level = level(activity("\"server_only\":true," + OFF_TRACK, written(3, one)));

            var arrival = level.offer(read(written(4, words)));

            assertAll(
                                () -> assertEquals(WorkerActivityLevel.Arrival.ADDED, arrival),
                                () -> assertEquals(List.of("  14:03:00  wrote     " + one, "  14:04:00  wrote     " + words),
                                                    entryLines(level, "en")),
                                // The head, the banner and the notes of the read stay as they were.
                                () -> assertEquals(2, ActivityPages.gap(level.activity())),
                                () -> assertTrue(level.activity().serverOnly()),
                                () -> assertNotNull(level.activity().offTrack()),
                                () -> assertEquals("TASK-003", level.taskId()));
        }

        @Test
        @DisplayName("is kept by a read answered before it, and gives way to a read that holds its position")
        void staysAboveAnOlderAnswer() throws Exception {
            var one = written(1, word());
            var two = written(2, word());
            var three = written(3, word());
            var level = level(activity("", one));
            level.offer(read(two));
            level.offer(read(three));

            level.update(TaskActivity.fromJson(activity("", one, two)));
            var afterTheOlderAnswer = level.activity().entries().stream().map(ActivityEntry::seq).toList();
            level.update(TaskActivity.fromJson(activity("", one, two, three)));

            assertAll(
                                () -> assertEquals(List.of(1L, 2L, 3L), afterTheOlderAnswer),
                                () -> assertEquals(List.of(1L, 2L, 3L),
                                                    level.activity().entries().stream().map(ActivityEntry::seq).toList()));
        }

        @Test
        @DisplayName("is kept by the answer of an empty journal, and stays open where the operator opened it")
        void staysAboveAnEmptyAnswerAndOpen() throws Exception {
            var longText = (word() + " ").repeat(30).strip();
            var level = level(activity(""));
            level.offer(read(written(1, longText)));
            assertTrue(level.openRow("activity:entry:0", "en", 120));

            level.update(TaskActivity.fromJson(activity("")));

            var rows = level.rows("en", 120);
            assertAll(
                                () -> assertEquals(1, level.activity().entries().size()),
                                () -> assertNotNull(row(rows, "activity:entry:0").details(),
                                                    "the entry put back is the one that was opened"));
        }

        @Test
        @DisplayName("is dropped when the list holds its position, and an older one that it does not hold is added")
        void dropsAKnownPosition() throws Exception {
            var level = level(activity("", written(1, word()), written(3, word())));

            assertAll(
                                () -> assertEquals(WorkerActivityLevel.Arrival.KNOWN, level.offer(read(written(3, word())))),
                                () -> assertFalse(level.append(read(written(1, word())))),
                                () -> assertEquals(WorkerActivityLevel.Arrival.ADDED, level.offer(read(written(2, word())))),
                                () -> assertEquals(3, level.activity().entries().size()));
        }

        @Test
        @DisplayName("is not added when its position jumps past the next one, and is added once after the read")
        void reportsAJump() throws Exception {
            var level = level(activity("", written(1, word())));
            var jumped = read(written(3, word()));

            var arrival = level.offer(jumped);

            assertAll(
                                () -> assertEquals(WorkerActivityLevel.Arrival.GAP, arrival),
                                () -> assertEquals(1, level.activity().entries().size()),
                                () -> assertTrue(level.append(jumped)),
                                () -> assertFalse(level.append(jumped)),
                                () -> assertEquals(2, level.activity().entries().size()));
        }

        @Test
        @DisplayName("is never a jump on a list that holds no position, and never known without a position")
        void measuresNothingWithoutAPosition() throws Exception {
            var empty = level(activity(""));
            var unnumbered = level(activity("", written(0, word())));

            assertAll(
                                () -> assertEquals(WorkerActivityLevel.Arrival.ADDED, empty.offer(read(written(5, word())))),
                                () -> assertEquals(WorkerActivityLevel.Arrival.ADDED,
                                                    unnumbered.offer(read(written(0, word())))),
                                () -> assertEquals(WorkerActivityLevel.Arrival.ADDED,
                                                    unnumbered.offer(read(written(7, word())))),
                                () -> assertEquals(3, unnumbered.activity().entries().size()));
        }

        @Test
        @DisplayName("leaves an opened entry open on its own row, also below an equal one")
        void keepsTheOpenedEntry() throws Exception {
            var longText = (word() + " ").repeat(30).strip();
            var level = level(activity("", written(0, longText), written(2, word())));
            assertTrue(level.openRow("activity:entry:0", "en", 120));

            level.offer(read(written(0, longText)));
            level.offer(read(written(3, word())));

            var rows = level.rows("en", 120);
            assertAll(
                                () -> assertNotNull(row(rows, "activity:entry:0").details()),
                                () -> assertNull(row(rows, "activity:entry:1").details()),
                                () -> assertNull(row(rows, "activity:entry:2").details(),
                                                    "the equal entry below is not the one that was opened"),
                                () -> assertNull(row(rows, "activity:entry:3").details()));
        }
    }

    @Nested
    @DisplayName("the row of an entry")
    class RowOfAnEntry {

        private static final int WIDTH = 120;

        /** The level's rows on a stack, as the full-screen view holds them, with one entry selected. */
        private static TuiViewStack stackOn(WorkerActivityLevel level, String words) {
            var stack = new TuiViewStack();
            stack.push(TuiLevel.of(TuiLevel.Kind.PLAN_ACTIVITY, "fix-relay/TASK-003", "activity"),
                                level.rows("en", WIDTH), null);
            var chosen = stack.rows().stream().filter(row -> row.line().contains(words)).findFirst().orElseThrow();
            assertTrue(stack.select(chosen.id()));
            return stack;
        }

        @ParameterizedTest(name = "position of the entries counted by {0}")
        @ValueSource(ints = {0, 1})
        @DisplayName("keeps its name when a read answers without the entries before it, with and without a position")
        void keepsItsNameAcrossATrim(int step) throws Exception {
            var chosenWords = "chosen " + Generators.letterStrings(6, 12).next();
            var gone = entry(step, "14:01:00", "harness", "text", "\"text\":\"gone " + Generators.letterStrings(6, 12).next() + "\"");
            var chosen = entry(2 * step, "14:02:00", "harness", "text", "\"text\":\"" + chosenWords + "\"");
            var later = entry(3 * step, "14:03:00", "harness", "text", "\"text\":\"later " + Generators.letterStrings(6, 12).next() + "\"");
            var level = level(activity("", gone, chosen, later));
            var stack = stackOn(level, chosenWords);

            level.update(TaskActivity.fromJson(activity("", chosen, later)));
            stack.refresh(level.rows("en", WIDTH));

            var selected = Objects.requireNonNull(stack.selected());
            assertAll(
                                () -> assertTrue(selected.line().contains(chosenWords), selected.line()),
                                () -> assertTrue(level.openRow(selected.id(), "en", 30), "the selected entry opens"),
                                () -> assertNotNull(row(level.rows("en", 30), selected.id()).details()));
        }
    }

    private static TuiRow row(List<TuiRow> rows, String id) {
        return rows.stream().filter(row -> row.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("an activity that draws no entry says so, and the last row is the newest entry")
    void emptyAndLastRow() throws Exception {
        var empty = new WorkerActivityLevel("fix-relay", PATH,
                            TaskActivity.fromJson("{\"task_id\":\"T-1\",\"entries\":[]}"));
        var endedEmpty = new WorkerActivityLevel("fix-relay", PATH,
                            TaskActivity.fromJson("{\"task_id\":\"T-1\",\"entries\":[]}"), "done", UTC, false);
        var onlyTurn = level(activity("", entry(1, "14:03:05", "harness", "turn", "\"stop_reason\":\"end_turn\"")));
        var level = level();

        assertAll(
                            () -> assertTrue(text(empty).contains("No activity entries yet.")),
                            () -> assertTrue(text(endedEmpty).contains("No activity recorded."), text(endedEmpty)),
                            () -> assertEquals("activity:empty", empty.lastRowId()),
                            () -> assertTrue(text(onlyTurn).contains("No activity entries yet."), text(onlyTurn)),
                            () -> assertEquals(List.of(), entryLines(onlyTurn, "en")),
                            () -> assertEquals("activity:entry:5", level.lastRowId()));
    }

    @Test
    @DisplayName("a link prints what the link does and the id of its target, for each of the six relations")
    void linkPrintsActionAndTargetId() {
        var json = activity("",
                            entry(1, "14:03:40", "server", "link", "\"link\":{\"rel\":\"ack\",\"target\":\"TASK-003\"}"),
                            entry(2, "14:03:41", "server", "link", "\"link\":{\"rel\":\"submit\",\"target\":\"TASK-003\"}"),
                            entry(3, "14:03:42", "server", "link", "\"link\":{\"rel\":\"ask\",\"target\":\"Q-014\"}"),
                            entry(4, "14:03:43", "server", "link", "\"link\":{\"rel\":\"consult\",\"target\":\"architect\"}"),
                            entry(5, "14:03:44", "server", "link", "\"link\":{\"rel\":\"yield\",\"target\":null}"),
                            entry(6, "14:03:45", "server", "link", "\"link\":{\"rel\":\"infeasible\",\"target\":\"TASK-003\"}"),
                            entry(7, "14:03:46", "server", "link", "\"link\":{\"rel\":\"next\",\"target\":\"TASK-004\"}"),
                            entry(8, "14:03:47", "server", "link", ""));

        assertAll(
                            () -> assertEquals(List.of(
                                                "  14:03:40  link      acknowledges TASK-003",
                                                "  14:03:41  link      submits TASK-003",
                                                "  14:03:42  link      asks Q-014",
                                                "  14:03:43  link      consults architect",
                                                "  14:03:44  link      yields",
                                                "  14:03:45  link      reports infeasible TASK-003",
                                                "  14:03:46  link      next TASK-004",
                                                "  14:03:47  link"), entryLines(level(json), "en")),
                            () -> assertEquals(List.of(
                                                "  14:03:40  Link      best\u00e4tigt TASK-003",
                                                "  14:03:41  Link      \u00fcbergibt TASK-003",
                                                "  14:03:42  Link      fragt Q-014",
                                                "  14:03:43  Link      konsultiert architect",
                                                "  14:03:44  Link      gibt ab",
                                                "  14:03:45  Link      meldet undurchf\u00fchrbar TASK-003",
                                                "  14:03:46  Link      next TASK-004",
                                                "  14:03:47  Link"), entryLines(level(json), "de")));
    }

    @Test
    @DisplayName("the activity pads the kind into a column and the head names the state word")
    void kindColumnAndHeadState() throws Exception {
        var json = activity("",
                            entry(1, "14:02:11", "harness", "text", "\"text\":\"Reading the code\""),
                            entry(2, "14:02:14", "harness", "tool_call", "\"tool\":{\"name\":\"read\",\"target\":\"A.java\"}"),
                            entry(3, "14:02:20", "runtime", "file_changed", "\"path\":\"A.java\""),
                            entry(4, "14:02:21", "server", "question", "\"question_id\":\"Q-001\""));
        var level = new WorkerActivityLevel("fix-relay", PATH, TaskActivity.fromJson(json));
        var en = level.rows("en").stream().map(TuiRow::line).toList();
        var de = level.rows("de").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
        var bodyColumn = en.stream().skip(1).map(WorkerActivityLevelTest::bodyColumnOf).distinct().toList();
        assertAll(
                            () -> assertTrue(en.get(0).contains("running 6 min"), en.get(0)),
                            () -> assertEquals(List.of(22), bodyColumn, "the bodies share one column: " + en),
                            () -> assertTrue(de.contains("l\u00e4uft"), de),
                            () -> assertTrue(de.contains("Tokens"), de)
        );
    }

    @Test
    @DisplayName("the path goes on from the plan's own to the task (CR2-110)")
    void breadcrumbGoesOnFromThePlan() throws Exception {
        assertEquals(PATH + " \u203a TASK-003", level().breadcrumb());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("an opened entry says its text under where the row says it, without time and kind (CR2-113)")
    void openedEntryIsNoSecondRow(String locale) throws Exception {
        var words = Stream.generate(Generators.letterStrings(6, 9)::next).limit(30).toList();
        var level = level(activity("", entry(1, "14:02:11", "harness", "text",
                            "\"text\":\"" + String.join(" ", words) + "\"")));

        assertTrue(level.openRow("activity:entry:0", locale, 80));

        var details = Objects.requireNonNull(row(level.rows(locale, 80), "activity:entry:0").details());
        var column = entryLines(level, locale).getFirst().indexOf(words.getFirst());
        assertAll(
                            () -> assertEquals(words, List.of(details.strip().split("\\s+")), "the whole text and nothing else"),
                            // The view draws a detail two cells further in than its row.
                            () -> assertTrue(details.lines().allMatch(line -> line.startsWith(" ".repeat(column - 2))
                                                && line.charAt(column - 2) != ' '), details),
                            () -> assertTrue(details.lines().allMatch(line -> TuiLayout.displayWidth(line) <= 74), details),
                            () -> assertFalse(level.opens("activity:entry:0", locale, 80), "an open entry opens nothing more"));
    }

    @Test
    @DisplayName("an entry its row shows whole opens nothing, and the same entry opens where the row cuts it (CR2-113)")
    void entryThatFitsOpensNothing() throws Exception {
        var text = "say " + Generators.letterStrings(20, 24).next();
        var level = level(activity("", entry(1, "14:02:11", "harness", "text", "\"text\":\"" + text + "\"")));
        // The row takes 22 cells before the text, the cursor two and the end of the line one.
        int fits = 22 + text.length() + 3;

        assertAll(
                            () -> assertFalse(level.opens("activity:entry:0", "en", fits)),
                            () -> assertFalse(level.openRow("activity:entry:0", "en", fits)),
                            () -> assertNull(row(level.rows("en", fits), "activity:entry:0").details()),
                            () -> assertTrue(level.opens("activity:entry:0", "en", fits - 1)),
                            () -> assertTrue(level.openRow("activity:entry:0", "en", fits - 1)));
    }

    @Test
    @DisplayName("in the ASCII table an entry is measured as it is written: one cell becomes three (CR2-113)")
    void entryIsMeasuredAsWritten() throws Exception {
        var text = Generators.letterStrings(20, 24).next() + "\u2026";
        var activity = TaskActivity.fromJson(activity("", entry(1, "14:02:11", "harness", "text", "\"text\":\"" + text + "\"")));
        int fits = 22 + text.length() + 3;

        assertAll(
                            () -> assertFalse(new WorkerActivityLevel("p", PATH, activity, null, UTC, false).opens("activity:entry:0", "en", fits)),
                            () -> assertTrue(new WorkerActivityLevel("p", PATH, activity, null, UTC, true).opens("activity:entry:0", "en", fits + 1)),
                            () -> assertFalse(new WorkerActivityLevel("p", PATH, activity, null, UTC, true).opens("activity:entry:0", "en", fits + 2)));
    }

    @Test
    @DisplayName("in the ASCII table the opened text stands under where the written row says it (CR2-113)")
    void openedTextStandsUnderTheWrittenRow() throws Exception {
        var path = Generators.letterStrings(60, 70).next();
        var level = new WorkerActivityLevel("p", PATH, TaskActivity.fromJson(activity("",
                            entry(1, "14:02:11", "harness", "file_changed", "\"path\":\"" + path + "\""))), null, UTC, true);
        assertTrue(level.openRow("activity:entry:0", "de", 60));

        var opened = row(level.rows("de", 60), "activity:entry:0");

        // The view draws a detail two cells further in than its row.
        assertEquals(Glyphs.ascii(opened.line()).indexOf(path) - 2,
                            Objects.requireNonNull(opened.details()).lines().findFirst().orElseThrow().indexOf(path.substring(0, 9)));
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
            var level = new WorkerActivityLevel("storage-v2", PATH, activity);
            var enText = level.rows("en").stream().map(TuiRow::line).collect(Collectors.joining("\n"));
            var deText = level.rows("de").stream().map(TuiRow::line).collect(Collectors.joining("\n"));

            assertAll(
                                () -> assertTrue(enText.contains("agent started"), enText),
                                () -> assertTrue(enText.contains("restarted"), enText),
                                () -> assertTrue(deText.contains("Agent gestartet"), deText),
                                () -> assertTrue(deText.contains("neu gestartet"), deText));
        }
    }

    /**
     * @param line an entry's line
     * @return the column its body starts in: after the indent, the time, the separator and the kind's column
     */
    private static int bodyColumnOf(String line) {
        var afterTime = line.indexOf("  ", 4) + 2;
        var kindEnd = line.indexOf(' ', afterTime);
        int column = kindEnd;
        while (column < line.length() && line.charAt(column) == ' ') {
            column++;
        }
        return column;
    }
}
