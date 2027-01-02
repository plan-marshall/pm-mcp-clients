/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.transcript;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.nayuki.qrcodegen.QrCode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.testsupport.BinaryUnderTest;
import de.planmarshall.api.testsupport.VerificationResults;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.PmOperator;
import de.planmarshall.operator.TestText;
import de.planmarshall.operator.tui.AnsiScreen;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiKeyRegistry;
import de.planmarshall.operator.tui.TuiLevel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fasterxml.jackson.core.JsonFactory;

import picocli.CommandLine;

/**
 * The full-screen views on a real pseudo-terminal (PM-TEST-7): the process is started on a
 * {@code script(1)} PTY, keys are injected mid-run, the ANSI output is parsed, and the visible
 * result, the exit, and the restoration are asserted. It proves the console hand-off
 * ({@code plans}/{@code tui}) and the direct entry points on the same terminal shape an operator
 * uses, including the documented fallbacks.
 */
@DisplayName("pm-operator TUI capability on a real PTY")
@EnabledOnOs({OS.MAC, OS.LINUX})
class TuiCapabilityIT {

    private static final Duration TIMEOUT = Duration.ofSeconds(20);
    private static final String TERM = "TERM";
    private static final String TERM_PROGRAM = "TERM_PROGRAM";
    private static final String PATH = "PATH";
    private static final Pattern LONE_DASH_CELL = Pattern.compile("(?<![^ \\t\\u00b7:])-(?![^ \\t\\u00b7])");
    private static final Pattern ISO_INSTANT = Pattern.compile("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}");

    private final BinaryUnderTest binary = BinaryUnderTest.locate("pm-operator", PmOperator.class,
                        MachinePaths.class, CommandLine.class, JsonFactory.class,
                        Terminal.class, LineReader.class, QrCode.class);

    private MockRuntime runtime;

    @BeforeEach
    void startRuntime() throws IOException {
        NativeRequirements.requireScript();
        startScenario(StandardScenarios.FULLY_ONBOARDED);
    }

    private void startScenario(String scenario) throws IOException {
        if (runtime != null) {
            runtime.close();
        }
        runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(scenario).timing(MockTiming.ORDERED).build());
        MockMachine.recordLiveRuntime(runtime);
    }

    @AfterEach
    void stopRuntime() {
        if (runtime != null) {
            runtime.close();
        }
    }

    @Test
    @DisplayName("plans at 120x30 opens the alternate screen and q restores the terminal")
    void plansAtOneHundredTwentyByThirty() throws Exception {
        try (var session = start(List.of("plans"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());

            assertViewOpen(session);
            // Beside the alternate screen and the cursor, the attributes: the selection is drawn in
            // reverse video (an attribute, not only a position), so a view that drops its styles
            // fails here even though the two assertions above still hold.
            assertFalse(session.screen().invertedRows().isEmpty(),
                                "the selected row is drawn in reverse: " + session.screenText());

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertTerminalRestored(session);
        }
        var written = recordVerification("tui-capability-" + binary.mode(), Map.of(
                            "mode", binary.mode(),
                            "columns", 120L,
                            "rows", 30L,
                            "alternate_screen", true));
        assertTrue(Files.readString(written).contains("\"mode\":\"" + binary.mode() + "\""), written.toString());
    }

    @Test
    @DisplayName("the process on the terminal is the native image or a JVM, as the recorded mode says")
    void runsTheBinaryItsModeNames() throws Exception {
        try (var session = start(List.of("plans"), Map.of(), 80, 24)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());

            var executables = session.runningExecutables().stream()
                                .map(command -> Path.of(command).getFileName().toString()).toList();

            assertTrue(executables.contains("native".equals(binary.mode()) ? "pm-operator" : "java"),
                                binary.mode() + ": " + executables);
            assertFalse(executables.contains("native".equals(binary.mode()) ? "java" : "pm-operator"),
                                binary.mode() + ": " + executables);

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
    }

    @Test
    @DisplayName("plans at 80x24 opens the alternate screen and q restores the terminal")
    void plansAtEightyByTwentyFour() throws Exception {
        try (var session = start(List.of("plans"), Map.of(), 80, 24)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertTerminalRestored(session);
        }
    }

    @Test
    @DisplayName("plans at 80x24 in running work opens the overview and q restores the terminal")
    void plansAtEightyByTwentyFourRunningWork() throws Exception {
        startScenario(StandardScenarios.RUNNING_WORK);
        try (var session = start(List.of("plans"), Map.of(), 80, 24)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertTerminalRestored(session);
        }
    }

    @Test
    @DisplayName("--tui opens the overview directly")
    void tuiFlagOpens() throws Exception {
        try (var session = start(List.of("--tui"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertTerminalRestored(session);
        }
    }

    @Test
    @DisplayName("plan fix-relay opens the plan view and q restores the terminal")
    void planViewOpens() throws Exception {
        try (var session = start(List.of("plan", "fix-relay"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText("tokens so far", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertTerminalRestored(session);
        }
    }

    @ParameterizedTest(name = "the help overlay of the {0} names every key, groups them, and closes on the first Esc")
    @MethodSource("levels")
    @DisplayName("? opens the help overlay as a box over every level, and the first Esc closes it without residue")
    void helpOverlayShowsAllKeys(String level, List<String> arguments, String toLevel, String startMark,
                        String mark, TuiLevel.Kind kind) throws Exception {
        try (var session = start(arguments, Map.of(), 80, 24)) {
            assertTrue(session.awaitText(startMark, TIMEOUT), session.screenText());
            enterLevel(session, toLevel, mark);

            session.send("?");
            assertTrue(session.awaitText("Esc close", TIMEOUT), session.screenText());
            assertTrue(session.awaitText("\u250c keys ", TIMEOUT), session.screenText());
            var overlay = session.screenText();
            var box = overlay.lines().filter(line -> line.startsWith("\u2502")).toList();
            var tokens = box.stream()
                                .flatMap(line -> Arrays.stream(line.replace("\u2502", " ").split("\\s+")))
                                .filter(token -> !token.isEmpty())
                                .collect(Collectors.toSet());

            assertAll(
                                () -> assertTrue(overlay.contains("\u250c keys "), overlay),
                                () -> assertTrue(overlay.contains("\u2514"), overlay),
                                () -> assertTrue(box.stream().anyMatch(line -> line.startsWith("\u2502 move")), overlay),
                                () -> assertTrue(box.stream().anyMatch(line -> line.startsWith("\u2502 open")), overlay),
                                () -> assertTrue(box.stream().anyMatch(line -> line.startsWith("\u2502 actions")),
                                                    overlay),
                                () -> assertTrue(box.stream().anyMatch(line -> line.startsWith("\u2502 views")), overlay),
                                () -> assertTrue(box.stream().anyMatch(line -> line.startsWith("\u2502 leave")), overlay),
                                () -> assertTrue(tokens.contains("PgUp"), overlay),
                                () -> TuiKeyRegistry.bindings(kind).stream()
                                                    .filter(binding -> !(binding.action() == TuiKeyAction.BACK
                                                                        && kind == TuiLevel.Kind.OVERVIEW))
                                                    .map(binding -> TuiKeyRegistry.displayOf(binding.trigger()))
                                                    .forEach(display -> assertTrue(tokens.contains(display),
                                                                        "the overlay does not name " + display + ":\n" + overlay))
            );

            session.send("\u001b");
            assertTrue(awaitGone(session, "Esc close"), session.screenText());
            var closed = session.screenText();
            assertAll(
                                () -> assertFalse(closed.contains("\u250c"), closed),
                                () -> assertFalse(closed.contains("\u2514"), closed),
                                () -> assertFalse(closed.contains("Esc close"), closed),
                                () -> assertFalse(closed.contains("views"), closed),
                                () -> assertTrue(closed.contains("move"), closed),
                                () -> assertTrue(closed.contains(mark), closed)
            );

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
    }

    @ParameterizedTest(name = "the {0} shows no residue of the help overlay's footer")
    @MethodSource("levels")
    @DisplayName("the footer of every level ends without a fragment of the overlay's Esc close")
    void footerHasNoResidue(String level, List<String> arguments, String toLevel, String startMark,
                        String mark, TuiLevel.Kind kind) throws Exception {
        try (var session = start(arguments, Map.of(), 80, 24)) {
            assertTrue(session.awaitText(startMark, TIMEOUT), session.screenText());
            enterLevel(session, toLevel, mark);

            session.send("?");
            assertTrue(session.awaitText("Esc close", TIMEOUT), session.screenText());
            session.send("?");
            assertTrue(awaitGone(session, "Esc close"), session.screenText());

            var footer = session.screenText().lines()
                                .filter(line -> line.contains("move") || line.contains("leave"))
                                .findFirst()
                                .orElse("");
            // Which levels leave keys out at 80 columns is derived from the registry, not listed: a
            // footer is cut exactly when a cell the registry declares for the level is not drawn.
            var cut = TuiKeyRegistry.footerEntries(kind).stream()
                                .filter(entry -> entry.action() != TuiKeyAction.REPORTS)
                                // An activity entry its row shows whole opens nothing, so Enter is not offered there.
                                .filter(entry -> kind != TuiLevel.Kind.PLAN_ACTIVITY || entry.action() != TuiKeyAction.OPEN)
                                .map(entry -> entry.display() + " " + TuiKeyRegistry.label(entry.action(), kind, "en", 0))
                                .anyMatch(cell -> !footer.contains(cell));
            assertAll(
                                () -> assertTrue(footer.contains("move"), session.screenText()),
                                () -> assertTrue(footer.contains("? help") || footer.contains("? more"),
                                                    "the ? key is drawn as ? help or as ? more: " + footer),
                                () -> assertFalse(footer.contains("? help") && footer.contains("? more"),
                                                    "the ? key is drawn once: " + footer),
                                () -> assertTrue(!cut || footer.contains("? more"), footer),
                                () -> assertFalse(!cut && footer.contains("? more"),
                                                    "a footer that left nothing out never advertises ? more: " + footer),
                                () -> assertFalse(footer.contains("Esc close"), footer),
                                () -> assertFalse(footer.contains("views"), footer),
                                () -> assertFalse(footer.contains("\u2502"), footer),
                                () -> assertFalse(footer.contains("\u2026"), footer)
            );

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
    }

    /**
     * The three levels a plan's work is read on, each with the mark that proves the level is the
     * one under test: the command that opens it, the keys that reach it from there, and its text.
     *
     * @return the cases of the two help-overlay tests
     */
    static Stream<Arguments> levels() {
        return Stream.of(
                            Arguments.of("overview", List.of("plans"), "", "What needs you", "What needs you",
                                                TuiLevel.Kind.OVERVIEW),
                            Arguments.of("plan view", List.of("plan", "fix-relay"), "", "A model works",
                                                "A model works", TuiLevel.Kind.PLAN),
                            Arguments.of("activity", List.of("plan", "fix-relay"), "\n", "A model works",
                                                "attempt 1", TuiLevel.Kind.PLAN_ACTIVITY)
        );
    }

    /**
     * Moves the view one level down, once the level below is drawn: the row the selection sits on
     * is loaded after the view's first frame, so the case waits for it before it types the key.
     *
     * @param session the running view
     * @param keys    the key that opens the next level, or the empty string
     * @param mark    the text that proves the level under test is shown
     * @throws InterruptedException if the wait is interrupted
     */
    private static void enterLevel(PtySession session, String keys, String mark) throws Exception {
        if (keys.isEmpty()) {
            return;
        }
        assertTrue(session.awaitText("TASK-003", TIMEOUT), session.screenText());
        session.send(keys);
        assertTrue(session.awaitText(mark, TIMEOUT), session.screenText());
    }

    private static boolean awaitGone(PtySession session, String text) throws InterruptedException {
        var deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            if (!session.screenText().contains(text)) {
                return true;
            }
            LockSupport.parkNanos(25_000_000L);
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
        return false;
    }

    @Test
    @DisplayName("projects opens the explorer and q restores the terminal")
    void projectsOpens() throws Exception {
        try (var session = start(List.of("projects"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText("All projects", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertTerminalRestored(session);
        }
    }

    @Test
    @DisplayName("system in the console opens the system view and q returns to the prompt")
    void systemInConsoleOpens() throws Exception {
        startScenario(StandardScenarios.REPORTS_AND_SYSTEM);
        try (var session = start(List.of(), Map.of(), 120, 30)) {
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());

            session.send("system\n");
            assertTrue(session.awaitText("System", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());
            assertTerminalRestored(session);

            assertTrue(session.leaveConsole(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
    }

    @Test
    @DisplayName("plans --json prints JSON and never enters the alternate screen")
    void plansJsonStaysInline() throws Exception {
        try (var session = start(List.of("plans", "--json"), Map.of(), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());

            assertEquals(0, session.exitCode(), session.rawOutput());
            assertEquals(0, session.alternateScreenEntries(), session.rawOutput());
            assertTrue(session.rawOutput().contains("\"projects\""), session.rawOutput());
            assertTrue(session.rawOutput().contains("\"needs\""), session.rawOutput());
            assertFalse(session.rawOutput().contains("\"workers_count\""), session.rawOutput());
        }
    }

    @Test
    @DisplayName("50x20 falls back to the tree with the too-narrow line")
    void tooNarrowFallsBack() throws Exception {
        try (var session = start(List.of("plans"), Map.of(), 50, 20)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());

            assertEquals(0, session.exitCode(), session.rawOutput());
            assertEquals(0, session.alternateScreenEntries(), session.rawOutput());
            // The sentence is wider than the 50 columns: the writer of printed lines breaks it between two
            // words, at the width the terminal of this process reports, so no row holds the whole of it.
            var sentence = "The overview needs 60 columns, this terminal has 50; here is the tree instead.";
            assertTrue(TestText.unwrapped(session.rawOutput()).contains(sentence), session.rawOutput());
            assertFalse(session.rawOutput().contains(sentence), session.rawOutput());
            assertTrue(session.rawOutput().contains("pm-mcp-clients"), session.rawOutput());
        }
    }

    @Test
    @DisplayName("a printed verb is broken at the width its terminal reports, and opens no terminal to learn it")
    void printedVerbIsBrokenAtTheTerminalsWidth() throws Exception {
        var columns = 40;
        try (var session = start(List.of("status"), Map.of(), columns, 20)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());

            var rows = TestText.plain(session.rawOutput()).lines().map(String::stripTrailing)
                                .filter(row -> !row.isBlank()).toList();
            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                () -> assertTrue(rows.size() > 3, session.rawOutput()),
                                // A row is as wide as the terminal at most; only a single word may be wider.
                                () -> assertEquals(List.of(), rows.stream()
                                                    .filter(row -> row.codePointCount(0, row.length()) > columns
                                                                        && row.strip().contains(" "))
                                                    .toList(), session.rawOutput()),
                                // The mode queries of a terminal that was opened: none is sent to print.
                                () -> assertFalse(session.rawOutput().contains("$p"), session.rawOutput()));
        }
    }

    @Test
    @DisplayName("TERM=dumb names the reason and prints the tree")
    void dumbTerminalFallsBack() throws Exception {
        try (var session = start(List.of("plans"), Map.of(TERM, "dumb"), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());

            assertEquals(0, session.exitCode(), session.rawOutput());
            assertEquals(0, session.alternateScreenEntries(), session.rawOutput());
            assertTrue(session.rawOutput().contains("dumb terminal"), session.rawOutput());
            assertTrue(session.rawOutput().contains("Runtime"), session.rawOutput());
        }
    }

    @Test
    @DisplayName("console.full_screen=false names the reason and prints the tree")
    void configuredOffFallsBack() throws Exception {
        Files.writeString(runtime.base().resolve("machine-config.json"),
                            "{\"format_version\":1,\"console\":{\"full_screen\":false}}");
        try (var session = start(List.of("plans"), Map.of(), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());

            assertEquals(0, session.exitCode(), session.rawOutput());
            assertEquals(0, session.alternateScreenEntries(), session.rawOutput());
            assertTrue(session.rawOutput().contains("machine-config.json"), session.rawOutput());
            assertTrue(session.rawOutput().contains("Runtime"), session.rawOutput());
        }
    }

    @Test
    @DisplayName("the VS Code-shaped terminal (vscode program, xterm type, 80x24) opens the view")
    void vscodeShapedTerminalOpens() throws Exception {
        try (var session = start(List.of("plans"),
                                 Map.of(TERM_PROGRAM, "vscode", TERM, "xterm-256color"), 80, 24)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertTerminalRestored(session);
        }
    }

    @Test
    @DisplayName("typing plans in the console opens the same view and returns to the prompt")
    void consolePlansHandsOff() throws Exception {
        try (var session = start(List.of(), Map.of(), 120, 30)) {
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());

            session.send("plans\n");
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());
            assertTerminalRestored(session);

            assertTrue(session.leaveConsole(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
    }

    @Test
    @DisplayName("typing tui in the console opens the same view and returns to the prompt")
    void consoleTuiHandsOff() throws Exception {
        try (var session = start(List.of(), Map.of(), 120, 30)) {
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());

            session.send("tui\n");
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertViewOpen(session);

            session.send("q");
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());
            assertTerminalRestored(session);

            assertTrue(session.leaveConsole(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
    }

    @Test
    @DisplayName("the captured screens and transcripts of overview, plan view, epic, status, questions and projects contain no raw wire token, lone dash cell or ISO instant")
    void screensAndTranscriptsHaveNoRawWireTokensOrPlaceholders() throws Exception {
        try (var session = start(List.of("plans"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertNoRawResidue("overview", session.screenText());
            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }

        try (var session = start(List.of("plan", "fix-relay"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText("tokens so far", TIMEOUT), session.rawOutput());
            assertNoRawResidue("plan view", session.screenText());
            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }

        try (var session = start(List.of("plan", "fix-relay"), Map.of(TERM, "dumb"), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertNoRawResidue("plan tree", session.screenText());
        }

        try (var session = start(List.of("epic", "relay-hardening"), Map.of(), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertNoRawResidue("printed epic", session.screenText());
        }

        try (var session = start(List.of("status"), Map.of(), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertNoRawResidue("status", session.screenText());
        }

        try (var session = start(List.of("projects", "--list"), Map.of(), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertNoRawResidue("projects", session.screenText());
        }

        startScenario(StandardScenarios.RUNNING_WORK);
        runtime.goToState("decisions.open");
        try (var session = start(List.of("questions"), Map.of(), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            var questionsScreen = session.screenText();
            assertNoRawResidue("questions", questionsScreen);
            assertTrue(questionsScreen.contains("CI check · integration-tests"), questionsScreen);
        }
    }

    static void assertNoRawResidue(String surface, String text) {
        assertAll(
                            () -> assertFalse(text.contains("remediation."), surface + " contains remediation.:\n" + text),
                            () -> assertFalse(text.contains("ci_check:"), surface + " contains ci_check::\n" + text),
                            () -> assertFalse(text.contains("(step current)"), surface + " contains (step current):\n" + text),
                            () -> assertFalse(LONE_DASH_CELL.matcher(text).find(), surface + " contains a lone '-' cell:\n" + text),
                            () -> assertFalse(ISO_INSTANT.matcher(text).find(), surface + " contains an ISO instant:\n" + text)
        );
    }

    @Test
    @DisplayName("the residue check fails on every planted token and placeholder and passes a hyphen inside a word")
    void residueCheckFailsOnPlantedResidue() {
        assertAll(Stream.concat(
                            Stream.of("remediation.ci-failure", "ci_check:integration-tests", "refine (step current)",
                                                "pid       -", "- \u00b7 running", "value: -", "since 2026-10-20T11:55")
                                                .map(planted -> (Executable) () -> assertThrows(AssertionError.class,
                                                                    () -> assertNoRawResidue("planted", planted), planted)),
                            Stream.<Executable>of(() -> assertNoRawResidue("clean",
                                                "TASK-001 refine \u00b7 waiting \u00b7 24 d"))));
    }

    @Test
    @DisplayName("the recorded transcripts carry none of the raw wire tokens or placeholders")
    void transcriptsHaveNoRawResidue() throws Exception {
        var directory = Path.of("src", "test", "resources", "transcript");
        assertTrue(Files.isDirectory(directory), "the transcript resources are read from " + directory);
        try (var files = Files.list(directory)) {
            var transcripts = files.filter(path -> path.getFileName().toString().endsWith(".transcript")).toList();
            assertFalse(transcripts.isEmpty(), "no transcript was found in " + directory);
            for (var transcript : transcripts) {
                var text = Files.readString(transcript);
                assertFalse(text.isBlank(), transcript.getFileName() + " is empty");
                assertNoRawResidue(transcript.getFileName().toString(), text);
            }
        }
    }

    @Test
    @DisplayName("the design's roles reach the running-work views: colour on a glyph only, a bold header, no faint text and the selection in plain reverse")
    void rolesReachTheViews() throws Exception {
        startScenario(StandardScenarios.RUNNING_WORK);
        try (var session = start(List.of("plans"), Map.of(), 120, 30)) {
            // The header carries the count only once the event stream is open; until then it says
            // that the view reconnects, and no unselected row holds the glyph.
            var overview = awaitDrawn(session, screen -> screen.lines().getFirst().contains(Glyphs.NEEDS));
            assertBoldCell(overview, 0);
            assertSelectionPlain(overview);
            assertColourOutsideSelection(overview, "!", 3);

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        try (var session = start(List.of("plan", "fix-relay"), Map.of(), 120, 30)) {
            var plan = awaitDrawn(session, screen -> screen.lines().stream()
                                .anyMatch(line -> line.contains("tokens so far")));
            assertColour(plan, "\u2713", 2);
            assertNoColourOfCell(plan, "tokens so far");

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        try (var session = start(List.of("status"), Map.of(), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertColourInRowContaining(session.screen(), "landing failed", "!", 1);
        }
        startScenario(StandardScenarios.REPORTS_AND_SYSTEM);
        try (var session = start(List.of(), Map.of(), 120, 30)) {
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());
            session.send("system\n");
            var system = awaitDrawn(session, screen -> screen.lines().getFirst().contains("System"));
            assertTrue(system.alternateScreenActive(), session.screenText());
            assertRuleFaint(system);

            session.send("q");
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());

            assertTrue(session.leaveConsole(TIMEOUT), session.rawOutput());
        }
    }

    @ParameterizedTest(name = "NO_COLOR={0}")
    @ValueSource(strings = {"", "1"})
    @DisplayName("--help on a colour terminal: option names bold, no colour, with and without NO_COLOR")
    void helpIsBoldAndNeverColoured(String noColor) throws Exception {
        var environment = noColor.isEmpty() ? Map.of(TERM, "xterm-256color")
                            : Map.of(TERM, "xterm-256color", "NO_COLOR", noColor);
        try (var session = start(List.of("roles", "qualify", "--help"), environment, 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            var raw = session.rawOutput();
            assertAll(
                                () -> assertTrue(raw.contains("\u001b[1m--project"), raw),
                                () -> assertFalse(TestText.coloured(raw), raw)
            );
        }
    }

    @Test
    @DisplayName("--help on TERM=dumb writes no SGR sequence at all")
    void helpOnDumbTerminalHasNoSgr() throws Exception {
        try (var session = start(List.of("--help"), Map.of(TERM, "dumb"), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            var raw = session.rawOutput();
            assertAll(
                                () -> assertTrue(raw.contains("Usage:") || raw.contains("Verwendung:"), raw),
                                () -> assertFalse(raw.contains("\u001b["), raw)
            );
        }
    }

    @Test
    @DisplayName("Ctrl+C at the entry's where prompt on TERM=dumb returns to the console prompt, never exit 130")
    void ctrlCAtEntryWherePromptOnDumbLeavesToPrompt() throws Exception {
        startScenario(StandardScenarios.ONBOARDING);
        try (var session = start(List.of(), Map.of(TERM, "dumb"), 120, 30)) {
            assertTrue(session.awaitText("Where do you want to set it up?", TIMEOUT), session.rawOutput());
            session.send("\u0003");
            assertTrue(session.awaitConsolePrompt(TIMEOUT),
                                "exit=" + session.exitCode() + " raw=" + session.rawOutput());
            assertFalse(session.awaitExit(Duration.ofMillis(200)), session.rawOutput());
            assertTrue(session.leaveConsole(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
    }

    @Test
    @DisplayName("NO_COLOR writes no colour attribute, TERM=dumb no attribute at all")
    void colourSwitchesOff() throws Exception {
        startScenario(StandardScenarios.RUNNING_WORK);
        try (var session = start(List.of("plans"), Map.of("NO_COLOR", "1"), 120, 30)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertNoColour("the NO_COLOR view", session.screen());

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        try (var session = start(List.of("plans"), Map.of(TERM, "dumb"), 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertNoAttribute("the TERM=dumb tree", session.screen());
        }
    }

    /**
     * Waits for a full-screen view that is drawn to its end: the footer is the last line of a frame,
     * so a screen without it may still miss rows or their attributes.
     *
     * @param session the running session
     * @param state   the state the drawn view has to show
     * @return the screen that shows it
     * @throws InterruptedException if interrupted while waiting
     */
    private static AnsiScreen awaitDrawn(PtySession session, Predicate<AnsiScreen> state)
                        throws InterruptedException {
        return session.awaitScreen(screen -> screen.lines().getLast().contains("q leave") && state.test(screen),
                            TIMEOUT).orElseThrow(() -> new AssertionError(
                            "the view did not reach the expected state in time:\n" + session.screenText()));
    }

    /**
     * @param screen the captured screen
     * @param row    the zero-based row
     */
    static void assertBoldCell(AnsiScreen screen, int row) {
        assertTrue(screen.cellStyles().get(row).stream().anyMatch(AnsiScreen.CellStyle::bold),
                            "row " + (row + 1) + " carries no bold cell: " + screen.lines().get(row));
    }

    /**
     * Asserts that every selected row is plain reverse video: no role colour, bold, faint or
     * background colour beyond the reverse attribute itself. The last column belongs to no row and
     * carries nothing (CR2-351).
     *
     * @param screen the captured screen
     */
    static void assertSelectionPlain(AnsiScreen screen) {
        assertFalse(screen.invertedRows().isEmpty(), "no selected row was drawn");
        for (int row : screen.invertedRows()) {
            var cells = screen.cellStyles().get(row);
            assertEquals(AnsiScreen.CellStyle.PLAIN, cells.getLast(), "the cell behind selected row " + (row + 1));
            for (var cell : cells.subList(0, cells.size() - 1)) {
                assertTrue(cell.reverse() && cell.colour() < 0 && cell.background() < 0 && !cell.bold()
                                    && !cell.dim(),
                                    "selected row " + (row + 1) + " carries an attribute beyond reverse: "
                                                        + screen.lines().get(row));
            }
        }
    }

    /**
     * @param screen the captured screen
     * @param needle the text whose cell is read
     * @param colour the foreground colour index the cell must carry
     */
    static void assertColourOutsideSelection(AnsiScreen screen, String needle, int colour) {
        for (int row = 0; row < screen.lines().size(); row++) {
            if (screen.invertedRows().contains(row)) {
                continue;
            }
            var line = screen.lines().get(row);
            int column = line.indexOf(needle);
            if (column < 0) {
                continue;
            }
            var cell = screen.cellStyles().get(row).get(column);
            assertEquals(colour, cell.colour(),
                                needle + " is not colour " + colour + " at row " + (row + 1) + ": " + line
                                                    + " / " + cell.text());
            return;
        }
        throw new AssertionError("no unselected row holds " + needle + ":\n" + String.join("\n",
                            screen.lines()));
    }

    /**
     * @param screen  the captured screen
     * @param rowText text a row must contain to be inspected
     * @param needle  the text whose cell is read
     * @param colour  the foreground colour index the cell must carry
     */
    static void assertColourInRowContaining(AnsiScreen screen, String rowText, String needle, int colour) {
        for (int row = 0; row < screen.lines().size(); row++) {
            var line = screen.lines().get(row);
            if (!line.contains(rowText)) {
                continue;
            }
            int column = line.indexOf(needle);
            if (column < 0) {
                continue;
            }
            var cell = screen.cellStyles().get(row).get(column);
            assertEquals(colour, cell.colour(),
                                needle + " is not colour " + colour + " at row " + (row + 1) + ": " + line
                                                    + " / " + cell.text());
            return;
        }
        throw new AssertionError("no row with " + rowText + " holds " + needle + ":\n" + String.join("\n",
                            screen.lines()));
    }

    /**
     * @param screen the captured screen
     * @param needle the text whose cell is read
     * @param colour the foreground colour index the cell must carry
     */
    static void assertColour(AnsiScreen screen, String needle, int colour) {
        for (int row = 0; row < screen.lines().size(); row++) {
            var line = screen.lines().get(row);
            int column = line.indexOf(needle);
            if (column < 0) {
                continue;
            }
            var cell = screen.cellStyles().get(row).get(column);
            assertEquals(colour, cell.colour(),
                                needle + " is not colour " + colour + " at row " + (row + 1) + ": " + line
                                                    + " / " + cell.text());
            return;
        }
        throw new AssertionError("no row holds " + needle + ":\n" + String.join("\n", screen.lines()));
    }

    /**
     * @param screen the captured screen
     * @param text   text whose cells must carry no role colour
     */
    static void assertNoColourOfCell(AnsiScreen screen, String text) {
        for (int row = 0; row < screen.lines().size(); row++) {
            var line = screen.lines().get(row);
            int column = line.indexOf(text);
            if (column < 0) {
                continue;
            }
            var cell = screen.cellStyles().get(row).get(column);
            assertTrue(cell.colour() < 0, text + " carries a role colour at row " + (row + 1) + ": " + line);
            return;
        }
        throw new AssertionError("no row holds " + text + ":\n" + String.join("\n", screen.lines()));
    }

    /**
     * @param screen the captured screen
     */
    static void assertRuleFaint(AnsiScreen screen) {
        var ruleRow = screen.lines().get(1);
        assertTrue(ruleRow.chars().allMatch(ch -> ch == 0x2500), "second row is no rule: " + ruleRow);
        assertTrue(screen.cellStyles().get(1).stream().allMatch(AnsiScreen.CellStyle::dim),
                            "the rule is not faint:\n" + String.join("\n", screen.lines()));
        for (int row = 0; row < screen.lines().size(); row++) {
            var line = screen.lines().get(row);
            var cells = screen.cellStyles().get(row);
            if (cells.stream().anyMatch(AnsiScreen.CellStyle::dim)) {
                assertTrue(!line.isEmpty() && line.chars().allMatch(ch -> ch == 0x2500),
                                    "text is faint at row " + (row + 1) + ":\n"
                                                        + String.join("\n", screen.lines()));
            }
        }
    }

    /**
     * @param surface the name of the surface
     * @param screen  the captured screen
     */
    static void assertNoColour(String surface, AnsiScreen screen) {
        assertTrue(screen.cellStyles().stream().flatMap(List::stream).allMatch(cell -> cell.colour() < 0),
                            surface + " writes a colour attribute:\n" + String.join("\n", screen.lines()));
    }

    /**
     * @param surface the name of the surface
     * @param screen  the captured screen
     */
    static void assertNoAttribute(String surface, AnsiScreen screen) {
        assertTrue(screen.cellStyles().stream().flatMap(List::stream)
                                                .allMatch(cell -> cell.colour() < 0 && !cell.bold() && !cell.dim() && !cell.reverse()),
                            surface + " writes an attribute:\n" + String.join("\n", screen.lines()));
    }

    @Test
    @DisplayName("every full-screen header carries the brand line and the console greeting stays as shipped")
    void brandLineInEveryHeader() throws Exception {
        startScenario(StandardScenarios.RUNNING_WORK);
        try (var session = start(List.of("plans"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText("plan-marshall  What needs you \u00b7 what runs", TIMEOUT),
                                session.rawOutput());

            session.send("R");
            assertTrue(session.awaitText("plan-marshall  Reports", TIMEOUT), session.rawOutput());

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        try (var session = start(List.of("plan", "fix-relay"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText(
                                "plan-marshall  pm-mcp-clients \u203a Relay Hardening \u203a Fix Relay Transport \u203a execute",
                                TIMEOUT), session.rawOutput());

            session.send("e");
            assertTrue(session.awaitText("\u00b7 epic", TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("plan-marshall  pm-mcp-clients \u203a relay-hardening", TIMEOUT),
                                session.rawOutput());

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        try (var session = start(List.of("projects"), Map.of(), 120, 30)) {
            assertTrue(session.awaitText("plan-marshall  Projects", TIMEOUT), session.rawOutput());

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        try (var session = start(List.of(), Map.of(), 120, 30)) {
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());
            var greeting = session.screenText();
            assertTrue(greeting.contains("pm-mcpd 0.9.1 running"), greeting);
            assertFalse(greeting.contains("plan-marshall  " + Glyphs.RUNNING + " Runtime running"),
                                "the greeting is not the brand line: " + greeting);

            session.send("system\n");
            assertTrue(session.awaitText("plan-marshall  System", TIMEOUT), session.rawOutput());
            session.send("q");
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());

            assertTrue(session.leaveConsole(TIMEOUT), session.rawOutput());
        }
    }

    @Test
    @DisplayName("LANG=C renders every view, printed command, and dialogue in ASCII, with no byte above 0x7F")
    void langCRendersAscii() throws Exception {
        var langC = Map.of("LANG", "C");
        try (var session = start(List.of("plans"), langC, 120, 30)) {
            assertTrue(session.awaitText("What needs you", TIMEOUT), session.rawOutput());
            assertNoHighByte("overview", session.screenText());

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
        try (var session = start(List.of("plan", "fix-relay"), langC, 120, 30)) {
            assertTrue(session.awaitText("tokens so far", TIMEOUT), session.rawOutput());
            assertNoHighByte("plan view", session.screenText());

            session.send("q");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
        }
        try (var session = start(List.of("status"), langC, 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertNoHighByte("printed tree", session.screenText());
            assertTrue(session.screenText().contains("landing CI failure"), session.screenText());
        }
        for (var printed : List.of(
                            List.of("needs"),
                            List.of("reports"),
                            List.of("projects", "--list"),
                            List.of("find", "fix", "--print"),
                            List.of("epic", "relay-hardening"))) {
            try (var session = start(printed, langC, 120, 30)) {
                assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
                assertEquals(0, session.exitCode(), session.rawOutput());
                assertNoHighByte("printed " + printed, session.screenText());
            }
        }

        // ConsolePrompt on FULLY_ONBOARDED (needs-count prompt converted with '!' and '>')
        try (var session = start(List.of(), langC, 120, 30)) {
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("!5 >", TIMEOUT), session.rawOutput());
            var screen = session.screenText();
            assertNoHighByte("ConsolePrompt", screen);
            assertTrue(screen.contains("pm !5 >"), screen);
            assertTrue(session.leaveConsole(TIMEOUT), session.rawOutput());
        }
    }

    @Test
    @DisplayName("LANG=C renders console notices, chat, review, and action dialogues in ASCII")
    void langCRendersAsciiRunningWorkAndSystem() throws Exception {
        var langC = Map.of("LANG", "C");
        // WorkChatDialogue and ReviewDialogue on RUNNING_WORK
        startScenario(StandardScenarios.RUNNING_WORK);
        try (var session = start(List.of("epic", "findings", "relay-hardening"), langC, 120, 30)) {
            assertTrue(session.awaitText("findings review", TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("  >", TIMEOUT), session.rawOutput());
            assertNoHighByte("ReviewDialogue", session.screenText());
            session.send("q\n");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        try (var session = start(List.of("plan", "chat", "fix-relay"), langC, 120, 30)) {
            assertTrue(session.awaitText("  >", TIMEOUT), session.rawOutput());
            assertNoHighByte("WorkChatDialogue", session.screenText());
            session.send("q\n");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        // ConsolePrompt and ConsoleNotice on RUNNING_WORK
        try (var session = start(List.of(), langC, 120, 30)) {
            assertTrue(session.awaitConsolePrompt(TIMEOUT), session.rawOutput());
            var screen = session.screenText();
            assertNoHighByte("ConsolePrompt and ConsoleNotice", screen);
            assertTrue(screen.contains("pm-mcpd 0.9.1 running"), screen);
            assertTrue(screen.contains("pm !18 >"), screen);
            assertTrue(session.leaveConsole(TIMEOUT), session.rawOutput());
        }

        // WorkActionDialogue and printed system on REPORTS_AND_SYSTEM
        startScenario(StandardScenarios.REPORTS_AND_SYSTEM);
        runtime.goToState("system.running");
        try (var session = start(List.of("system"), langC, 120, 30)) {
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertNoHighByte("printed system", session.screenText());
        }
        try (var session = start(List.of("runtime", "stop"), langC, 120, 30)) {
            assertTrue(session.awaitText("1) Stop when done <-", TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("  >", TIMEOUT), session.rawOutput());
            assertNoHighByte("WorkActionDialogue", session.screenText());
            session.send("k\n");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
    }

    @Test
    @DisplayName("LANG=C renders start and state dialogues in ASCII")
    void langCRendersAsciiStartAndStateDialogues() throws Exception {
        var langC = Map.of("LANG", "C");
        // StartRenderer, StartDialogue, StartPrompt, and StateDialogue on PROJECTS_AND_START
        startScenario(StandardScenarios.PROJECTS_AND_START);
        try (var session = start(List.of("plan", "add", "--project", "pm-mcp-clients"), langC, 120, 30)) {
            assertTrue(session.awaitText("[1/2] Sources -", TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("  >", TIMEOUT), session.rawOutput());
            assertNoHighByte("StartRenderer/StartDialogue/StartPrompt", session.screenText());
            session.send("q\n");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
        runtime.goToState("projects.being-added");
        try (var session = start(List.of("project", "setup", "cui-parent"), langC, 120, 30)) {
            assertTrue(session.awaitText("Record this choice? [Enter]", TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("  >", TIMEOUT), session.rawOutput());
            assertNoHighByte("StateDialogue", session.screenText());
            session.send("q\n");
            assertTrue(session.awaitExit(TIMEOUT), session.rawOutput());
        }
    }

    static void assertNoHighByte(String surface, String text) {
        var highByte = text.codePoints().filter(codePoint -> codePoint > 0x7F).findFirst();
        assertTrue(highByte.isEmpty(), surface + " carries U+"
                            + (highByte.isPresent() ? Integer.toHexString(highByte.getAsInt()) : "")
                            + " under LANG=C:\n" + text);
    }

    /** The view holds the terminal: the alternate screen, entered once, with the cursor hidden. */
    private static void assertViewOpen(PtySession session) {
        assertAll(
                            () -> assertTrue(session.alternateScreenActive(), session.screenText()),
                            () -> assertEquals(1, session.alternateScreenEntries(), session.rawOutput()),
                            () -> assertEquals(0, session.alternateScreenExits(), session.rawOutput()),
                            () -> assertFalse(session.cursorVisible(), "the view hides the cursor"));
    }

    /** The view gave the terminal back: the alternate screen left once, and the cursor shown again. */
    private static void assertTerminalRestored(PtySession session) {
        assertAll(
                            () -> assertFalse(session.alternateScreenActive(), session.screenText()),
                            () -> assertEquals(1, session.alternateScreenExits(), session.rawOutput()),
                            () -> assertTrue(session.cursorVisible(), "the cursor is shown again"));
    }

    private PtySession start(List<String> arguments, Map<String, String> extraEnvironment,
                        int columns, int rows) throws IOException {
        var environment = new HashMap<>(runtime.environment());
        environment.put("USER", "operator");
        environment.put("HOSTNAME", "pty-host");
        environment.put("LANG", "en_US.UTF-8");
        environment.put(TERM, "xterm-256color");
        environment.put(PATH, "/usr/bin:/bin");
        // The view's saved selection and the history live outside the machine base; keep them in
        // the test's own tree so one case cannot open where another left off.
        environment.put("XDG_STATE_HOME", runtime.base().resolve("xdg-state").toString());
        environment.putAll(extraEnvironment);
        return PtySession.start(binary.with(arguments.toArray(String[]::new)), environment,
                            Path.of("").toAbsolutePath(), columns, rows);
    }

    /**
     * Records the mode the capability matrix ran in, so the report can name the native run when the
     * binary exists.
     *
     * @param item   the verification item
     * @param values the measured values
     * @return the written record
     * @throws IOException when the record cannot be written, which fails the test
     */
    private static Path recordVerification(String item, Map<String, Object> values) throws IOException {
        return VerificationResults.write(item, new LinkedHashMap<>(values), true);
    }
}
