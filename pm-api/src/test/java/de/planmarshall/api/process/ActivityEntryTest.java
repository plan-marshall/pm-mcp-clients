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

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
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
            + "\"kind\":\"%s\",\"at\":\"%s\"";

    /** The instant the entries of one test carry. */
    private String at = "";

    @BeforeEach
    void generateTheInstant() {
        at = Instant.ofEpochSecond(Generators.integers(0, Integer.MAX_VALUE).next()).toString();
    }

    /** A generated word of letters, which needs no escaping in the JSON a test writes. */
    private static String word() {
        return Generators.letterStrings(3, 12).next();
    }

    private ActivityEntry read(long seq, int attempt, String source, String kind, String members)
            throws Exception {
        return ActivityEntry.fromJson("{" + HEAD.formatted(seq, attempt, source, kind, at)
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
                    () -> assertEquals(at, entry.at()));
        }

        @Test
        @DisplayName("should read text with its text and its cut mark")
        void shouldReadText() throws Exception {
            var text = word();

            var entry = read(1, 1, "harness", "text", "\"text\":\"" + text + "\",\"truncated\":true");

            assertAll(
                    () -> assertEquals(text, entry.text()),
                    () -> assertTrue(entry.truncated()));
        }

        @Test
        @DisplayName("should read tool_call with the tool's name and target, and a null target")
        void shouldReadToolCall() throws Exception {
            var name = word();
            var target = word();

            var entry = read(2, 1, "harness", "tool_call",
                    "\"tool\":{\"name\":\"" + name + "\",\"target\":\"" + target + "\"}");
            var bare = read(3, 1, "harness", "tool_call", "\"tool\":{\"name\":\"" + name + "\",\"target\":null}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.TOOL_CALL, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Tool(name, target), entry.tool()),
                    () -> assertEquals(new ActivityEntry.Tool(name, null), bare.tool()));
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        @DisplayName("should read tool_result with its size and its failure")
        void shouldReadToolResult(boolean failed) throws Exception {
            var bytes = (long) Generators.integers(0, 1_000_000).next();

            var entry = read(4, 1, "harness", "tool_result",
                    "\"result\":{\"bytes\":" + bytes + ",\"failed\":" + failed + "}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.TOOL_RESULT, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Result(bytes, failed), entry.result()));
        }

        @Test
        @DisplayName("should read file_changed with its one path, from the harness and from the runtime")
        void shouldReadFileChanged() throws Exception {
            var path = word() + "/" + word() + ".java";

            var entry = read(5, 1, "runtime", "file_changed", "\"path\":\"" + path + "\"");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.FILE_CHANGED, entry.knownKind()),
                    () -> assertEquals("runtime", entry.source()),
                    () -> assertEquals(path, entry.path()));
        }

        @Test
        @DisplayName("should read turn with its stop reason and read past its usage")
        void shouldReadTurn() throws Exception {
            var stopReason = word();
            var tokens = Generators.integers(1, 100_000).next();

            var entry = read(6, 1, "harness", "turn", "\"stop_reason\":\"" + stopReason
                    + "\",\"usage\":{\"input_tokens\":" + tokens + ",\"cost_usd\":\"unmeasured\"}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.TURN, entry.knownKind()),
                    () -> assertEquals(stopReason, entry.stopReason()),
                    () -> assertFalse(entry.toMap().containsKey("usage")));
        }

        @Test
        @DisplayName("should read link with its relation and its target as two members")
        void shouldReadLink() throws Exception {
            var target = word();

            var entry = read(7, 1, "server", "link", "\"link\":{\"rel\":\"submit\",\"target\":\"" + target + "\"}");
            var bare = read(8, 1, "server", "link", "\"link\":{\"rel\":\"yield\",\"target\":null}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.LINK, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Link("submit", target), entry.link()),
                    () -> assertEquals(new ActivityEntry.Link("yield", null), bare.link()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"question", "answer_ack"})
        @DisplayName("should read question and answer_ack with the question's id")
        void shouldReadQuestionId(String kind) throws Exception {
            var questionId = "Q-" + Generators.integers(100, 999_999).next();

            var entry = read(9, 1, "server", kind, "\"question_id\":\"" + questionId + "\"");

            assertAll(
                    () -> assertEquals(kind, entry.kind()),
                    () -> assertNotNull(entry.knownKind()),
                    () -> assertEquals(questionId, entry.questionId()));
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
            var destination = word() + ".example.org:" + Generators.integers(1, 65_535).next();

            var entry = read(11, 1, "server", "egress", "\"egress\":{\"destination\":\"" + destination + "\"}");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.EGRESS, entry.knownKind()),
                    () -> assertEquals(new ActivityEntry.Egress(destination), entry.egress()));
        }

        @Test
        @DisplayName("should read model_differs with both models")
        void shouldReadModelDiffers() throws Exception {
            var launched = word();
            var served = word();

            var entry = read(12, 1, "server", "model_differs",
                    "\"launch_model\":\"" + launched + "\",\"served_model\":\"" + served + "\"");

            assertAll(
                    () -> assertEquals(ActivityEntryKind.MODEL_DIFFERS, entry.knownKind()),
                    () -> assertEquals(launched, entry.launchModel()),
                    () -> assertEquals(served, entry.servedModel()));
        }

        @Test
        @DisplayName("should read attempt_end with the attempt's end and its unmapped lines")
        void shouldReadAttemptEnd() throws Exception {
            var unmapped = (long) Generators.integers(0, 10_000).next();

            var entry = read(13, 2, "server", "attempt_end", "\"end\":\"submitted\",\"unmapped_lines\":" + unmapped);

            assertAll(
                    () -> assertEquals(ActivityEntryKind.ATTEMPT_END, entry.knownKind()),
                    () -> assertEquals("submitted", entry.end()),
                    () -> assertEquals(unmapped, entry.unmappedLines()));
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
            var entry = ActivityEntry.fromJson("{\"seq\":1,\"attempt\":1,\"at\":\"" + at + "\"}");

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
        @DisplayName("should read a number a string spells as a member of the wrong type")
        void shouldDropANumberAStringSpells() throws Exception {
            var number = Generators.integers(1, 100_000).next();

            var entry = ActivityEntry.fromJson("{\"format_version\":1,\"seq\":\"" + number + "\",\"attempt\":\""
                    + number + "\",\"source\":\"server\",\"kind\":\"attempt_end\",\"at\":\"" + at
                    + "\",\"end\":\"submitted\",\"unmapped_lines\":\"" + number + "\"}");

            assertAll(
                    () -> assertEquals(0L, entry.seq()),
                    () -> assertEquals(0, entry.attempt()),
                    () -> assertNull(entry.unmappedLines()),
                    () -> assertEquals("submitted", entry.end()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"{\"bytes\":%d}", "{\"failed\":true}", "{\"bytes\":%d,\"failed\":\"true\"}",
                "{\"bytes\":\"big\",\"failed\":false}", "{\"bytes\":\"%d\",\"failed\":true}"})
        @DisplayName("should drop a result that lacks its size or its failure, so no call is marked by half a result")
        void shouldDropAnIncompleteResult(String result) throws Exception {
            var bytes = Generators.integers(0, 1_000_000).next();

            var entry = read(1, 1, "harness", "tool_result", "\"result\":" + result.formatted(bytes));

            assertNull(entry.result());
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
    @DisplayName("the harness's own id of a call")
    class CallId {

        private static final String CALL_ID = "call_id";

        private static String toolMember(String kind) {
            return "tool_call".equals(kind) ? "\"tool\":{\"name\":\"bash\",\"target\":null}"
                    : "\"result\":{\"bytes\":10,\"failed\":false}";
        }

        @ParameterizedTest
        @ValueSource(strings = {"tool_call", "tool_result"})
        @DisplayName("should read it on a call and on a result, and write it back")
        void shouldReadAndWriteTheCallId(String kind) throws Exception {
            var callId = Generators.letterStrings(1, 128).next();

            var entry = read(1, 1, "harness", kind, "\"call_id\":\"" + callId + "\"," + toolMember(kind));

            assertAll(
                    () -> assertEquals(callId, entry.toMap().get(CALL_ID)),
                    () -> assertEquals(entry, ActivityEntry.fromJson(entry.toJson())));
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 128})
        @DisplayName("should read it at both bounds of its length")
        void shouldReadTheBoundsOfItsLength(int length) throws Exception {
            var callId = Generators.letterStrings(length, length).next();

            var entry = read(1, 1, "harness", "tool_call", "\"call_id\":\"" + callId + "\"");

            assertEquals(callId, entry.toMap().get(CALL_ID));
        }

        @Test
        @DisplayName("should count the length in characters, as the schema does, not in UTF-16 units")
        void shouldCountCharactersOutsideTheBasicPlaneOnce() throws Exception {
            var outsideTheBasicPlane = Character.toString(Generators.integers(0x1D400, 0x1D7FF).next());
            var callId = outsideTheBasicPlane.repeat(128);

            var entry = read(1, 1, "harness", "tool_call", "\"call_id\":\"" + callId + "\"");

            assertEquals(callId, entry.toMap().get(CALL_ID));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"7", "true", "null", "{}", "[\"a\"]", "\"\"", "LONG"})
        @DisplayName("should read a value that is no text of 1 to 128 characters as absent, and keep the entry")
        void shouldReadAnUnusableCallIdAsAbsent(String value) throws Exception {
            var json = "LONG".equals(value) ? "\"" + Generators.letterStrings(129, 129).next() + "\"" : value;

            var entry = read(1, 1, "harness", "tool_result", "\"call_id\":" + json + "," + toolMember("tool_result"));

            assertAll(
                    () -> assertFalse(entry.toMap().containsKey(CALL_ID)),
                    () -> assertEquals(new ActivityEntry.Result(10L, false), entry.result()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"text", "file_changed", "turn", "link", "question", "unknown"})
        @DisplayName("should not read it on another kind")
        void shouldNotReadItOnAnotherKind(String kind) throws Exception {
            var entry = read(1, 1, "harness", kind, "\"call_id\":\"" + word() + "\"");

            assertFalse(entry.toMap().containsKey(CALL_ID));
        }

        @Test
        @DisplayName("should write no member where the harness reported none")
        void shouldWriteNoMemberWithoutAnId() throws Exception {
            var entry = read(1, 1, "harness", "tool_call", toolMember("tool_call"));

            assertFalse(entry.toMap().containsKey(CALL_ID));
        }
    }

    @Nested
    @DisplayName("writing")
    class Writing {

        @Test
        @DisplayName("should write an entry in the schema's form and read it back equal")
        void shouldRoundTrip() throws Exception {
            var seq = Generators.integers(1, 100_000).next();
            var json = "{" + HEAD.formatted(seq, 2, "server", "link", at)
                    + ",\"link\":{\"rel\":\"submit\",\"target\":\"" + word() + "\"}}";

            var entry = ActivityEntry.fromJson(json);

            assertAll(
                    () -> assertEquals(JsonTree.parse(json), JsonTree.parse(entry.toJson())),
                    () -> assertEquals(entry, ActivityEntry.fromJson(entry.toJson())));
        }

        @Test
        @DisplayName("should write every member an entry carries")
        void shouldWriteEveryMember() throws Exception {
            var number = Generators.integers(1, 100_000).next();
            var json = "{" + HEAD.formatted(number, number, "harness", "text", at)
                    + ",\"text\":\"" + word() + "\",\"truncated\":true,"
                    + "\"tool\":{\"name\":\"" + word() + "\",\"target\":null},"
                    + "\"result\":{\"bytes\":" + number + ",\"failed\":false},"
                    + "\"path\":\"" + word() + "\",\"stop_reason\":\"end_turn\",\"link\":{\"rel\":\"ask\",\"target\":null},"
                    + "\"question_id\":\"Q-" + number + "\",\"signal\":{\"signal\":\"edit_churn\",\"action\":\"show\"},"
                    + "\"egress\":{\"destination\":\"" + word() + ":443\"},\"launch_model\":\"" + word() + "\","
                    + "\"served_model\":\"" + word() + "\",\"end\":\"submitted\",\"unmapped_lines\":" + number + "}";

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
            var json = "{" + HEAD.formatted(seq, 1, "harness", "tool_result", at)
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
                    + HEAD.formatted(4, 1, "harness", "text", at) + ",\"text\":\"x\"}}");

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
