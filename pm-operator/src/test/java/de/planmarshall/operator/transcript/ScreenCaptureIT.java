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
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.nayuki.qrcodegen.QrCode;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.BinaryUnderTest;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.PmOperator;
import de.planmarshall.operator.StartPrompt;
import de.planmarshall.operator.tui.AnsiScreen;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import com.fasterxml.jackson.core.JsonFactory;

import picocli.CommandLine;

/**
 * Runs a named screen-capture set on a real pseudo-terminal (CLI-CC-S-01): every non-blank,
 * non-comment line of {@code src/test/resources/screen-captures/{set}.txt} is one capture, and the
 * test writes the screen text, the cell attributes and the raw output below
 * {@code target/screens/{set}/} or, with {@code -Dpm.screens.out}, below that directory. A capture
 * that names keys to type before it shows the state those keys opened, and also writes the screen as it
 * was before them. Every screen is written with the raw output up to it as {@code .raw.txt}, for the
 * last one without the part the exit keys add. Keys in several steps, separated by {@code ;;},
 * write one screen per step, and a line whose size is {@code pipe} runs without a terminal.
 *
 * <p>{@code -Dpm.screens.dir} reads the set from a directory outside the tree, and every run writes
 * {@code results.tsv} beside its captures: one line per capture, so that a count of the set against it
 * shows a capture that is missing. {@code -Dpm.screens.keepGoing=true} records a failed line there and
 * does not fail the set, {@code -Dpm.screens.workers} runs several captures at a time, and
 * {@code -Dpm.screens.resume=true} leaves out the lines an earlier run recorded as written.
 *
 * <p>It is selected by {@code -Dpm.screens={set}} and skipped without it, so the ordinary
 * integration-test lane pays nothing for it. The command line is documented in
 * {@code doc/design/terminal-client/27-tui-testing.adoc}.
 */
@DisplayName("pm-operator screen captures on a real PTY")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnabledIfSystemProperty(named = "pm.screens", matches = "(?s).*\\P{javaWhitespace}.*")
class ScreenCaptureIT {

    private static final String PROPERTY = "pm.screens";
    private static final String OUTPUT_PROPERTY = "pm.screens.out";
    private static final String SET_DIR_PROPERTY = "pm.screens.dir";
    private static final String KEEP_GOING_PROPERTY = "pm.screens.keepGoing";
    private static final String WORKERS_PROPERTY = "pm.screens.workers";
    private static final String RESUME_PROPERTY = "pm.screens.resume";
    private static final String RESOURCE_DIR = "screen-captures";
    /** One line per capture of a run: name, {@code OK} or {@code FAIL}, milliseconds, message. */
    static final String RESULTS = "results.tsv";
    private static final String OK = "OK";
    /** The ending of a state that is entered without its automatic move. */
    private static final String HELD = "@held";
    /** Separates the steps of the keys before a capture: each step writes a screen of its own. */
    private static final String STEP = ";;";
    /** The size of a line that runs without a terminal. */
    private static final String PIPE = "pipe";
    private static final String OUTPUT_DIR = "screens";
    /** Names the raw output up to a written screen; for the last one, the exit keys' part left out. */
    static final String RAW = ".raw.txt";
    /** Names the screen as it was before the keys a line types before its capture. */
    private static final String BEFORE = ".before";
    /** What an entry of the broadcast field starts with when it names a control route, not a body. */
    private static final String CONTROL_ROUTE = "/mock/";
    private static final Duration SETTLE = Duration.ofMillis(600);
    private static final Duration EXIT_PAUSE = Duration.ofMillis(500);
    private static final Duration MIN_WAIT = Duration.ofSeconds(2);
    private static final Duration READY_TIMEOUT = Duration.ofSeconds(40);
    private static final Duration POLL = Duration.ofMillis(50);

    /** The console prompt's forms: bare, needs count, lifecycle, legacy badges, and ASCII. */
    private static final String CONSOLE_PROMPT = "pm \u203a";
    private static final String CONSOLE_PROMPT_ASCII = "pm >";
    private static final String ASCII_SUFFIX = "  > ";
    private static final String BADGED_CONSOLE_PROMPT = "pm [";
    private static final String NEEDS_CONSOLE_PROMPT = "pm !";
    private static final String LIFECYCLE_CONSOLE_PROMPT = "pm (";

    /** How long a broadcast may take to draw before a capture settles without it. */
    private static final Duration BROADCAST_GRACE = Duration.ofSeconds(3);

    /**
     * One capture line of the set.
     *
     * @param keys       the keys typed after the capture, usually {@code q} to leave the view
     * @param beforeKeys the keys typed before the capture is written, so that it shows the state they
     *                   opened; empty when the capture is the screen the verb opens
     * @param broadcast  what the mock is sent once the screen settled, so that the capture shows what
     *                   it drew: the body of a {@code POST /mock/broadcast}, or a control route of the
     *                   mock such as {@code /mock/stream/drop}; empty for none
     * @param expectedExit the exit code the capture expects, {@code 0} when the line names none
     * @param declaresExit whether the line names an expected exit at all
     * @param beforeBroadcast the keys typed once the screen settled and before the broadcast is sent,
     *                        so that the event arrives in the state they opened, a dialogue that
     *                        holds the notice back; empty for none
     */
    record Capture(String name, String scenario, List<String> states, List<String> command,
    String keys, int columns, int rows, String locale, Map<String, String> environment,
    String beforeKeys, String broadcast, int expectedExit, boolean declaresExit, String timing,
    String afterBroadcast, String beforeBroadcast) {

        /** @return whether the line runs without a terminal, its size being {@code pipe} */
        boolean piped() {
            return columns == 0;
        }
    }

    /**
     * How one capture of a run ended.
     *
     * @param failure what ended it, {@code null} for a capture that was written
     */
    record Result(String name, long millis, Throwable failure) {

        boolean ok() {
            return failure == null;
        }

        String line() {
            var message = ok() ? "" : String.valueOf(failure.getMessage()).replaceAll("\\s+", " ");
            return String.join("\t", name, ok() ? OK : "FAIL", Long.toString(millis), message);
        }
    }

    /** Writes the files of one capture below the output directory. */
    @FunctionalInterface
    interface Runner {
        void run(Capture capture, Path output) throws Exception;
    }

    private final BinaryUnderTest binary = BinaryUnderTest.locate("pm-operator", PmOperator.class,
                        MachinePaths.class, CommandLine.class, JsonFactory.class,
                        Terminal.class, LineReader.class, QrCode.class);

    @Test
    @DisplayName("the selected capture set writes its screen, attribute, and stdout files")
    void captureSet() throws Exception {
        var setName = System.getProperty(PROPERTY);
        Assumptions.assumeTrue(setName != null && !setName.isBlank(),
                            "-D" + PROPERTY + "={set} selects the screen-capture set");
        NativeRequirements.requireScript();

        var setDir = System.getProperty(SET_DIR_PROPERTY);
        var captures = setDir != null && !setDir.isBlank()
                            ? readSetFile(Path.of(setDir, setName + ".txt"))
                            : readSet(setName);
        assertFalse(captures.isEmpty(), "the capture set " + setName + " is empty");
        var selected = System.getProperty(OUTPUT_PROPERTY);
        var output = selected != null && !selected.isBlank()
                            ? Path.of(selected)
                            : Path.of("target", OUTPUT_DIR, setName);
        Files.createDirectories(output);

        var done = Boolean.getBoolean(RESUME_PROPERTY) ? recordedAsWritten(output) : Set.<String>of();
        var results = runSet(captures, output, Integer.getInteger(WORKERS_PROPERTY, 1), done, this::capture);
        if (!Boolean.getBoolean(KEEP_GOING_PROPERTY)) {
            // A line that fails does not keep the others from being written.
            assertAll(setName, results.stream().filter(result -> !result.ok()).map(result -> () -> {
                throw result.failure();
            }));
        }
    }

    /**
     * Runs the captures and records each in {@value #RESULTS} of the output directory.
     *
     * @param workers how many captures run at a time; each has its own runtime and terminal
     * @param done    the names an earlier run recorded as written, which are left out and keep their line
     * @return the results of the captures that ran, in the order of the set
     * @throws IOException if the results cannot be written
     */
    static List<Result> runSet(List<Capture> captures, Path output, int workers, Set<String> done, Runner runner)
                        throws IOException {
        var pending = captures.stream().filter(capture -> !done.contains(capture.name())).toList();
        List<Result> results;
        if (workers <= 1) {
            results = pending.stream().map(capture -> run(capture, output, runner)).toList();
        } else {
            try (var pool = Executors.newFixedThreadPool(workers)) {
                var running = pending.stream()
                                    .map(capture -> CompletableFuture.supplyAsync(() -> run(capture, output, runner), pool))
                                    .toList();
                results = running.stream().map(CompletableFuture::join).toList();
            }
        }
        var lines = new ArrayList<String>();
        done.stream().sorted().forEach(name -> lines.add(String.join("\t", name, OK, "0", "")));
        results.forEach(result -> lines.add(result.line()));
        Files.writeString(output.resolve(RESULTS), String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
        return results;
    }

    private static Result run(Capture capture, Path output, Runner runner) {
        var start = System.nanoTime();
        Throwable failure = null;
        try {
            runner.run(capture, output);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            failure = interrupted;
        }
        // A run of a set records whatever ends one capture and goes on with the next
        // cui-rewrite:disable InvalidExceptionUsageRecipe
        catch (Exception | AssertionError failed) {
            failure = failed;
        }
        return new Result(capture.name(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), failure);
    }

    /**
     * @param output the output directory of an earlier run
     * @return the names its {@value #RESULTS} records as written; empty when there is none
     * @throws IOException if the file cannot be read
     */
    static Set<String> recordedAsWritten(Path output) throws IOException {
        var file = output.resolve(RESULTS);
        if (!Files.exists(file)) {
            return Set.of();
        }
        var written = new HashSet<String>();
        for (var line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            var fields = line.split("\t", -1);
            if (fields.length >= 2 && OK.equals(fields[1])) {
                written.add(fields[0]);
            }
        }
        return Set.copyOf(written);
    }

    void capture(Capture capture, Path output) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0)
                                 .scenario(capture.scenario())
                                 .timing(timingOf(capture.timing()))
                                 .build())) {
            MockMachine.recordLiveRuntime(runtime);
            for (var state : capture.states()) {
                // `state@held` shows a state that moves on by itself: it is entered without its move.
                if (state.endsWith(HELD)) {
                    runtime.goToStateHeld(state.substring(0, state.length() - HELD.length()));
                } else {
                    runtime.goToState(state);
                }
            }
            if (capture.piped()) {
                runPiped(runtime, capture, output);
                return;
            }
            try (var session = start(runtime, capture)) {
                var consoleCapture = capture.command().isEmpty();
                assertTrue(awaitQuiet(session, !capture.keys().isEmpty(), consoleCapture, capture.expectedExit()),
                                    capture.name() + " did not settle within " + READY_TIMEOUT);
                if (!capture.beforeBroadcast().isEmpty()) {
                    var drawn = session.rawOutput().length();
                    var exits = session.screen().alternation().exits();
                    DialogueHarness.type(session, capture.beforeBroadcast());
                    assertTrue(awaitRedraw(session, drawn, exits, capture.beforeBroadcast()),
                                        capture.name() + " did not redraw after its pre-broadcast keys within "
                                                            + READY_TIMEOUT);
                }
                if (!capture.broadcast().isEmpty()) {
                    var event = !capture.broadcast().startsWith(CONTROL_ROUTE);
                    // A console prints an event at once, unless the keys before it opened a dialogue.
                    var printed = event && consoleCapture && capture.beforeBroadcast().isEmpty();
                    if (event) {
                        assertTrue(awaitEventStream(runtime), capture.name() + " opened no event stream");
                    }
                    var drawn = session.rawOutput().length();
                    var before = Set.copyOf(session.screen().lines());
                    BooleanSupplier answered = printed ? () -> drewALine(session, before)
                                        : () -> session.rawOutput().length() > drawn;
                    broadcast(runtime, capture.broadcast());
                    assertTrue(awaitBroadcast(session, answered, consoleCapture, capture.expectedExit()),
                                        capture.name() + " did not settle after the broadcast within " + READY_TIMEOUT);
                    assertTrue(!printed || drewALine(session, before),
                                        capture.name() + " drew nothing for its broadcast");
                }
                if (!capture.afterBroadcast().isEmpty()) {
                    var drawn = session.rawOutput().length();
                    var exits = session.screen().alternation().exits();
                    DialogueHarness.type(session, capture.afterBroadcast());
                    assertTrue(awaitRedraw(session, drawn, exits, capture.afterBroadcast()),
                                        capture.name() + " did not redraw after its post-broadcast keys within "
                                                            + READY_TIMEOUT);
                }
                if (capture.declaresExit() && session.exitCode() == null) {
                    // A line that names its exit expects the process to leave: a quiet prompt is not
                    // the refusal the capture is for, so wait for the exit before accepting it.
                    assertTrue(session.awaitExit(READY_TIMEOUT),
                                        capture.name() + " did not exit within " + READY_TIMEOUT);
                    assertTrue(session.awaitReader(READY_TIMEOUT),
                                        capture.name() + "'s output reader did not finish");
                }
                assertFalse(session.rawOutput().isEmpty(), capture.name() + " wrote nothing to the terminal");
                if (!capture.beforeKeys().isEmpty()) {
                    writeScreen(session, output, capture.name() + BEFORE);
                    typeBeforeKeys(session, capture, output);
                    // The exit keys follow the capture: a short pause keeps a lone Esc in the keys
                    // that opened this state from being read together with the exit key.
                    LockSupport.parkNanos(EXIT_PAUSE.toNanos());
                }
                writeScreen(session, output, capture.name());
                if (session.exitCode() != null) {
                    // A keys-empty capture never consults `settled`, so an unexpected exit has to
                    // be rejected here; only the exit the line declares is a capture.
                    assertEquals(capture.expectedExit(), session.exitCode(),
                                        capture.name() + " exited with " + session.exitCode());
                }
                if (capture.keys().isEmpty() || session.exitCode() != null) {
                    Files.writeString(output.resolve(capture.name() + ".stdout.txt"),
                                        session.rawOutput(), StandardCharsets.UTF_8);
                } else {
                    // The keys of a console capture end with `exit`: with questions open the console
                    // names them first, and the capture leaves with the second `exit` an operator types.
                    assertTrue(session.leaveWith(capture.keys(), READY_TIMEOUT),
                                        capture.name() + " did not exit within " + READY_TIMEOUT);
                    assertTrue(session.awaitReader(READY_TIMEOUT),
                                        capture.name() + "'s output reader did not finish");
                    // The whole output, the keys' part included: what a verb prints on leaving a
                    // view (`q`) is read here, the three files above are the view itself.
                    Files.writeString(output.resolve(capture.name() + ".stdout.txt"),
                                        session.rawOutput(), StandardCharsets.UTF_8);
                }
            }
        }
    }

    /**
     * Types the keys before the capture. Keys in one step must redraw the screen, as the capture is the
     * state they opened. Keys in several steps are a walk: each step writes {@code {name}.NN.txt} with its
     * attributes, and {@code {name}.steps.txt} says how much each step drew, so that a key that does
     * nothing is recorded as such and does not fail the line.
     */
    private static void typeBeforeKeys(PtySession session, Capture capture, Path output)
                        throws IOException, InterruptedException {
        var steps = capture.beforeKeys().split(STEP);
        var log = new StringBuilder();
        for (var index = 0; index < steps.length; index++) {
            var step = steps[index];
            var drawn = session.rawOutput().length();
            var exits = session.screen().alternation().exits();
            DialogueHarness.type(session, step);
            if (steps.length == 1) {
                assertTrue(awaitRedraw(session, drawn, exits, step),
                                    capture.name() + " did not redraw after its keys within " + READY_TIMEOUT);
                return;
            }
            var graceEnd = System.nanoTime() + BROADCAST_GRACE.toNanos();
            while (session.rawOutput().length() == drawn && System.nanoTime() < graceEnd) {
                LockSupport.parkNanos(POLL.toNanos());
            }
            var drew = session.rawOutput().length() > drawn;
            assertTrue(!drew || awaitRedraw(session, drawn, exits, step),
                                capture.name() + " did not settle after step " + (index + 1) + " within " + READY_TIMEOUT);
            var number = "%02d".formatted(index + 1);
            writeScreen(session, output, capture.name() + "." + number);
            log.append(number).append('\t').append(escaped(step)).append('\t')
                                .append(session.rawOutput().length() - drawn).append('\n');
        }
        Files.writeString(output.resolve(capture.name() + ".steps.txt"), log.toString(), StandardCharsets.UTF_8);
    }

    /**
     * Runs the verb without a terminal: its input is empty, and what it prints, what it writes as errors
     * and how it leaves are {@code {name}.out.txt}, {@code {name}.err.txt} and {@code {name}.exit.txt}.
     */
    private void runPiped(MockRuntime runtime, Capture capture, Path output) throws IOException, InterruptedException {
        var builder = new ProcessBuilder(binary.with(capture.command().toArray(String[]::new)))
                            .redirectInput(ProcessBuilder.Redirect.from(new File("/dev/null")))
                            .redirectOutput(output.resolve(capture.name() + ".out.txt").toFile())
                            .redirectError(output.resolve(capture.name() + ".err.txt").toFile());
        builder.environment().clear();
        builder.environment().putAll(environment(runtime, capture));
        var process = builder.start();
        try {
            if (!process.waitFor(READY_TIMEOUT)) {
                throw new AssertionError(capture.name() + " did not exit within " + READY_TIMEOUT);
            }
        } finally {
            // Also when the wait is interrupted: no child outlives the capture that started it.
            process.destroyForcibly();
        }
        Files.writeString(output.resolve(capture.name() + ".exit.txt"), process.exitValue() + "\n",
                            StandardCharsets.UTF_8);
        assertTrue(!capture.declaresExit() || capture.expectedExit() == process.exitValue(),
                            capture.name() + " exited with " + process.exitValue());
    }

    /**
     * Writes the visible screen and its cell attributes as they are now, and the raw output up to
     * that screen: a second terminal can replay it and must arrive at the same screen.
     */
    private static void writeScreen(PtySession session, Path output, String name) throws IOException {
        var screen = session.screen();
        Files.writeString(output.resolve(name + RAW), session.rawOutput(), StandardCharsets.UTF_8);
        Files.writeString(output.resolve(name + ".txt"), String.join("\n", screen.lines()) + "\n",
                            StandardCharsets.UTF_8);
        Files.writeString(output.resolve(name + ".attrs.txt"), attributes(screen), StandardCharsets.UTF_8);
    }

    /**
     * Waits out the broadcast: until it drew something and the screen settled, or until the grace
     * window passed with nothing drawn (a before-capture of a tree that does not render the event).
     *
     * @param session  the running session
     * @param answered whether the client drew what the broadcast brings
     * @return {@code true} when the screen settled
     * @throws InterruptedException if interrupted
     */
    private static boolean awaitBroadcast(PtySession session, BooleanSupplier answered, boolean consoleCapture,
                        int expectedExit)
                        throws InterruptedException {
        var graceEnd = System.nanoTime() + BROADCAST_GRACE.toNanos();
        while (!answered.getAsBoolean() && System.nanoTime() < graceEnd) {
            LockSupport.parkNanos(POLL.toNanos());
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
        return awaitQuiet(session, false, consoleCapture, expectedExit);
    }

    /** A new line that is no prompt: a title of the window or a prompt drawn again is no notice. */
    private static boolean drewALine(PtySession session, Set<String> before) {
        return session.screen().lines().stream()
                            .anyMatch(line -> !line.isBlank() && !line.startsWith("pm ") && !before.contains(line));
    }

    /** Waits until the mock counts the client's event stream: an event sent before reaches nobody. */
    private static boolean awaitEventStream(MockRuntime runtime) throws IOException, InterruptedException {
        var deadline = System.nanoTime() + READY_TIMEOUT.toNanos();
        while (openStreams(runtime) == 0) {
            if (System.nanoTime() > deadline) {
                return false;
            }
            LockSupport.parkNanos(POLL.toNanos());
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
        return true;
    }

    private static long openStreams(MockRuntime runtime) throws IOException {
        var state = JsonTree.asObject(JsonTree.parse(runtime.client().send(HttpRequest.get("/mock/state")).body()));
        return Objects.requireNonNull(JsonTree.number(state, "streams"), "streams").longValue();
    }

    private static void broadcast(MockRuntime runtime, String body) throws IOException {
        for (var one : body.split(";;")) {
            var entry = one.strip();
            var control = entry.startsWith(CONTROL_ROUTE);
            var path = control ? entry : CONTROL_ROUTE + "broadcast";
            var response = runtime.client().send(HttpRequest.json("POST", path, control ? "{}" : entry));
            assertEquals(200, response.status(), "POST " + path + " refused: " + entry);
        }
    }

    private PtySession start(MockRuntime runtime, Capture capture) throws IOException {
        return PtySession.start(binary.with(capture.command().toArray(String[]::new)), environment(runtime, capture),
                            Path.of("").toAbsolutePath(), capture.columns(), capture.rows());
    }

    /**
     * The variables a line may set: what a capture is there to vary (colour, the kind of terminal,
     * the language of the messages), the marker of a coding agent, which the operator gate
     * refuses, and the switch that keeps the client from opening a browser. Everything else is
     * the harness's: where the client finds its base and state, its search path, and whatever a
     * launcher reads before the client runs. A set may come from outside the tree.
     */
    private static final Set<String> LINE_VARIABLES = Set.of("NO_COLOR", "TERM", "LC_MESSAGES", "CLAUDECODE",
                        "PM_TEST_NO_BROWSER");

    private static Map<String, String> environment(MockRuntime runtime, Capture capture) {
        var environment = new HashMap<String, String>();
        // A PTY test clears the environment: the operator gate refuses a coding agent by design
        // (PM-SEC-3), and the harness is the only thing allowed to run the operator here.
        environment.put(MachinePaths.ENV_BASE, runtime.base().toString());
        environment.put("USER", "operator");
        environment.put("HOSTNAME", "capture-host");
        environment.put("LANG", capture.locale());
        environment.put("TERM", "xterm-256color");
        environment.put("PATH", "/usr/bin:/bin");
        environment.put("XDG_STATE_HOME", runtime.base().resolve("xdg-state").toString());
        environment.putAll(capture.environment());
        return environment;
    }

    /**
     * Waits until the process has written nothing new for the settle window and the screen can be
     * captured. A capture that types keys expects something to answer: a full-screen view enters the
     * alternate screen only after JLine's terminal probe is answered, and a quiet stretch before that
     * is not a drawn view. A line dialogue never enters the alternate screen; it is recognised by the
     * prompt suffix it printed, and the quiet window decides once {@link #MIN_WAIT} has passed. A
     * capture whose verb prints and types nothing is settled by the quiet window alone.
     *
     * @param session     the running session
     * @param expectsView whether the capture types keys and therefore expects an answer
     * @param console     whether the capture drives the line-oriented console, whose prompt is
     *                    itself a settled state
     * @return {@code true} when the screen settled before the deadline
     * @throws InterruptedException if interrupted
     */
    private static boolean awaitQuiet(PtySession session, boolean expectsView, boolean console, int expectedExit)
                        throws InterruptedException {
        var start = System.nanoTime();
        var deadline = start + READY_TIMEOUT.toNanos();
        var lastLength = 0;
        var quietSince = 0L;
        while (System.nanoTime() < deadline) {
            var raw = session.rawOutput();
            var length = raw.length();
            if (length > 0 && length == lastLength) {
                if (quietSince == 0L) {
                    quietSince = System.nanoTime();
                } else if (System.nanoTime() - quietSince >= SETTLE.toNanos()
                                    && (!expectsView || settled(session, raw, start, console, expectedExit))) {
                    return true;
                }
            } else {
                lastLength = length;
                quietSince = 0L;
            }
            LockSupport.parkNanos(POLL.toNanos());
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
        return false;
    }

    /**
     * @param session the running session
     * @param raw     the raw output so far
     * @param start   when the wait started, in {@link System#nanoTime()} terms
     * @return whether what the capture waits for has happened: a line dialogue answered by a prompt
     *         (the shared {@code ›} suffix of {@link StartPrompt#SUFFIX} or a trailing prompt {@code ›},
     *         the secret prompt included) and past {@link #MIN_WAIT}, or
     *         a full-screen view that entered the alternate screen
     */
    private static boolean settled(PtySession session, String raw, long start, boolean console, int expectedExit) {
        if (session.exitCode() != null) {
            // A clean exit may be the settled state a capture of a short verb wants; any other exit
            // is not a settled screen, so the capture fails instead of recording the crash.
            return session.exitCode() == expectedExit;
        }
        var plain = Sgr.strip(raw);
        if (plain.contains(StartPrompt.SUFFIX) || plain.contains(ASCII_SUFFIX)
                            || plain.stripTrailing().endsWith("\u203a")
                            || (console && (plain.contains(CONSOLE_PROMPT) || plain.contains(CONSOLE_PROMPT_ASCII)
                            || plain.contains(BADGED_CONSOLE_PROMPT) || plain.contains(NEEDS_CONSOLE_PROMPT)
                            || plain.contains(LIFECYCLE_CONSOLE_PROMPT)))) {
            return System.nanoTime() - start >= MIN_WAIT.toNanos();
        }
        return session.screen().alternateScreenActive();
    }

    /**
     * Waits until the keys drew something new and the screen settled again: the capture must show
     * the state the keys opened, never the one they replaced. The wait is a condition (new output,
     * then the settle window), never a fixed sleep.
     *
     * @param session the running session
     * @param drawn   the output length before the keys were typed
     * @param exits   how many views had been left before the keys were typed
     * @param typed   the keys that were typed, whose last line the console must have answered
     * @return {@code true} when the screen was redrawn and settled before the deadline
     * @throws InterruptedException if interrupted
     */
    private static boolean awaitRedraw(PtySession session, int drawn, int exits, String typed)
                        throws InterruptedException {
        var start = System.nanoTime();
        var deadline = start + READY_TIMEOUT.toNanos();
        var lastLength = drawn;
        var quietSince = 0L;
        while (System.nanoTime() < deadline) {
            var length = session.rawOutput().length();
            if (length > drawn && length == lastLength) {
                if (quietSince == 0L) {
                    quietSince = System.nanoTime();
                } else if (System.nanoTime() - quietSince >= SETTLE.toNanos() && answered(session, exits, typed)) {
                    return true;
                }
            } else {
                lastLength = length;
                quietSince = 0L;
            }
            LockSupport.parkNanos(POLL.toNanos());
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
        return false;
    }

    /**
     * Tells a quiet screen that still waits for the answer to a typed line from one that shows it.
     * The first verb a console runs can take longer than the settle window before it prints, and
     * until then the screen ends with the echo of the line: the prompt's mark and what was typed.
     * A line sent with Enter is always answered by something below that echo, so such a screen is
     * not the state the keys opened. Keys that leave a full-screen view for a line dialogue are
     * answered by the dialogue's prompt, not by the first line above it.
     *
     * @param session the running session
     * @param exits   how many views had been left before the keys were typed: a line typed in part after
     *                an earlier one stands behind the prompt
     * @param typed   the keys that were typed
     * @return {@code false} while the last line of the screen is the echo of the last typed line, or while
     *         a view was left and no prompt stands at the end of the screen
     */
    private static boolean answered(PtySession session, int exits, String typed) {
        var screen = session.screen();
        var bottom = screen.lines().stream().map(String::stripTrailing)
                            .filter(line -> !line.isEmpty()).reduce((_, line) -> line).orElse("");
        var left = screen.alternation().exits();
        if (session.exitCode() == null && left > 0 && !screen.alternateScreenActive()
                            && (left > exits || typed.endsWith("\n"))) {
            return bottom.endsWith("\u203a") || bottom.endsWith(">");
        }
        if (!typed.endsWith("\n")) {
            return true;
        }
        var lines = typed.split("\n");
        var last = lines.length == 0 ? "" : lines[lines.length - 1].strip();
        if (last.isEmpty()) {
            return true;
        }
        return !bottom.endsWith("\u203a " + last) && !bottom.endsWith("> " + last);
    }

    private static String attributes(AnsiScreen screen) {
        var text = new StringBuilder();
        for (int row = 0; row < screen.cellStyles().size(); row++) {
            text.append("row ").append(row + 1).append(':');
            var styles = screen.cellStyles().get(row);
            int start = 0;
            while (start < styles.size()) {
                var style = styles.get(start).text();
                int end = start;
                while (end + 1 < styles.size() && styles.get(end + 1).text().equals(style)) {
                    end++;
                }
                text.append(' ').append(start).append('-').append(end).append(' ').append(style);
                start = end + 1;
            }
            text.append('\n');
        }
        return text.toString();
    }

    /**
     * @param setName the capture set name
     * @return the captures of the set, in file order
     * @throws IOException if the set cannot be read
     */
    static List<Capture> readSet(String setName) throws IOException {
        var resource = RESOURCE_DIR + "/" + setName + ".txt";
        try (var in = ScreenCaptureIT.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException("Missing capture set " + resource);
            }
            return parseSet(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    /**
     * @param file a capture set outside the class path, as {@code -Dpm.screens.dir} names its directory
     * @return the captures of the set, in file order
     * @throws IOException if the set cannot be read
     */
    static List<Capture> readSetFile(Path file) throws IOException {
        return parseSet(Files.readString(file, StandardCharsets.UTF_8));
    }

    private static List<Capture> parseSet(String text) {
        var captures = new ArrayList<Capture>();
        for (var line : text.split("\n")) {
            var trimmed = line.strip();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                captures.add(parse(trimmed));
            }
        }
        return captures;
    }

    /**
     * @param line one line of a capture set
     * @return the capture it describes
     */
    static Capture parse(String line) {
        var fields = line.split("\\|", -1);
        if (fields.length < 8 || fields.length > 14) {
            throw new IllegalArgumentException(
                                "A capture line names 8 fields and up to 6 optional ones, got " + fields.length + ": " + line);
        }
        // The name becomes the files of the capture: a file name below the output directory, never a path.
        if (!fields[0].strip().matches("[A-Za-z0-9_-][A-Za-z0-9._-]*")) {
            throw new IllegalArgumentException("A capture name holds letters, digits, dot, hyphen and underscore and "
                                + "starts with none of the dots: " + fields[0].strip());
        }
        var size = PIPE.equals(fields[5].strip()) ? new String[]{"0", "0"} : fields[5].strip().split("x");
        if (size.length != 2) {
            throw new IllegalArgumentException("A capture size is COLUMNSxROWS: " + fields[5].strip());
        }
        var command = new ArrayList<String>();
        for (var token : fields[3].strip().split("\\s+")) {
            if (!token.isEmpty()) {
                command.add(token);
            }
        }
        var states = new ArrayList<String>();
        for (var state : fields[2].strip().split(",")) {
            if (!state.isBlank() && !"-".equals(state.strip())) {
                states.add(state.strip());
            }
        }
        var environment = new HashMap<String, String>();
        for (var entry : fields[7].strip().split(",")) {
            var pair = entry.strip();
            if (pair.isEmpty() || "-".equals(pair)) {
                continue;
            }
            var split = pair.indexOf('=');
            if (split <= 0) {
                throw new IllegalArgumentException("A capture environment entry is KEY=VALUE: " + pair);
            }
            var variable = pair.substring(0, split);
            if (!LINE_VARIABLES.contains(variable)) {
                throw new IllegalArgumentException("A capture line cannot set " + variable + ", only one of "
                                    + LINE_VARIABLES.stream().sorted().toList());
            }
            environment.put(variable, pair.substring(split + 1));
        }
        var beforeKeys = fields.length >= 9 ? keys(fields[8].strip()) : "";
        var broadcast = fields.length >= 10 && !"-".equals(fields[9].strip()) ? fields[9].strip() : "";
        var declaresExit = fields.length >= 11 && isInteger(fields[10].strip());
        var expectedExit = declaresExit ? Integer.parseInt(fields[10].strip()) : 0;
        var timingIndex = declaresExit ? 11 : 10;
        var timing = fields.length > timingIndex && !"-".equals(fields[timingIndex].strip())
                            ? fields[timingIndex].strip() : "ordered";
        var afterBroadcast = fields.length > timingIndex + 1 ? keys(fields[timingIndex + 1].strip()) : "";
        var beforeBroadcast = fields.length > timingIndex + 2 ? keys(fields[timingIndex + 2].strip()) : "";
        return new Capture(fields[0].strip(), fields[1].strip(), List.copyOf(states), List.copyOf(command),
                            keys(fields[4].strip()), Integer.parseInt(size[0].strip()),
                            Integer.parseInt(size[1].strip()), fields[6].strip(), Map.copyOf(environment),
                            beforeKeys, broadcast, expectedExit, declaresExit, timing, afterBroadcast, beforeBroadcast);
    }

    /**
     * @param timing the capture's timing field
     * @return the mock's timing for it; {@code -} or blank is {@code ordered}, and a name the
     *         catalogue does not hold is refused rather than silently replaced
     */
    private static MockTiming timingOf(String timing) {
        if (timing.isBlank() || "-".equals(timing)) {
            return MockTiming.ORDERED;
        }
        return MockTiming.fromWire(timing);
    }

    private static boolean isInteger(String text) {
        if (text.isEmpty()) {
            return false;
        }
        var digits = 0;
        for (var index = 0; index < text.length(); index++) {
            var character = text.charAt(index);
            if (Character.isDigit(character)) {
                digits++;
            } else if (!(index == 0 && character == '-')) {
                return false;
            }
        }
        return digits > 0;
    }

    private static String keys(String raw) {
        if (raw.isEmpty() || "-".equals(raw)) {
            return "";
        }
        return raw.replace("\\n", "\n").replace("\\t", "\t").replace("\\e", "\u001b")
                            .replace("\\c", "\u0003").replace("\\d", "\u0004").replace("\\b", "\u007f")
                            .replace("\\s", " ");
    }

    /** The reverse of {@link #keys(String)}, for the record of a walk. */
    private static String escaped(String keys) {
        return keys.replace("\n", "\\n").replace("\t", "\\t").replace("\u001b", "\\e")
                            .replace("\u0003", "\\c").replace("\u0004", "\\d").replace("\u007f", "\\b");
    }
}
