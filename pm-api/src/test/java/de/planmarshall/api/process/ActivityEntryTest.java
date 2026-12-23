/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.process;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The entry of a worker's activity as the runtime writes it into the task's journal (PM-WORK-7): one
 * entry of each of the twelve kinds in the form of the journal's closed schema, the members a reader
 * finds in it, and what a reader does with a kind or a member it does not know.
 */
@DisplayName("ActivityEntry reads the journal entry of the runtime")
@EnableGeneratorController
class ActivityEntryTest {

    private static final String HEAD = "\"format_version\":1,\"seq\":%d,\"attempt\":%d,\"source\":\"%s\","
            + "\"kind\":\"%s\",\"at\":\"2026-12-23T14:02:11Z\"";

    private static ActivityEntry read(long seq, int attempt, String source, String kind, String members)
            throws Exception {
        return ActivityEntry.fromJson("{" + HEAD.formatted(seq, attempt, source, kind)
                + (members.isEmpty() ? "" : "," + members) + "}");
    }

    @Nested
    @DisplayName("one entry of each kind")
    class EachKind {

        @Test
        @DisplayName("should read the head every entry carries")
        void shouldReadHead() throws Exception {
            var seq = (long) Generators.integers(1, 100_000).next();
            var attempt = Generators.integers(1, 9).next();

            var entry = read(seq, attempt, "harness", "text", "\"text\":\"x\"");

            assertAll(
                    () -> assertEquals(seq, entry.seq()),
                    () -> assertEquals(attempt, entry.attempt()),
                    () -> assertEquals("harness", entry.source()),
                    () -> assertEquals("text", entry.kind()),
                    () -> assertEquals(ActivityEntryKind.TEXT, entry.knownKind()),
                    () -> assertEquals("2026-12-23T14:02:11Z", entry.at()));
        }

        @Test
        @DisplayName("should read text with its text and its cut mark")
        void shouldReadText() throws Exception {
            var entry = read(1, 1, "harness", "text",
                    "\"text\":\"Reading the transport.\",\"truncated\":true");

            assertAll(
                    () -> assertEquals("Reading the transport.", entry.text()),
                    () -> assertTrue(entry.truncated()));
        }

        @Test
        @DisplayName("should read tool_call with the tool's name and target, and a null target")
        void shouldReadToolCall() throws Exception {
            var entry = read(2, 1, "harness", "tool_call",
                    "\"tool\":{\"name\":\"bash\",\"target\":\"./mvnw -pl pm-relay test\"}");
            var bare = read(3, 1, "harness", "tool_call", "\"tool\":{\"name\":\"todo\",\"target\":null}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.TOOL_CALL, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Tool("bash", "./mvnw -pl pm-relay test"), entry.tool()),
                    () -> assertEquals(new ActivityEntry.Tool("todo", null), bare.tool()));
        }

        @Test
        @DisplayName("should read tool_result with its size and its failure")
        void shouldReadToolResult() throws Exception {
            var entry = read(4, 1, "harness", "tool_result", "\"result\":{\"bytes\":4096,\"failed\":true}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.TOOL_RESULT, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Result(4096L, true), entry.result()));
        }

        @Test
        @DisplayName("should read file_changed with its one path, from the harness and from the runtime")
        void shouldReadFileChanged() throws Exception {
            var entry = read(5, 1, "runtime", "file_changed", "\"path\":\"pm-relay/src/Transport.java\"");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.FILE_CHANGED, entry.knownKind()),
                    () -> assertEquals("runtime", entry.source()),
                    () -> assertEquals("pm-relay/src/Transport.java", entry.path()));
        }

        @Test
        @DisplayName("should read turn with its stop reason and read past its usage")
        void shouldReadTurn() throws Exception {
            var entry = read(6, 1, "harness", "turn",
                    "\"stop_reason\":\"tool_use\",\"usage\":{\"input_tokens\":1200,\"cost_usd\":\"unmeasured\"}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.TURN, entry.knownKind()),
                    () -> assertEquals("tool_use", entry.stopReason()),
                    () -> assertFalse(entry.toMap().containsKey("usage")));
        }

        @Test
        @DisplayName("should read link with its relation and its target as two members")
        void shouldReadLink() throws Exception {
            var entry = read(7, 1, "server", "link", "\"link\":{\"rel\":\"submit\",\"target\":\"TASK-003\"}");
            var bare = read(8, 1, "server", "link", "\"link\":{\"rel\":\"yield\",\"target\":null}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.LINK, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Link("submit", "TASK-003"), entry.link()),
                    () -> assertEquals(new ActivityEntry.Link("yield", null), bare.link()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"question", "answer_ack"})
        @DisplayName("should read question and answer_ack with the question's id")
        void shouldReadQuestionId(String kind) throws Exception {
            var entry = read(9, 1, "server", kind, "\"question_id\":\"Q-014\"");

            assertAll(
                    () -> assertEquals(kind, entry.kind()),
                    () -> assertNotNull(entry.knownKind()),
                    () -> assertEquals("Q-014", entry.questionId()));
        }

        @Test
        @DisplayName("should read signal with the signal and the action taken")
        void shouldReadSignal() throws Exception {
            var entry = read(10, 1, "server", "signal",
                    "\"signal\":{\"signal\":\"repeating\",\"action\":\"nudge\"}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.SIGNAL, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Signal("repeating", "nudge"), entry.signal()));
        }

        @Test
        @DisplayName("should read egress with the refused destination")
        void shouldReadEgress() throws Exception {
            var entry = read(11, 1, "server", "egress", "\"egress\":{\"destination\":\"example.org:443\"}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.EGRESS, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Egress("example.org:443"), entry.egress()));
        }

        @Test
        @DisplayName("should read model_differs with both models")
        void shouldReadModelDiffers() throws Exception {
            var entry = read(12, 1, "server", "model_differs",
                    "\"launch_model\":\"sonnet\",\"served_model\":\"sonnet-5.5\"");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.MODEL_DIFFERS, entry.knownKind()),
                    () -> assertEquals("sonnet", entry.launchModel()),
                    () -> assertEquals("sonnet-5.5", entry.servedModel()));
        }

        @Test
        @DisplayName("should read attempt_end with the attempt's end and its unmapped lines")
        void shouldReadAttemptEnd() throws Exception {
            var entry = read(13, 2, "server", "attempt_end", "\"end\":\"submitted\",\"unmapped_lines\":3");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.ATTEMPT_END, entry.knownKind()),
                    () -> assertEquals("submitted", entry.end()),
                    () -> assertEquals(3L, entry.unmappedLines()));
        }
    }

    @Nested
    @DisplayName("the closed list of kinds")
    class Kinds {

        @Test
        @DisplayName("should hold the twelve kinds of the journal's schema, in its order")
        void shouldHoldTheTwelveKinds() {
            assertEquals(
                    List.of("text", "tool_call", "tool_result", "file_changed", "turn", "link", "question",
                            "answer_ack", "signal", "egress", "model_differs", "attempt_end"),
                    Arrays.stream(ActivityEntryKind.values()).map(ActivityEntryKind::value).toList());
        }

        @ParameterizedTest
        @ValueSource(strings = {"reasoning", "assistant_text", "tool", "wrote", "changed", "asked", "TEXT", ""})
        @DisplayName("should keep a kind outside the list as unknown and never turn it into text")
        void shouldKeepAnUnknownKind(String kind) throws Exception {
            var entry = read(1, 1, "harness", kind, "\"text\":\"x\"");

            assertAll(
                    () -> assertEquals(kind, entry.kind()),
                    () -> assertNull(entry.knownKind()),
                    () -> assertNull(ActivityEntryKind.fromValue(kind)));
        }

        @Test
        @DisplayName("should read an entry without a kind as unknown")
        void shouldReadAMissingKindAsUnknown() throws Exception {
            var entry = ActivityEntry.fromJson("{\"seq\":1,\"attempt\":1,\"at\":\"2026-12-23T14:02:11Z\"}");

            assertAll(
                    () -> assertEquals("", entry.kind()),
                    () -> assertNull(entry.knownKind()),
                    () -> assertNull(ActivityEntryKind.fromValue(null)));
        }
    }

    @Nested
    @DisplayName("a member a reader cannot use")
    class Lenient {

        @Test
        @DisplayName("should drop a member of the wrong type and keep the rest of the entry")
        void shouldDropAMemberOfTheWrongType() throws Exception {
            var entry = read(1, 1, "harness", "tool_call",
                    "\"tool\":7,\"result\":\"big\",\"link\":null,\"signal\":[],\"egress\":true,"
                            + "\"text\":{},\"path\":4,\"truncated\":\"yes\",\"unmapped_lines\":[]");

            assertAll(
                    () -> assertEquals("tool_call", entry.kind()),
                    () -> assertNull(entry.tool()),
                    () -> assertNull(entry.result()),
                    () -> assertNull(entry.link()),
                    () -> assertNull(entry.signal()),
                    () -> assertNull(entry.egress()),
                    () -> assertNull(entry.text()),
                    () -> assertNull(entry.path()),
                    () -> assertFalse(entry.truncated()),
                    () -> assertNull(entry.unmappedLines()));
        }

        @Test
        @DisplayName("should drop a nested member that lacks what its schema requires")
        void shouldDropAnIncompleteNestedMember() throws Exception {
            var entry = read(1, 1, "server", "link",
                    "\"tool\":{\"target\":\"a\"},\"result\":{\"failed\":true},\"link\":{\"target\":\"TASK-1\"},"
                            + "\"signal\":{\"signal\":\"repeating\"},\"egress\":{}");

            assertAll(
                    () -> assertNull(entry.tool()),
                    () -> assertNull(entry.result()),
                    () -> assertNull(entry.link()),
                    () -> assertNull(entry.signal()),
                    () -> assertNull(entry.egress()));
        }

        @Test
        @DisplayName("should read the members core does not write as nothing")
        void shouldNotReadTheOldFlatForm() throws Exception {
            var content = Generators.letterStrings(4, 12).next();

            var entry = ActivityEntry.fromJson("{\"timestamp\":\"14:02:20\",\"time\":\"14:02:20\",\"kind\":"
                    + "\"tool_call\",\"tool_name\":\"bash\",\"tool_target\":\"./mvnw test\",\"tool_failed\":true,"
                    + "\"size\":\"4 KiB\",\"content\":\"" + content + "\",\"files\":[\"a\"],\"questions\":[\"b\"],"
                    + "\"target_title\":\"Fix\",\"tool_target_title\":\"Fix\"}");

            assertAll(
                    () -> assertEquals("", entry.at()),
                    () -> assertNull(entry.tool()),
                    () -> assertNull(entry.result()),
                    () -> assertNull(entry.text()),
                    () -> assertNull(entry.path()),
                    () -> assertFalse(entry.toJson().contains(content)));
        }

        @Test
        @DisplayName("should refuse a document that is not an object")
        void shouldRefuseANonObject() {
            assertThrows(JsonFormatException.class, () -> ActivityEntry.fromJson("[]"));
        }
    }

    @Nested
    @DisplayName("writing")
    class Writing {

        @Test
        @DisplayName("should write an entry in the schema's form and read it back equal")
        void shouldRoundTrip() throws Exception {
            var json = "{\"format_version\":1,\"seq\":7,\"attempt\":2,\"source\":\"server\",\"kind\":\"link\","
                    + "\"at\":\"2026-12-23T14:03:40Z\",\"link\":{\"rel\":\"submit\",\"target\":\"TASK-003\"}}";

            var entry = ActivityEntry.fromJson(json);

            assertAll(
                    () -> assertEquals(JsonTree.parse(json), JsonTree.parse(entry.toJson())),
                    () -> assertEquals(entry, ActivityEntry.fromJson(entry.toJson())));
        }

        @Test
        @DisplayName("should write every member an entry carries")
        void shouldWriteEveryMember() throws Exception {
            var json = "{\"format_version\":1,\"seq\":1,\"attempt\":1,\"source\":\"harness\",\"kind\":\"text\","
                    + "\"at\":\"2026-12-23T14:02:11Z\",\"text\":\"t\",\"truncated\":true,"
                    + "\"tool\":{\"name\":\"read\",\"target\":null},\"result\":{\"bytes\":12,\"failed\":false},"
                    + "\"path\":\"a/b\",\"stop_reason\":\"end_turn\",\"link\":{\"rel\":\"ask\",\"target\":null},"
                    + "\"question_id\":\"Q-001\",\"signal\":{\"signal\":\"edit_churn\",\"action\":\"show\"},"
                    + "\"egress\":{\"destination\":\"example.org:443\"},\"launch_model\":\"a\","
                    + "\"served_model\":\"b\",\"end\":\"submitted\",\"unmapped_lines\":0}";

            var entry = ActivityEntry.fromJson(json);

            assertEquals(JsonTree.parse(json), JsonTree.parse(entry.toJson()));
        }
    }

    @Nested
    @DisplayName("ActivityEvent")
    class Event {

        @Test
        @DisplayName("should read the entry as the event's payload")
        void shouldReadTheEntryAsThePayload() throws Exception {
            var seq = (long) Generators.integers(1, 100_000).next();
            var json = "{" + HEAD.formatted(seq, 1, "harness", "tool_result")
                    + ",\"result\":{\"bytes\":10,\"failed\":false}}";

            var event = ActivityEvent.fromJson(json);

            assertAll(
                    () -> assertEquals("activity", ActivityEvent.EVENT_NAME),
                    () -> assertEquals(ActivityEntry.fromJson(json), event.entry()),
                    () -> assertEquals(seq, event.entry().seq()),
                    () -> assertEquals(JsonTree.parse(json), JsonTree.parse(event.toJson())));
        }

        @Test
        @DisplayName("should not read the entry from a member named entry")
        void shouldNotReadTheWrappedForm() throws Exception {
            var event = ActivityEvent.fromJson("{\"plan_id\":\"p\",\"task_id\":\"TASK-1\",\"entry\":{"
                    + HEAD.formatted(4, 1, "harness", "text") + ",\"text\":\"x\"}}");

            assertAll(
                    () -> assertEquals("", event.entry().kind()),
                    () -> assertEquals(0L, event.entry().seq()),
                    () -> assertNull(event.entry().text()));
        }

        @Test
        @DisplayName("should refuse a payload that is not an object")
        void shouldRefuseANonObject() {
            assertThrows(JsonFormatException.class, () -> ActivityEvent.fromJson("\"x\""));
        }
    }
}
