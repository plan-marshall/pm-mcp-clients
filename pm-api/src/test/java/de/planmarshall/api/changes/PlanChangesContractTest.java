/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.changes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.event.EventName;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.ChangeSize;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.ActivityEntryKind;

/**
 * The wire contract of a plan's changes: the list, a file's hunks, and the two refusals, each
 * round-tripped literally, plus the event and the activity kind a capture adds.
 */
@DisplayName("PlanChangesContractTest")
@EnableGeneratorController
class PlanChangesContractTest {

    /** The escape a worker or the project could plant in a path or a line, as the wire spells it. */
    private static final String CONTROL_JSON = "\\u001B[2J";

    /** The same escape after parsing: the clients show it as plain text. */
    private static final String CONTROL = "\u001b[2J";

    private static final String LIST = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\","
            + "\"head\":\"9f3c2ab41d7e\",\"base_ref\":\"main\",\"files\":["
            + "{\"path\":\"pm-api/src/main/java/de/planmarshall/api/changes/PlanChanges.java\","
            + "\"status\":\"added\",\"added\":84,\"removed\":0,\"binary\":false,\"unplanned\":false},"
            + "{\"path\":\"pm-api/src/test/java/de/planmarshall/api/changes/PlanChangesContractTest.java\","
            + "\"renamed_from\":\"pm-api/src/test/java/de/planmarshall/api/overview/PlanChangesContractTest.java\","
            + "\"status\":\"renamed\",\"added\":61,\"removed\":8,\"binary\":false,\"unplanned\":false},"
            + "{\"path\":\"doc/design/shared/" + CONTROL_JSON + "plan-changes.svg\",\"status\":\"modified\","
            + "\"added\":0,\"removed\":0,\"binary\":true,\"unplanned\":true}],\"truncated\":false}";

    private static final String FILE = "{\"path\":\"pm-api/src/main/java/de/planmarshall/api/changes/"
            + "PlanChanges.java\",\"hunks\":[{\"old_start\":1,\"old_len\":1,\"new_start\":1,\"new_len\":3,"
            + "\"lines\":[{\"kind\":\"added\",\"text\":\"package de.planmarshall.api.changes;\"},"
            + "{\"kind\":\"context\",\"text\":\"import de.planmarshall.api.json.JsonTree;\"},"
            + "{\"kind\":\"added\",\"text\":\"" + CONTROL_JSON + "hover\"}]}],\"binary\":false,"
            + "\"truncated\":false}";

    private static final String BINARY_FILE = "{\"path\":\"doc/design/shared/plan-changes.svg\","
            + "\"hunks\":[],\"binary\":true,\"truncated\":false}";

    private static final String TRUNCATED_FILE = "{\"path\":\"pm-mock-runtime/src/main/java/de/planmarshall/"
            + "mock/runtime/MockRuntimeEngine.java\",\"hunks\":[{\"old_start\":40,\"old_len\":1,"
            + "\"new_start\":40,\"new_len\":1,\"lines\":[{\"kind\":\"removed\",\"text\":\"old\"},"
            + "{\"kind\":\"added\",\"text\":\"new\"}]}],\"binary\":false,\"truncated\":true,"
            + "\"lines_omitted\":120}";

    private static final String NOT_CAPTURED = "{\"plan_id\":\"drop-legacy-api\",\"state\":\"not_captured\"}";

    private static final String UNAVAILABLE = "{\"plan_id\":\"docs-typo\",\"state\":\"unavailable\","
            + "\"reason\":\"the captured commit 4c1d7e0 is no longer in the repository\"}";

    private static String wireJson(PlanChangesAnswer answer) {
        return JsonTree.write(answer.toMap());
    }

    @Nested
    @DisplayName("The list")
    class TheList {

        @Test
        @DisplayName("round-trips the wire JSON literally")
        void roundTrip() throws Exception {
            var answer = PlanChangesAnswer.fromJson(LIST);

            var captured = assertInstanceOf(PlanChangesCaptured.class, answer);
            assertEquals(LIST, wireJson(answer));
            assertEquals("fix-relay", captured.planId());
            assertEquals("9f3c2ab41d7e", captured.head());
            assertEquals("main", captured.baseRef());
            assertEquals(3, captured.files().size());
        }

        @Test
        @DisplayName("carries the path a file was renamed from, and only there")
        void renamedFrom() throws Exception {
            var captured = assertInstanceOf(PlanChangesCaptured.class, PlanChangesAnswer.fromJson(LIST));

            assertEquals(ChangedFileStatus.RENAMED, captured.files().get(1).status());
            assertEquals("pm-api/src/test/java/de/planmarshall/api/overview/PlanChangesContractTest.java",
                    captured.files().get(1).renamedFrom());
            assertNull(captured.files().getFirst().renamedFrom(), "an added file was renamed from nowhere");
            assertEquals(ChangedFileStatus.ADDED, captured.files().getFirst().status());
        }

        @Test
        @DisplayName("keeps a planted control sequence as text")
        void controlSequenceStaysText() throws Exception {
            var captured = assertInstanceOf(PlanChangesCaptured.class, PlanChangesAnswer.fromJson(LIST));

            assertEquals("doc/design/shared/" + CONTROL + "plan-changes.svg", captured.files().get(2).path());
        }

        @Test
        @DisplayName("derives totals that agree with the plan's size of change")
        void totalsAgree() throws Exception {
            var captured = assertInstanceOf(PlanChangesCaptured.class, PlanChangesAnswer.fromJson(LIST));

            assertEquals(new ChangeSize(3, 145, 8, 1), captured.totals());
        }

        @Test
        @DisplayName("refuses totals above the integer range, naming the overflow")
        void refusesATotalAboveTheIntegerRange() {
            var almostAllLines = new PlanChangedFile("a/A.java", null, ChangedFileStatus.ADDED,
                    Integer.MAX_VALUE, 0, false, false);
            var oneMoreLine = new PlanChangedFile("a/B.java", null, ChangedFileStatus.ADDED,
                    1, 0, false, false);

            var files = List.of(almostAllLines, oneMoreLine);

            var thrown = assertThrows(IllegalArgumentException.class,
                    () -> PlanChanges.totalsOf(files));

            assertEquals("A size of change overflows", thrown.getMessage());
        }

        private static final String ONE_FILE = "[{\"path\":\"a/A.java\",\"status\":\"added\",\"added\":1,"
                + "\"removed\":0,\"binary\":false,\"unplanned\":false}]";

        private static String capturedList(String extraMembers) {
            return "{\"plan_id\":\"fix-relay\",\"state\":\"captured\",\"head\":\"9f3c2ab41d7e\","
                    + "\"base_ref\":\"main\",\"files\":" + ONE_FILE + extraMembers + "}";
        }

        @Test
        @DisplayName("round-trips a cut list with the count of the files it left out")
        void cutListRoundTrip() throws Exception {
            var filesOmitted = Generators.integers(1, 999).next();
            var json = capturedList(",\"truncated\":true,\"files_omitted\":" + filesOmitted);

            var answer = PlanChangesAnswer.fromJson(json);

            assertEquals(json, wireJson(answer));
        }

        @Test
        @DisplayName("writes a whole list as not cut, with no count of files left out")
        void wholeListNamesNoCount() throws Exception {
            var json = capturedList(",\"truncated\":false");

            var answer = PlanChangesAnswer.fromJson(json);

            assertEquals(json, wireJson(answer));
        }

        @Test
        @DisplayName("reads a list that names no truncated as a whole list")
        void absentTruncatedReadsWhole() throws Exception {
            var answer = PlanChangesAnswer.fromJson(capturedList(""));

            assertEquals(capturedList(",\"truncated\":false"), wireJson(answer));
        }
    }

    @Nested
    @DisplayName("A file")
    class AFile {

        @Test
        @DisplayName("round-trips the wire JSON literally")
        void roundTrip() throws Exception {
            var file = PlanChangeFile.fromJson(FILE);

            assertEquals(FILE, JsonTree.write(file.toMap()));
            assertEquals(1, file.hunks().size());
            assertEquals(1, file.hunks().getFirst().oldStart());
            assertEquals(3, file.hunks().getFirst().lines().size());
            assertFalse(file.truncated());
            assertFalse(file.binary());
            assertEquals(0, file.linesOmitted());
        }

        @Test
        @DisplayName("marks every line context, removed or added")
        void lineKinds() throws Exception {
            var lines = PlanChangeFile.fromJson(FILE).hunks().getFirst().lines();

            assertEquals(List.of(PlanChangeLineKind.ADDED, PlanChangeLineKind.CONTEXT, PlanChangeLineKind.ADDED),
                    lines.stream().map(PlanChangeLine::kind).toList());
            assertEquals(CONTROL + "hover", lines.get(2).text(), "a planted control sequence stays text");
        }

        @Test
        @DisplayName("answers a binary file with no lines")
        void binary() throws Exception {
            var file = PlanChangeFile.fromJson(BINARY_FILE);

            assertEquals(BINARY_FILE, JsonTree.write(file.toMap()));
            assertTrue(file.binary());
            assertTrue(file.hunks().isEmpty(), "a binary file has no lines");
        }

        @Test
        @DisplayName("answers a cut file with the count of the lines left out")
        void truncated() throws Exception {
            var file = PlanChangeFile.fromJson(TRUNCATED_FILE);

            assertEquals(TRUNCATED_FILE, JsonTree.write(file.toMap()));
            assertTrue(file.truncated());
            assertEquals(120, file.linesOmitted());
        }
    }

    @Nested
    @DisplayName("Coherence on decode")
    class CoherenceOnDecode {

        private static final String RENAMED_WITHOUT_SOURCE = "{\"path\":\"a/B.java\",\"status\":\"renamed\","
                + "\"added\":1,\"removed\":0,\"binary\":false,\"unplanned\":false}";

        private static final String SOURCE_ON_AN_ADDED_FILE = "{\"path\":\"a/B.java\",\"renamed_from\":\"a/A.java\","
                + "\"status\":\"added\",\"added\":1,\"removed\":0,\"binary\":false,\"unplanned\":false}";

        private static final String BINARY_WITH_COUNTS = "{\"path\":\"doc/x.png\",\"status\":\"modified\","
                + "\"added\":2,\"removed\":0,\"binary\":true,\"unplanned\":false}";

        private static final String BINARY_WITH_HUNKS = "{\"path\":\"doc/x.png\",\"hunks\":[{\"old_start\":1,"
                + "\"old_len\":1,\"new_start\":1,\"new_len\":1,\"lines\":[{\"kind\":\"context\",\"text\":\"x\"}]}],"
                + "\"binary\":true,\"truncated\":false}";

        private static final String TRUNCATED_WITHOUT_A_COUNT = "{\"path\":\"a/B.java\",\"hunks\":[],"
                + "\"binary\":false,\"truncated\":true}";

        private static final String OMITTED_WITHOUT_TRUNCATION = "{\"path\":\"a/B.java\",\"hunks\":[],"
                + "\"binary\":false,\"truncated\":false,\"lines_omitted\":3}";

        private static final String NOT_A_BOOLEAN_BINARY = "{\"path\":\"a/B.java\",\"status\":\"added\","
                + "\"added\":1,\"removed\":0,\"binary\":\"true\",\"unplanned\":false}";

        private static final String MISSING_UNPLANNED = "{\"path\":\"a/B.java\",\"status\":\"added\","
                + "\"added\":1,\"removed\":0,\"binary\":false}";

        private static final String MISSING_TRUNCATED = "{\"path\":\"a/B.java\",\"hunks\":[],\"binary\":false}";

        private static final String DUPLICATE_PATHS = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\","
                + "\"head\":\"9f3c2ab41d7e\",\"base_ref\":\"main\",\"files\":["
                + "{\"path\":\"a/B.java\",\"status\":\"added\",\"added\":1,\"removed\":0,\"binary\":false,"
                + "\"unplanned\":false},"
                + "{\"path\":\"a/B.java\",\"status\":\"modified\",\"added\":1,\"removed\":1,\"binary\":false,"
                + "\"unplanned\":false}]}";

        @Test
        @DisplayName("a renamed file that names no path it came from is refused")
        void renamedWithoutSource() {
            assertThrows(IOException.class, () -> PlanChangedFile.fromJson(RENAMED_WITHOUT_SOURCE));
        }

        @Test
        @DisplayName("a file that is not renamed carries no path it came from")
        void sourceOnAnotherStatus() {
            assertThrows(IOException.class, () -> PlanChangedFile.fromJson(SOURCE_ON_AN_ADDED_FILE));
        }

        @Test
        @DisplayName("a binary file carries no counts")
        void binaryWithCounts() {
            assertThrows(IOException.class, () -> PlanChangedFile.fromJson(BINARY_WITH_COUNTS));
        }

        @Test
        @DisplayName("a binary file carries no hunks")
        void binaryWithHunks() {
            assertThrows(IOException.class, () -> PlanChangeFile.fromJson(BINARY_WITH_HUNKS));
        }

        @Test
        @DisplayName("a cut file names the lines it left out")
        void truncatedWithoutACount() {
            assertThrows(IOException.class, () -> PlanChangeFile.fromJson(TRUNCATED_WITHOUT_A_COUNT));
        }

        @Test
        @DisplayName("a file that left nothing out names no omitted line")
        void omittedWithoutTruncation() {
            assertThrows(IOException.class, () -> PlanChangeFile.fromJson(OMITTED_WITHOUT_TRUNCATION));
        }

        @Test
        @DisplayName("a mark that is no boolean is refused, never read as false")
        void nonBooleanMark() {
            assertThrows(IOException.class, () -> PlanChangedFile.fromJson(NOT_A_BOOLEAN_BINARY));
        }

        @Test
        @DisplayName("a missing mark is refused, never read as false")
        void missingMarks() {
            assertAll(
                    () -> assertThrows(IOException.class, () -> PlanChangedFile.fromJson(MISSING_UNPLANNED)),
                    () -> assertThrows(IOException.class, () -> PlanChangeFile.fromJson(MISSING_TRUNCATED)));
        }

        @Test
        @DisplayName("a list that names one path twice is refused")
        void duplicatePath() {
            assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(DUPLICATE_PATHS));
        }

        private static final String CUT_LIST_WITHOUT_A_COUNT = "{\"plan_id\":\"fix-relay\","
                + "\"state\":\"captured\",\"head\":\"9f3c2ab41d7e\",\"base_ref\":\"main\",\"files\":[],"
                + "\"truncated\":true}";

        @Test
        @DisplayName("a cut list names the files it left out")
        void cutListWithoutACount() {
            assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(CUT_LIST_WITHOUT_A_COUNT));
        }

        @Test
        @DisplayName("a list that left nothing out names no omitted file")
        void countWithoutTruncation() {
            var filesOmitted = Generators.integers(1, 999).next();
            var notCut = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\",\"head\":\"9f3c2ab41d7e\","
                    + "\"base_ref\":\"main\",\"files\":[],\"truncated\":false,\"files_omitted\":"
                    + filesOmitted + "}";
            var absent = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\",\"head\":\"9f3c2ab41d7e\","
                    + "\"base_ref\":\"main\",\"files\":[],\"files_omitted\":" + filesOmitted + "}";

            assertAll(
                    () -> assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(notCut)),
                    () -> assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(absent)));
        }

        @Test
        @DisplayName("a count of omitted files is never negative")
        void negativeCount() {
            var filesOmitted = -Generators.integers(1, 999).next();
            var json = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\",\"head\":\"9f3c2ab41d7e\","
                    + "\"base_ref\":\"main\",\"files\":[],\"truncated\":true,\"files_omitted\":"
                    + filesOmitted + "}";

            assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(json));
        }

        @Test
        @DisplayName("a hunk whose lengths contradict its lines is refused")
        void hunkLengths() {
            var coherent = "{\"old_start\":1,\"old_len\":1,\"new_start\":1,\"new_len\":2,\"lines\":["
                    + "{\"kind\":\"context\",\"text\":\"a\"},{\"kind\":\"added\",\"text\":\"b\"}]}";
            var wrongOld = coherent.replace("\"old_len\":1", "\"old_len\":2");
            var wrongNew = coherent.replace("\"new_len\":2", "\"new_len\":1");

            assertAll(
                    () -> assertEquals(2, PlanChangeHunk.fromJson(coherent).lines().size(), "the matched positive control decodes"),
                    () -> assertThrows(IOException.class, () -> PlanChangeHunk.fromJson(wrongOld)),
                    () -> assertThrows(IOException.class, () -> PlanChangeHunk.fromJson(wrongNew)));
        }

        @Test
        @DisplayName("a binary file that is cut is refused")
        void binaryAndTruncated() {
            var cut = "{\"path\":\"doc/x.png\",\"hunks\":[],\"binary\":true,\"truncated\":false}";
            var cutBinary = "{\"path\":\"doc/x.png\",\"hunks\":[],\"binary\":true,\"truncated\":true,"
                    + "\"lines_omitted\":3}";

            assertAll(
                    () -> assertTrue(PlanChangeFile.fromJson(cut).binary(), "the matched positive control"),
                    () -> assertThrows(IOException.class, () -> PlanChangeFile.fromJson(cutBinary)));
        }

        @Test
        @DisplayName("a JSON value that is no object is an IOException, never a NullPointerException")
        void nonObjectJson() {
            assertAll(
                    () -> assertThrows(IOException.class, () -> PlanChanges.fromJson("[1,2]")),
                    () -> assertThrows(IOException.class, () -> PlanChanges.fromJson("42")));
        }
    }

    @Nested
    @DisplayName("The refusals")
    class TheRefusals {

        @Test
        @DisplayName("not_captured is an answer, never an empty list")
        void notCaptured() throws Exception {
            var answer = PlanChangesAnswer.fromJson(NOT_CAPTURED);

            assertInstanceOf(PlanChangesNotCaptured.class, answer);
            assertEquals(NOT_CAPTURED, wireJson(answer));
        }

        @Test
        @DisplayName("unavailable carries its reason")
        void unavailable() throws Exception {
            var answer = PlanChangesAnswer.fromJson(UNAVAILABLE);

            var unavailable = assertInstanceOf(PlanChangesUnavailable.class, answer);
            assertEquals("docs-typo", unavailable.planId());
            assertEquals("the captured commit 4c1d7e0 is no longer in the repository", unavailable.reason());
            assertEquals(UNAVAILABLE, wireJson(answer));
        }

        @Test
        @DisplayName("an unknown state is refused, never read as an empty list")
        void unknownStateRefused() throws Exception {
            var map = JsonTree.asObject(JsonTree.parse("{\"state\":\"gone\"}"));

            assertThrows(IOException.class, () -> PlanChangesAnswer.fromMap(map));
        }

        @Test
        @DisplayName("a files member that is no array is refused, never read as an empty list")
        void filesNotAnArrayRefused() throws Exception {
            var map = JsonTree.asObject(JsonTree.parse(
                    "{\"plan_id\":\"fix-relay\",\"state\":\"captured\",\"head\":\"9f3c\",\"base_ref\":\"main\","
                            + "\"files\":{}}"));

            assertThrows(IOException.class, () -> PlanChangesAnswer.fromMap(map));
        }

        @Test
        @DisplayName("a fractional figure is refused, never truncated to a whole one")
        void fractionalFigureRefused() throws Exception {
            var map = JsonTree.asObject(JsonTree.parse(
                    "{\"plan_id\":\"fix-relay\",\"head\":\"9f3c\",\"files_total\":12,"
                            + "\"insertions_total\":340.5,\"deletions_total\":27,\"unplanned_total\":2}"));

            assertThrows(IOException.class, () -> PlanChangeCapturedEvent.fromMap(map));
        }
    }

    @Nested
    @DisplayName("The event and the activity kind")
    class TheEventAndKind {

        @Test
        @DisplayName("the catalogue knows plan.change_captured and its payload")
        void eventNameParses() throws Exception {
            assertEquals(EventName.PLAN_CHANGE_CAPTURED, EventName.fromWire("plan.change_captured"));

            var event = PlanChangeCapturedEvent.fromMap(JsonTree.asObject(JsonTree.parse(
                    "{\"plan_id\":\"fix-relay\",\"head\":\"9f3c2ab41d7e\",\"files_total\":12,"
                            + "\"insertions_total\":340,\"deletions_total\":27,\"unplanned_total\":2}")));

            assertEquals("fix-relay", event.planId());
            assertEquals("9f3c2ab41d7e", event.head());
            assertEquals(new ChangeSize(12, 340, 27, 2), event.size());
        }

        @Test
        @DisplayName("the payload's wire is the catalogue's, in the catalogue's order")
        void eventWire() {
            var event = new PlanChangeCapturedEvent("fix-relay", "9f3c2ab41d7e", 12, 340, 27, 2);

            assertEquals("{\"plan_id\":\"fix-relay\",\"head\":\"9f3c2ab41d7e\",\"files_total\":12,"
                    + "\"insertions_total\":340,\"deletions_total\":27,\"unplanned_total\":2}", event.toJson());
            assertEquals(List.of("plan_id", "head", "files_total", "insertions_total", "deletions_total",
                    "unplanned_total"), List.copyOf(event.toMap().keySet()));
        }

        @Test
        @DisplayName("the activity kind model_differs resolves, with both models")
        void modelDiffers() throws Exception {
            assertEquals(ActivityEntryKind.MODEL_DIFFERS, ActivityEntryKind.fromValue("model_differs"));

            var json = "{\"format_version\":1,\"seq\":5,\"attempt\":1,\"source\":\"server\","
                    + "\"kind\":\"model_differs\",\"at\":\"2026-12-23T14:03:20Z\",\"launch_model\":\"sonnet\","
                    + "\"served_model\":\"sonnet-5.5\"}";

            var entry = ActivityEntry.fromJson(json);

            assertEquals("model_differs", entry.kind());
            assertEquals("sonnet", entry.launchModel());
            assertEquals("sonnet-5.5", entry.servedModel());
            assertEquals(json, JsonTree.write(entry.toMap()));
        }
    }

    @Nested
    @DisplayName("By commit")
    class ByCommit {

        private static final String COMMITS = "\"commits\":[{\"sha\":\"9f3c2ab41d7e\",\"title\":\"fix: " + CONTROL_JSON
                + "close the frame\",\"at\":\"2026-12-28T17:41:00Z\",\"remediation\":\"R-2\",\"files\":1,"
                + "\"added\":3,\"removed\":1},{\"sha\":\"1b2c3d4e5f60\",\"title\":\"feat: the frame\","
                + "\"deliverable\":\"D-1\",\"files\":2,\"added\":142,\"removed\":7}]";

        private static final String LIST_WITH_COMMITS = LIST.substring(0, LIST.length() - 1) + "," + COMMITS + "}";

        @Test
        @DisplayName("the list names the plan's commits, newest first, each with its title, its time, what it belongs to and its size")
        void namesTheCommits() throws Exception {
            var captured = assertInstanceOf(PlanChangesCaptured.class, PlanChangesAnswer.fromJson(LIST_WITH_COMMITS));

            assertEquals(List.of(
                            new PlanCommit("9f3c2ab41d7e", "fix: " + CONTROL + "close the frame",
                                    Instant.parse("2026-12-28T17:41:00Z"), null, "R-2", 1, 3, 1),
                            new PlanCommit("1b2c3d4e5f60", "feat: the frame", null, "D-1", null, 2, 142, 7)),
                    captured.commits());
        }

        @Test
        @DisplayName("round-trips the list with its commits literally")
        void roundTrips() throws Exception {
            assertEquals(LIST_WITH_COMMITS, wireJson(PlanChangesAnswer.fromJson(LIST_WITH_COMMITS)));
        }

        @Test
        @DisplayName("reads an answer without commits as a list that names none, and writes no member for it")
        void readsAnAnswerWithoutCommits() throws Exception {
            var captured = assertInstanceOf(PlanChangesCaptured.class, PlanChangesAnswer.fromJson(LIST));

            assertTrue(captured.commits().isEmpty());
            assertFalse(captured.toMap().containsKey("commits"));
        }

        @Test
        @DisplayName("refuses commits that are no array, a commit without its sha and a commit named twice")
        void refusesMalformedCommits() {
            var noArray = LIST.substring(0, LIST.length() - 1) + ",\"commits\":{}}";
            var noSha = LIST.substring(0, LIST.length() - 1) + ",\"commits\":[{\"title\":\"x\"}]}";
            var commit = "{\"sha\":\"a1\",\"files\":1,\"added\":2,\"removed\":0}";
            var twice = LIST.substring(0, LIST.length() - 1) + ",\"commits\":[" + commit + "," + commit + "]}";
            var noObject = LIST.substring(0, LIST.length() - 1) + ",\"commits\":[\"a1\"]}";

            assertAll(() -> assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(noArray)),
                    () -> assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(noSha)),
                    () -> assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(noObject)),
                    () -> assertEquals("The list names the commit a1 twice",
                            assertThrows(IOException.class, () -> PlanChangesAnswer.fromJson(twice)).getMessage()));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"\"sha\":\" \",\"files\":1,\"added\":0,\"removed\":0",
                "\"sha\":\"a1\",\"at\":\"yesterday\",\"files\":1,\"added\":0,\"removed\":0",
                "\"sha\":\"a1\",\"files\":-1,\"added\":0,\"removed\":0",
                "\"sha\":\"a1\",\"files\":1,\"added\":0"})
        @DisplayName("refuses a commit with a blank sha, a time that is no instant, a negative size and a missing size")
        void refusesAMalformedCommit(String members) throws Exception {
            var json = "{" + members + "}";

            var commit = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(json)));

            assertThrows(IOException.class, () -> PlanCommit.fromMap(commit));
        }

        @Test
        @DisplayName("both requests take the commit as a query value")
        void routesOfACommit() {
            var routes = PlanChangesRoutes.plan("fix-relay");
            var sha = Generators.letterStrings(7, 12).next();

            assertEquals("/api/v1/plans/fix-relay/changes?commit=" + sha, routes.list(sha));
            assertEquals("/api/v1/plans/fix-relay/changes/file?path=pm-api%2Fsrc%2FA.java&commit=" + sha,
                    routes.file("pm-api/src/A.java", sha));
            assertThrows(IllegalArgumentException.class, () -> routes.list(" "));
        }
    }

    @Nested
    @DisplayName("The routes")
    class TheRoutes {

        @Test
        @DisplayName("names the list and a file of a plan")
        void routes() {
            var routes = PlanChangesRoutes.plan("fix-relay");

            assertEquals("/api/v1/plans/fix-relay/changes", routes.list());
            assertEquals("/api/v1/plans/fix-relay/changes/file?path=pm-api%2Fsrc%2FPlanChanges.java",
                    routes.file("pm-api/src/PlanChanges.java"));
            assertThrows(IllegalArgumentException.class, () -> PlanChangesRoutes.plan(" "));
        }
    }
}
