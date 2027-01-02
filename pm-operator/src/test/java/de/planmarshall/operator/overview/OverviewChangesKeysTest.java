/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.changes.PlanChangesAnswer;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.ConsoleNoticeBuffer;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OverviewStateStore;
import de.planmarshall.operator.planview.PlanChangeSizes;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiScreenDriver;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The changes level through the real key handler and the live read: {@code d} opens it, {@code Enter}
 * opens a file's hunks, a capture reads the list again (keeping an unchanged file's hunks) and reads
 * a changed file again, and a refused read says so on the status line
 * ({@code doc/design/terminal-client/16-plan-view.adoc#changes}).
 */
@DisplayName("The changes level's keys and its live read")
@EnableGeneratorController
class OverviewChangesKeysTest {

    private static final String PLAN = "fix-relay";
    private static final String PROJECT = "pm-mcp-clients";
    private static final String LIST_PATH = "/api/v1/plans/" + PLAN + "/changes";
    private static final String FILE_PATH = LIST_PATH + "/file?path=a%2FB.java";
    private static final String PROCESS_PATH = "/api/v1/plans/" + PLAN + "/process";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private final Map<String, String> bodies = new LinkedHashMap<>();
    private final Map<String, String> refusals = new LinkedHashMap<>();
    private final List<String> reads = new CopyOnWriteArrayList<>();
    private Runnable onFileRead = () -> {
    };
    private final Clock clock = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);
    private OverviewFullScreenApp app;
    private TuiScreenDriver.KeyHandler keys;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        fixture.writeToken("test-token");
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        bodies.put("/api/v1/projects", "{\"projects\":[]}");
        bodies.put("/api/v1/machine/needs-operator", "{\"page\":1,\"total_pages\":1,\"has_newer\":false,"
                            + "\"has_older\":false,\"total\":0,\"items\":[]}");
        bodies.put("/api/v1/reports", "{\"unread_count\":0,\"items\":[]}");
        bodies.put("GET /api/v1/machine/needs-operator", bodies.get("/api/v1/machine/needs-operator"));
        bodies.put(PROCESS_PATH, process(12, 340, 27, 2));
        bodies.put(LIST_PATH, list("9f3c2ab41d7e", 2, 1));
        bodies.put(FILE_PATH, file("x"));
        fixture.start(this::handle);
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private static String process(int files, int insertions, int deletions, int unplanned) {
        return "{\"plan_id\":\"" + PLAN + "\",\"current_phase\":\"execute\",\"phase_state\":\"running\","
                            + "\"project\":{\"project_id\":\"" + PROJECT + "\",\"display_name\":\"" + PROJECT + "\"},"
                            + "\"change\":{\"files\":" + files + ",\"insertions\":" + insertions
                            + ",\"deletions\":" + deletions + ",\"unplanned\":" + unplanned + "},"
                            + "\"nodes\":[]}";
    }

    private static String list(String head, int added, int removed) {
        return "{\"plan_id\":\"" + PLAN + "\",\"state\":\"captured\",\"head\":\"" + head + "\","
                            + "\"base_ref\":\"main\",\"files\":[{\"path\":\"a/B.java\",\"status\":\"modified\","
                            + "\"added\":" + added + ",\"removed\":" + removed + ",\"binary\":false,"
                            + "\"unplanned\":false}]}";
    }

    private static String file(String text) {
        return "{\"path\":\"a/B.java\",\"hunks\":[{\"old_start\":1,\"old_len\":1,\"new_start\":1,\"new_len\":1,"
                            + "\"lines\":[{\"kind\":\"context\",\"text\":\"" + text + "\"}]}],\"binary\":false,"
                            + "\"truncated\":false}";
    }

    private void handle(FakeRuntimeServer.Request request, FakeRuntimeServer.Response response) throws IOException {
        var path = request.target();
        reads.add(request.method() + " " + path);
        var body = bodies.get(path);
        if (body == null) {
            body = bodies.get(request.method() + " " + path);
        }
        var refusal = refusals.get(path);
        if (refusal != null) {
            response.send(503, null, refusal);
            return;
        }
        if (body == null) {
            response.send(404, null, "{\"error\":\"target_not_found\"}");
            return;
        }
        if (FILE_PATH.equals(path)) {
            // A capture can land between the file read and the key that applies it.
            onFileRead.run();
        }
        response.json(200, body);
    }

    private void open() throws IOException {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream());
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), () -> terminal, null);
        app = new OverviewFullScreenApp(context, terminal,
                            OverviewFullScreenApp.InitialSelection.plan(PLAN), clock,
                            new OverviewStateStore(context.stateDirectory()), new ConsoleNoticeBuffer());
        app.loadInitialData(context.runtime(false));
        keys = app.keyHandler();
        reads.clear();
    }

    private TuiLevel level() {
        return app.stack().level();
    }

    private String rowsText() {
        return app.stack().visibleRows().stream().map(TuiRow::line).reduce("", (all, line) -> all + "\n" + line);
    }

    private String header() {
        var screen = app.buildScreen();
        var head = screen.head() == null ? "" : screen.head().lines().stream().flatMap(line -> line.segments().stream())
                            .map(TuiSegment::text).collect(Collectors.joining());
        return screen.breadcrumb() + "\n" + head;
    }

    private String statusText() {
        var status = app.buildScreen().status();
        return status == null ? "" : status;
    }

    private void selectNaming(String text) {
        var row = app.stack().visibleRows().stream().filter(candidate -> candidate.line().contains(text))
                            .findFirst().orElseThrow(() -> new AssertionError("no row names " + text + ": " + rowsText()));
        app.stack().select(row.id());
    }

    @Nested
    @DisplayName("Keys")
    class Keys {

        @Test
        @DisplayName("d opens the list, Enter opens a file's hunks, and Esc closes them before the level")
        void opensAndCloses() throws Exception {
            open();

            keys.handle(TuiKeyAction.CHANGES);

            assertAll(
                                () -> assertEquals(TuiLevel.Kind.PLAN_CHANGES, level().kind()),
                                () -> assertTrue(header().contains("9f3c2ab"), header()),
                                () -> assertTrue(rowsText().contains("M  a/B.java"), rowsText()),
                                () -> assertTrue(rowsText().contains("+2 \u22121"), rowsText()),
                                () -> assertTrue(reads.contains("GET " + LIST_PATH), reads.toString()));

            selectNaming("a/B.java");
            keys.handle(TuiKeyAction.OPEN);

            assertAll(
                                () -> assertTrue(reads.contains("GET " + FILE_PATH), reads.toString()),
                                () -> assertTrue(rowsText().contains("@@ -1,1 +1,1 @@"), rowsText()),
                                () -> assertTrue(rowsText().contains(" x"), rowsText()));

            keys.handle(TuiKeyAction.BACK);

            assertAll(
                                () -> assertFalse(rowsText().contains("@@ -1,1 +1,1 @@"), "the hunks close first"),
                                () -> assertEquals(TuiLevel.Kind.PLAN_CHANGES, level().kind()));

            keys.handle(TuiKeyAction.BACK);

            assertEquals(TuiLevel.Kind.PLAN, level().kind(), "then the level goes");
        }

        @Test
        @DisplayName("a refused list says so on the status line and leaves the plan level")
        void refusedList() throws Exception {
            open();
            bodies.remove(LIST_PATH);

            keys.handle(TuiKeyAction.CHANGES);

            assertAll(
                                () -> assertEquals(TuiLevel.Kind.PLAN, level().kind()),
                                () -> assertTrue(statusText().contains("does not exist"), statusText()));
        }

        @ParameterizedTest(name = "answered with {0}")
        @ValueSource(strings = {"<html>", "[]"})
        @DisplayName("a list that cannot be read is named as that on the status line, not as an unreachable runtime")
        void unreadableList(String body) throws Exception {
            open();
            bodies.put(LIST_PATH, body);

            keys.handle(TuiKeyAction.CHANGES);

            assertAll(
                                () -> assertEquals(TuiLevel.Kind.PLAN, level().kind()),
                                () -> assertTrue(statusText().contains("The runtime's answer cannot be read"), statusText()));
        }

        @ParameterizedTest(name = "answered with {0}")
        @ValueSource(strings = {"<html>", "[]"})
        @DisplayName("a file that cannot be read is named as that on the status line, not as an unreachable runtime")
        void unreadableFile(String body) throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            bodies.put(FILE_PATH, body);
            selectNaming("a/B.java");

            keys.handle(TuiKeyAction.OPEN);

            assertAll(
                                () -> assertEquals(TuiLevel.Kind.PLAN_CHANGES, level().kind()),
                                () -> assertTrue(statusText().contains("The runtime's answer cannot be read"), statusText()));
        }

        @Test
        @DisplayName("a refused file read says so on the status line")
        void refusedFile() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            bodies.remove(FILE_PATH);
            selectNaming("a/B.java");

            keys.handle(TuiKeyAction.OPEN);

            assertAll(
                                () -> assertEquals(TuiLevel.Kind.PLAN_CHANGES, level().kind()),
                                () -> assertTrue(statusText().contains(
                                                    "No such file in the plan's changes: a/B.java"), statusText()),
                                () -> assertFalse(rowsText().contains("@@"), "no hunks of a refused read"));
        }

        @Test
        @DisplayName("a refused file read prints the catalogue's text, never the runtime's own message")
        void refusedFileUsesTheCatalogue() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            bodies.remove(FILE_PATH);
            refusals.put(FILE_PATH, "{\"error\":\"scope_not_found\",\"message\":\"Runtime said: no such file\"}");
            selectNaming("a/B.java");

            keys.handle(TuiKeyAction.OPEN);

            assertAll(
                                () -> assertEquals(TuiLevel.Kind.PLAN_CHANGES, level().kind()),
                                () -> assertFalse(statusText().contains("Runtime said"), statusText()),
                                () -> assertTrue(statusText().contains("does not exist"), statusText()));
        }
    }

    @Nested
    @DisplayName("Live")
    class Live {

        @Test
        @DisplayName("a capture reads the list again, names the new head, and keeps an unchanged file's hunks")
        void keepsAnUnchangedFile() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            selectNaming("a/B.java");
            keys.handle(TuiKeyAction.OPEN);
            reads.clear();
            bodies.put(LIST_PATH, list("a1b2c3d4e5f6", 2, 1));

            app.refreshActiveLevels();

            assertAll(
                                () -> assertTrue(reads.contains("GET " + LIST_PATH), reads.toString()),
                                () -> assertFalse(reads.stream().anyMatch(read -> read.endsWith(FILE_PATH)),
                                                    "the row did not change: no second read of the file"),
                                () -> assertTrue(header().contains("a1b2c3d"), header()),
                                () -> assertTrue(rowsText().contains("@@ -1,1 +1,1 @@"), "the hunks stay"));
        }

        @Test
        @DisplayName("a capture whose row changed reads the file again")
        void readsAChangedFile() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            selectNaming("a/B.java");
            keys.handle(TuiKeyAction.OPEN);
            reads.clear();
            bodies.put(LIST_PATH, list("a1b2c3d4e5f6", 5, 1));
            bodies.put(FILE_PATH, file("y"));

            app.refreshActiveLevels();

            assertAll(
                                () -> assertTrue(reads.stream().anyMatch(read -> read.endsWith(FILE_PATH)),
                                                    reads.toString()),
                                () -> assertTrue(rowsText().contains(" y"), rowsText()),
                                () -> assertTrue(rowsText().contains("+5"), rowsText()));
        }

        @Test
        @DisplayName("a capture that lands between the file read and the apply keeps the stale hunks out")
        void aCaptureOvertakesTheFileRead() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            var freshHead = Generators.letterStrings(4, 6).next().toLowerCase(Locale.ROOT) + "0123456789";
            var added = Generators.integers(3, 9).next();
            // The capture replaces the list while the key's read is in flight: the read was started
            // against the older one, and the capture's update is the one the live refresh applies.
            onFileRead = () -> {
                var level = app.changesLevel(PLAN);
                if (level == null) {
                    throw new IllegalStateException("the view holds no changes level for " + PLAN);
                }
                try {
                    var fresh = PlanChangesAnswer.fromJson(list(freshHead, added, 1));
                    level.update(fresh, PlanChangeSizes.Probe.NOT_LANDED);
                } catch (IOException e) {
                    throw new IllegalStateException("the capture's list is unreadable", e);
                }
            };
            selectNaming("a/B.java");

            keys.handle(TuiKeyAction.OPEN);

            assertAll(
                                () -> assertTrue(reads.contains("GET " + FILE_PATH), reads.toString()),
                                () -> assertTrue(header().contains(freshHead.substring(0, 7)), header()),
                                () -> assertFalse(rowsText().contains("@@"),
                                                    "the hunks of the older list are not applied: " + rowsText()),
                                () -> assertFalse(rowsText().contains(" x"),
                                                    "no stale line is shown: " + rowsText()));
        }

        @Test
        @DisplayName("a capture that overtakes the first read is read again against the new list")
        void aCaptureOvertakenOnceIsReadAgain() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            var freshHead = Generators.letterStrings(4, 6).next().toLowerCase(Locale.ROOT) + "0123456789";
            var overtaken = new AtomicBoolean();
            onFileRead = () -> {
                if (overtaken.compareAndSet(false, true)) {
                    try {
                        app.changesLevel(PLAN).update(PlanChangesAnswer.fromJson(list(freshHead, 5, 1)),
                                            PlanChangeSizes.Probe.NOT_LANDED);
                    } catch (IOException e) {
                        throw new IllegalStateException("the capture's list is unreadable", e);
                    }
                }
            };
            selectNaming("a/B.java");

            keys.handle(TuiKeyAction.OPEN);

            assertAll(
                                () -> assertTrue(overtaken.get(), "the capture landed during the first read"),
                                () -> assertTrue(header().contains(freshHead.substring(0, 7)), header()),
                                () -> assertTrue(rowsText().contains("@@"),
                                                    "the read started again against the new list: " + rowsText()));
        }

        @Test
        @DisplayName("a capture that overtakes every attempt says so on the status line")
        void aCaptureOvertakesEveryAttempt() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            var attempts = new AtomicInteger();
            onFileRead = () -> {
                var attempt = attempts.incrementAndGet();
                try {
                    app.changesLevel(PLAN).update(
                                        PlanChangesAnswer.fromJson(list("a" + attempt + "b2c3d4e5f6", 2 + attempt, 1)),
                                        PlanChangeSizes.Probe.NOT_LANDED);
                } catch (IOException e) {
                    throw new IllegalStateException("the capture's list is unreadable", e);
                }
            };
            selectNaming("a/B.java");

            keys.handle(TuiKeyAction.OPEN);

            assertAll(
                                () -> assertEquals(2, attempts.get(), "the bounded retry reads twice"),
                                () -> assertFalse(rowsText().contains("@@"),
                                                    "no stale hunks are shown: " + rowsText()),
                                () -> assertTrue(statusText().contains(
                                                                        "The list changed while the file was read; open the file again."),
                                                    statusText()));
        }

        @Test
        @DisplayName("a capture whose figures read did not land keeps the plan's last figures")
        void keepsTheFigures() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            bodies.put(LIST_PATH, list("a1b2c3d4e5f6", 2, 1));
            bodies.remove(PROCESS_PATH);

            app.refreshActiveLevels();

            assertAll(
                                () -> assertTrue(header().contains("a1b2c3d"), header()),
                                () -> assertTrue(header().contains("+340"), header()));
        }

        @Test
        @DisplayName("the file read runs outside the application monitor so another thread can take it while the read waits")
        void fileReadDoesNotHoldApplicationMonitor() throws Exception {
            open();
            keys.handle(TuiKeyAction.CHANGES);
            var acquiredDuringRead = new AtomicBoolean();
            var completed = new CountDownLatch(1);
            var probeFailure = new AtomicReference<Throwable>();
            var probeThreadRef = new AtomicReference<Thread>();
            onFileRead = () -> {
                var probe = new Thread(() -> {
                    synchronized (app) {
                        completed.countDown();
                    }
                }, "monitor-probe");
                probeThreadRef.set(probe);
                probe.start();
                try {
                    acquiredDuringRead.set(completed.await(1, TimeUnit.SECONDS));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    probeFailure.set(e);
                }
            };
            selectNaming("a/B.java");

            keys.handle(TuiKeyAction.OPEN);
            var probe = probeThreadRef.get();
            if (probe != null) {
                probe.join(TimeUnit.SECONDS.toMillis(2));
            }

            assertAll(
                                () -> assertTrue(acquiredDuringRead.get(),
                                                    "another thread must acquire OverviewFullScreenApp monitor while file read waits"),
                                () -> assertNull(probeFailure.get()),
                                () -> assertTrue(rowsText().contains("@@"), rowsText()));
        }
    }
}
