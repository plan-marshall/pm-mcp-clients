/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import io.nayuki.qrcodegen.QrCode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.PmVersion;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.system.CleanupSummary;
import de.planmarshall.api.system.ModelMetric;
import de.planmarshall.api.system.RuntimeMetrics;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.api.system.SystemWindow;
import de.planmarshall.api.system.WorkMetrics;
import de.planmarshall.api.system.WorkerMetric;
import de.planmarshall.api.system.WorkerState;
import de.planmarshall.api.testsupport.BinaryUnderTest;
import de.planmarshall.api.testsupport.CliProcess;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.api.testsupport.StagedDaemon;
import de.planmarshall.api.testsupport.VerificationResults;
import de.planmarshall.operator.transcript.PtySession;
import de.planmarshall.operator.tui.Glyphs;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.fasterxml.jackson.core.JsonFactory;

import picocli.CommandLine;

/**
 * {@code pm-operator} as a real process (the native image when built, else the packaged JAR) against
 * the fake runtime: the start-up time to the first request (PM-TECH-3), the detached on-demand start
 * of {@code runtime start} (gate 8), and a status without a runtime that writes nothing. With
 * {@code -Dpm.it.native.required=true} a missing native image fails the test instead of falling back
 * to the JVM.
 */
@DisplayName("pm-operator as a process")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
class PmOperatorProcessIT {

    private static final Duration WAIT = Duration.ofSeconds(10);
    /** What runtime start prints before the round trip: the start is under way (25-system.adoc). */
    private static final String STARTING = "Starting the runtime \u2026\n";
    private static final int STARTUP_RUNS = 15;
    private static final long BUDGET_MS = 50;

    /** One representative environment marker per coding-agent harness of the Harness Integration Table (PM-SEC-3). */
    private static final List<String> HARNESS_SIGNALS = List.of(
                        "ANTIGRAVITY_AGENT", "CLAUDE_CODE", "OPENCODE_CLIENT", "CODEX_HOME");

    private final BinaryUnderTest binary = BinaryUnderTest.locate("pm-operator", PmOperator.class,
                        MachinePaths.class, CommandLine.class, JsonFactory.class,
                        Terminal.class, LineReader.class,
                        QrCode.class);
    private RuntimeFixture fixture;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private Map<String, String> environment() {
        var environment = new HashMap<>(fixture.environment());
        environment.put("PATH", "/usr/bin:/bin");
        return environment;
    }

    private CliProcess operator(Map<String, String> environment, String... args) throws IOException {
        return CliProcess.start(binary.with(args), environment, fixture.base().getParent());
    }

    @Test
    @DisplayName("sends the first request of status within the start budget (PM-TECH-3)")
    void startupToFirstRequest() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var server = fixture.start((request, response) -> response.json(200, PmOperatorTest.STATUS));
        var samples = new ArrayList<Long>();
        for (var run = 0; run < STARTUP_RUNS; run++) {
            try (var process = operator(environment(), "status")) {
                var request = server.awaitRequest(WAIT);
                assertNotNull(request, "no request; stderr: " + process.stderr());
                samples.add((request.receivedNanos() - process.startNanos()) / 1000);
                assertEquals(0, process.awaitExit(WAIT));
            }
        }
        samples.sort(null);
        var median = samples.get(samples.size() / 2);
        var pass = median <= BUDGET_MS * 1000;
        var values = new LinkedHashMap<String, Object>();
        values.put("mode", binary.mode());
        values.put("runs", (long) samples.size());
        values.put("min_ms", samples.getFirst() / 1000.0);
        values.put("median_ms", median / 1000.0);
        values.put("max_ms", samples.getLast() / 1000.0);
        values.put("budget_ms", BUDGET_MS);
        VerificationResults.write("pm-tech-3-operator-first-request-" + binary.mode(), values, pass);
        if (binary.nativeImage()) {
            assertTrue(pass, "median start-up to first request " + median / 1000.0 + " ms");
        }
    }

    @Test
    @DisplayName("status without a runtime starts nothing and writes nothing")
    void statusWithoutRuntime() throws Exception {
        try (var process = operator(environment(), "status")) {
            assertEquals(0, process.awaitExit(WAIT));
            assertEquals("runtime   not running\nThe runtime is not running. pm-operator runtime start starts it.\n",
                                new String(process.stdout(), StandardCharsets.UTF_8));
            assertTrue(Files.notExists(fixture.base()), "status created nothing below PM_MCP_BASE");
        }
    }

    /**
     * A status query that brought up the runtime or wrote a file would turn a read into a change of
     * state and break the single writer (PM-ARCH-7).
     */
    @ParameterizedTest
    @ValueSource(strings = {"status", "system", "drain", "client status"})
    @DisplayName("without a runtime a runtime-free verb leaves the machine's tree as it was")
    void runtimeFreeVerbLeavesTheTree(String verb) throws Exception {
        recordDeadRuntime();
        var before = tree();

        try (var process = operator(environment(), verb.split(" "))) {
            assertEquals(0, process.awaitExit(WAIT), "stderr: " + process.stderr());
            assertEquals(before, tree(), "stderr: " + process.stderr());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"runtime stop", "runtime stop --withdraw"})
    @DisplayName("without a runtime an act that needs none leaves the machine's tree as it was, on a terminal")
    void runtimeStopLeavesTheTree(String verb) throws Exception {
        recordDeadRuntime();
        var before = tree();
        var environment = environment();
        environment.put("TERM", "xterm-256color");

        try (var session = PtySession.start(binary.with(verb.split(" ")), environment, fixture.base().getParent(),
                                 80, 24)) {
            assertTrue(session.awaitExit(WAIT), session.rawOutput());
            assertEquals(0, session.exitCode(), session.rawOutput());
            assertEquals(before, tree(), session.rawOutput());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"dumb", "xterm-256color"})
    @DisplayName("a typed token reaches the runtime and never the terminal, whichever terminal it is")
    void typedTokenNeverStandsOnTheTerminal(String term) throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var token = Generators.letterStrings(12, 24).next();
        var stored = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            if (!"/api/v1/credentials/github".equals(request.target())) {
                response.send(404, null, "");
            } else if ("PUT".equals(request.method())) {
                stored.add(request.bodyText());
                response.json(200, "{}");
            } else {
                response.json(200, "{\"status\":\"present\",\"store\":\"file\"}");
            }
        });
        var environment = environment();
        environment.put("TERM", term);

        try (var session = PtySession.start(binary.with("credentials", "rotate", "github", "--project", "pm", "--yes"),
                                 environment, fixture.base().getParent(), 80, 24)) {
            assertTrue(session.awaitText("not shown while you type", WAIT), session.rawOutput());
            session.send(token + "\n");
            assertTrue(session.awaitExit(WAIT), "the verb does not end");

            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput().replace(token, "<token>")),
                                () -> assertEquals(1, stored.size()),
                                () -> assertTrue(stored.getFirst().contains(token), "the typed token is the one that is stored"),
                                () -> assertFalse(session.rawOutput().contains(token), "the token stands on the terminal"));
        }
    }

    /** Leaves the record of a runtime that is gone, so that the machine root exists. */
    private void recordDeadRuntime() throws IOException {
        var runtimeRecord = fixture.paths().runtimeRecord();
        Files.createDirectories(runtimeRecord.getParent());
        Files.writeString(runtimeRecord, "{\"pid\":" + (Integer.MAX_VALUE - 1) + "}");
    }

    @Test
    @DisplayName("the tree the runtime-free verbs are compared by shows a new file, new contents and a new mode")
    void treeShowsEveryChange() throws Exception {
        var file = fixture.base().resolve(Generators.letterStrings(4, 8).next());
        Files.createDirectories(fixture.base());
        var empty = tree();
        Files.writeString(file, "a");
        var created = tree();
        Files.writeString(file, "b");
        var changed = tree();
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("r--------"));

        assertEquals(4, Set.of(empty, created, changed, tree()).size());
    }

    /** @return every path below the machine base with its mode and, for a file, its contents */
    private Map<String, String> tree() throws IOException {
        var entries = new TreeMap<String, String>();
        try (var paths = Files.walk(fixture.base())) {
            for (var path : paths.toList()) {
                var contents = Files.isRegularFile(path) ? HexFormat.of().formatHex(Files.readAllBytes(path)) : "";
                entries.put(fixture.base().relativize(path).toString(),
                                    PosixFilePermissions.toString(Files.getPosixFilePermissions(path)) + " " + contents);
            }
        }
        return entries;
    }

    @Test
    @DisplayName("--version prints the release version and writes nothing")
    void versionIsRuntimeFree() throws Exception {
        try (var process = operator(environment(), "--version")) {
            assertEquals(0, process.awaitExit(WAIT));
            assertEquals("pm-operator " + PmVersion.current(), new String(process.stdout(), StandardCharsets.UTF_8).strip());
            assertTrue(Files.notExists(fixture.base()), "--version created nothing below PM_MCP_BASE");
        }
    }

    @Test
    @DisplayName("--help prints usage and writes nothing")
    void helpIsRuntimeFree() throws Exception {
        try (var process = operator(environment(), "--help")) {
            assertEquals(0, process.awaitExit(WAIT));
            assertTrue(new String(process.stdout(), StandardCharsets.UTF_8).contains("Usage: pm-operator"),
                                "help prints the usage; stdout: " + new String(process.stdout(), StandardCharsets.UTF_8));
            assertTrue(Files.notExists(fixture.base()), "--help created nothing below PM_MCP_BASE");
        }
    }

    @Test
    @DisplayName("refuses a coding-agent harness signal of every harness with exit code 4 (PM-SEC-3)")
    void refusesCodingAgentHarnessSignals() throws Exception {
        // one representative marker per harness; the exhaustive marker set is the unit-level OperatorGateTest
        for (var signal : HARNESS_SIGNALS) {
            assertHarnessRefusal(signal, "runtime", "stop");
            assertHarnessRefusal(signal, "plan", "pause", "fix-relay");
            assertHarnessRefusal(signal, "enrol-harness", "claude");
            assertHarnessRefusal(signal, "cleanup");
        }
    }

    @Test
    @DisplayName("inspection verbs run without an interactive terminal (PM-SEC-3)")
    void inspectionVerbsRunWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.json(200, "{}"));
        for (var verb : List.of("config", "questions")) {
            try (var process = operator(environment(), verb)) {
                assertEquals(0, process.awaitExit(WAIT), verb + " stderr: " + process.stderr());
                assertNotEquals(0, process.stdout().length, verb + " printed nothing");
                assertFalse(process.stderr().contains(
                                                        MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                    verb + " stderr: " + process.stderr());
            }
        }
    }

    private static String agentRefusal(String marker) {
        return MessageCatalogue.format("en", "operator.gate.agent.cause",
                            Map.of(OperatorGate.MARKER_PARAM, marker));
    }

    private void assertHarnessRefusal(String signal, String... verb) throws Exception {
        var environment = environment();
        environment.put(signal, "1");
        try (var process = operator(environment, verb)) {
            var invocation = signal + " " + List.of(verb);
            assertEquals(4, process.awaitExit(WAIT), invocation);
            assertTrue(process.stderr().contains(agentRefusal(signal)), invocation + " stderr: " + process.stderr());
            assertEquals(0, process.stdout().length, invocation + " wrote nothing to stdout");
        }
    }

    /** A start that reported {@code running} before the round trip would name a runtime nobody can reach (PM-ARCH-7). */
    @Test
    @DisplayName("runtime start starts pm-mcpd detached and reports it only after the round trip (gate 8)")
    void detachedStart() throws Exception {
        var staged = StagedDaemon.stage(fixture.base().getParent());
        var environment = environment();
        environment.putAll(staged.environment());
        // The line names the moment the status carries in the zone of the process: a fixed one here.
        environment.put("TZ", "UTC");
        try (var process = operator(environment, "runtime", "start")) {
            var started = staged.awaitStart(WAIT);
            assertNotNull(started, "pm-mcpd was not started; stderr: " + process.stderr());
            // The round trip stays in flight: while the daemon start is pending, stdout holds the line
            // that says the start is under way and nothing else (25-system.adoc, runtime start).
            await().dontCatchUncaughtExceptions().during(Duration.ofMillis(100)).atMost(Duration.ofSeconds(1))
                                .until(() -> STARTING.equals(new String(process.stdout(), StandardCharsets.UTF_8)));
            assertEquals(STARTING, new String(process.stdout(), StandardCharsets.UTF_8),
                                "running is reported only after the round trip");
            fixture.start((request, response) -> response.json(200, PmOperatorTest.STATUS));

            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            try {
                assertEquals(STARTING + "\u2713 Runtime pm-mcpd 0.1 running since 5 Oct, 10:00.\n",
                                    new String(process.stdout(), StandardCharsets.UTF_8));
                assertEquals(started[0], started[1], "pm-mcpd leads its own process group (setsid)");
                assertNotEquals(ProcessHandle.current().pid(), started[1]);
                assertTrue(staged.alive(), "pm-mcpd outlives pm-operator");
                assertEquals("rwx------", PosixFilePermissions
                                    .toString(Files.getPosixFilePermissions(fixture.paths().locksDir())));
                var values = new LinkedHashMap<String, Object>();
                values.put("mode", binary.mode());
                values.put("daemon_pid", started[0]);
                values.put("daemon_pgid", started[1]);
                values.put("survived_client_exit", staged.alive());
                VerificationResults.write("gate8-detached-start-pm-operator-" + binary.mode(), values, true);
            } finally {
                staged.kill();
            }
        }
    }

    /** The runtime dies between its start and its first answer, beside the traces of an earlier one (PM-ARCH-7). */
    @Test
    @DisplayName("runtime start reports no running runtime when pm-mcpd is killed during its start")
    void killedDuringStart() throws Exception {
        var staged = StagedDaemon.stage(fixture.base().getParent());
        var environment = environment();
        environment.putAll(staged.environment());
        try (var process = operator(environment, "runtime", "start")) {
            assertNotNull(staged.awaitStart(WAIT), "pm-mcpd was not started; stderr: " + process.stderr());

            staged.kill();

            var code = process.awaitExit(WAIT);
            assertAll(
                                () -> assertEquals(PmOperator.EXIT_FAILURE, code, process.stderr()),
                                // The start was under way and no runtime is reported as running.
                                () -> assertEquals(STARTING, new String(process.stdout(), StandardCharsets.UTF_8)),
                                () -> assertFalse(process.stderr().isBlank(), "the failed start says nothing"));
        }
    }

    @Test
    @DisplayName("status against runtime reports hierarchical project overview (UC-PLN-4)")
    void statusWithProjectsOverview() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            var target = request.target();
            if ("/api/v1/status".equals(target)) {
                response.json(200, PmOperatorTest.STATUS);
            } else if ("/api/v1/projects".equals(target)) {
                response.json(200, "{\"projects\":[{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\",\"plans_count\":1,\"epics_count\":0,\"needs_operator_count\":1}]}");
            } else if ("/api/v1/projects/pm-mcp-clients".equals(target)) {
                response.json(200, "{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\",\"plans\":[{\"plan_id\":\"pln-console-history\",\"title\":\"Console history of answers\",\"current_phase\":\"refine\",\"phase_state\":\"waiting_for_you\",\"needs_operator_count\":1,\"needs_operator_kind\":\"decision\"}],\"epics\":[],\"alongside_landings\":[]}");
            } else {
                response.json(404, "{\"error\":\"not_found\"}");
            }
        });

        try (var process = operator(environment(), "status")) {
            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            var stdout = new String(process.stdout(), StandardCharsets.UTF_8);
            assertTrue(stdout.contains("Runtime pm-mcpd"), "expected runtime status header; got: " + stdout);
            assertTrue(stdout.contains("pm-mcp-clients"), "expected project in overview; got: " + stdout);
            assertTrue(stdout.contains("Console history of answers"), "expected plan in overview; got: " + stdout);
            assertTrue(stdout.contains("! decision"), "expected attention reason in overview; got: " + stdout);
            assertTrue(stdout.contains("waiting for you"), "expected localized state in overview; got: " + stdout);
        }
    }

    @Test
    @DisplayName("plans against runtime reports hierarchical overview in non-interactive environment (UC-PLN-4)")
    void plansWithProjectsOverview() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            var target = request.target();
            if ("/api/v1/status".equals(target)) {
                response.json(200, PmOperatorTest.STATUS);
            } else if ("/api/v1/projects".equals(target)) {
                response.json(200, "{\"projects\":[{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\",\"plans_count\":1,\"epics_count\":0,\"needs_operator_count\":1}]}");
            } else if ("/api/v1/projects/pm-mcp-clients".equals(target)) {
                response.json(200, "{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\",\"plans\":[{\"plan_id\":\"pln-console-history\",\"title\":\"Console history of answers\",\"current_phase\":\"refine\",\"phase_state\":\"waiting_for_you\",\"needs_operator_count\":1,\"needs_operator_kind\":\"decision\"}],\"epics\":[],\"alongside_landings\":[]}");
            } else {
                response.json(404, "{\"error\":\"not_found\"}");
            }
        });

        try (var process = operator(environment(), "plans")) {
            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            var stdout = new String(process.stdout(), StandardCharsets.UTF_8);
            assertTrue(stdout.contains("Runtime pm-mcpd"), "expected runtime status header; got: " + stdout);
            assertTrue(stdout.contains("pm-mcp-clients"), "expected project in overview; got: " + stdout);
            assertTrue(stdout.contains("Console history of answers"), "expected plan in overview; got: " + stdout);
        }
    }

    @Test
    @DisplayName("a refused plans --json prints nothing on stdout and the error document on stderr (PLAN-48 D1, D2)")
    void plansJsonRefusalSplitStreams() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(404, null,
                            "{\"error\":\"project_not_enrolled\",\"message\":\"no project\"}"));

        try (var process = operator(environment(), "plans", "--json")) {
            assertEquals(1, process.awaitExit(WAIT), process.stderr());
            assertEquals(0, process.stdout().length, "no partial document reaches stdout: " + process.stdout());
            var error = JsonTree.asObject(JsonTree.parse(process.stderr().strip()));
            assertNotNull(error, "the refusal is one document on stderr: " + process.stderr());
            assertEquals("project_not_enrolled", JsonTree.string(error, "error"),
                                "the error document names the runtime's code: " + process.stderr());
            assertFalse(process.stderr().startsWith(Glyphs.CROSS),
                                "no human refusal line shares the stream: " + process.stderr());
        }
    }

    @Test
    @DisplayName("reports prints without an interactive terminal, and reports read refuses before it reads the list (PM-SEC-3)")
    void reportsPrintsWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var server = fixture.start((request, response) -> response.json(200,
                            "{\"items\":[],\"unread_count\":0,\"has_older\":false,\"older_count\":0}"));
        try (var process = operator(environment(), "reports")) {
            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            assertNotEquals(0, process.stdout().length, "reports printed nothing");
        }
        var afterList = server.requests().size();

        try (var process = operator(environment(), "reports", "read", "--all")) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }
        // The act reads the list first only after the gate lets it through; here the gate refuses, so
        // the packaged binary must not add a request of its own.
        assertEquals(afterList, server.requests().size(),
                            "the refused act must not read the list: " + server.requests());
    }

    private SystemSnapshot sampleSnapshot() {
        var runtimeMetrics = new RuntimeMetrics(
                            "0.9.1",
                            "2026-10-02 (a1b2c3d)",
                            "today 08:14",
                            22320L,
                            432013312L,
                            1073741824L,
                            713031680L,
                            4.0,
                            2469606195L,
                            40802189312L,
                            "13:40",
                            true,
                            "127.0.0.1:7420",
                            "192.168.1.20:7421",
                            2,
                            0,
                            null,
                            "0.10.0",
                            "2026-10-16",
                            "today 08:14",
                            "/api/v1/system/release-notes?version=0.10.0",
                            true,
                            null, List.of()
        );
        var workMetrics = new WorkMetrics(
                            Map.of("running", 3, "waiting_for_you", 1),
                            Map.of("running", 1),
                            4,
                            6,
                            3,
                            List.of()
        );
        var workers = List.of(
                            new WorkerMetric("planner", "claude", "opus-4.5", WorkerState.BUSY, "fix-relay"),
                            new WorkerMetric("implementer", "codex", "gpt-5", WorkerState.IDLE, null)
        );
        var jobs = Map.<String, Object>of(
                            "build", Map.of("slots_used", 1, "slots_total", 2, "queued", 1),
                            "locks_held", 3
        );
        var models = List.of(
                            new ModelMetric("claude:opus-4.5", "planner", 42, 2020000L, 1900000L, 120000L, 0, 1, false, 0)
        );
        var cleanup = new CleanupSummary(
                            12, 2, 40, 5, 1, 1932735283L, 4, "today 03:00", "tomorrow 03:00"
        );
        return new SystemSnapshot(runtimeMetrics, workMetrics, workers, jobs, models, cleanup, SystemWindow.HOUR, null);
    }

    @Test
    @DisplayName("system against runtime reports 6-part dashboard (UC-SYS-1)")
    void systemAgainstRuntime() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var snapshotJson = sampleSnapshot().toJson();
        fixture.start((request, response) -> {
            if (request.target().startsWith("/api/v1/system")) {
                response.json(200, snapshotJson);
            } else {
                response.json(404, "{\"error\":\"not_found\"}");
            }
        });

        try (var process = operator(environment(), "system")) {
            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            var stdout = new String(process.stdout(), StandardCharsets.UTF_8);
            var plain = stdout.replaceAll("\u001b\\[[0-9;]*m", "");
            assertTrue(plain.startsWith("System"), "expected plain header without a TTY; got: " + stdout);
            assertFalse(stdout.contains("\u001b["), "expected no SGR without a TTY; got: " + stdout);
            assertTrue(plain.contains("Runtime   pm-mcpd 0.9.1"), "expected runtime; got: " + stdout);
            assertTrue(plain.contains("Work      plans"), "expected work; got: " + stdout);
            assertTrue(plain.contains("Workers   2 · 1 busy · 1 idle"), "expected workers; got: " + stdout);
            assertTrue(plain.contains("Jobs      locks"), "expected jobs; got: " + stdout);
            assertTrue(plain.contains("Models"), "expected models; got: " + stdout);
            assertTrue(plain.contains("Cleanup   due:"), "expected cleanup; got: " + stdout);
        }
    }

    @Test
    @DisplayName("system with --json outputs valid snapshot json")
    void systemWithJson() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var snapshotJson = sampleSnapshot().toJson();
        fixture.start((request, response) -> {
            if (request.target().startsWith("/api/v1/system")) {
                response.json(200, snapshotJson);
            } else {
                response.json(404, "{\"error\":\"not_found\"}");
            }
        });

        try (var process = operator(environment(), "system", "--json")) {
            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            var stdout = new String(process.stdout(), StandardCharsets.UTF_8).trim();
            assertTrue(stdout.startsWith("{"), "expected json object; got: " + stdout);
            assertTrue(stdout.contains("\"runtime\""), "expected runtime key in json; got: " + stdout);
            assertTrue(stdout.contains("0.9.1"), "expected version in json; got: " + stdout);
        }
    }

    @Test
    @DisplayName("cleanup refuses execution without an interactive terminal (PM-SEC-3)")
    void cleanupRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        try (var process = operator(environment(), "cleanup")) {
            assertEquals(4, process.awaitExit(WAIT));
            assertTrue(process.stderr()
                                                    .contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + process.stderr());
            assertEquals(0, process.stdout().length, "the verb wrote nothing to stdout");
        }
    }

    @Test
    @DisplayName("projects prints without an interactive terminal (PM-SEC-3)")
    void projectsPrintsWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.json(200, "{}"));
        try (var process = operator(environment(), "projects", "--list")) {
            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            assertNotEquals(0, process.stdout().length, "projects printed nothing");
        }
    }

    @Test
    @DisplayName("project release refuses execution without an interactive terminal (PM-SEC-3)")
    void projectReleaseRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var project = "project-" + Generators.integers(100, 999).next();
        var reason = "reason-" + Generators.integers(100, 999).next();
        try (var process = operator(environment(), "project", "release", project, "--reason", reason, "--yes")) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }
    }

    @Test
    @DisplayName("plan prints without an interactive terminal; plan pause still refuses (PM-SEC-3)")
    void planPrintsWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.json(200, "{}"));
        try (var process = operator(environment(), "plan", "fix-relay", "--print")) {
            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            assertNotEquals(0, process.stdout().length, "plan printed nothing");
        }

        try (var process = operator(environment(), "plan", "pause", "fix-relay")) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }
    }

    @Test
    @DisplayName("epic prints without an interactive terminal (PM-SEC-3)")
    void epicPrintsWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var project = "project-" + Generators.integers(100, 999).next();
        fixture.start((request, response) -> response.json(200, """
                            {"epic_id":"relay-hardening","project_id":"%s","state":"running"}""".formatted(project)));
        try (var process = operator(environment(), "epic", "relay-hardening")) {
            assertEquals(0, process.awaitExit(WAIT), process.stderr());
            assertNotEquals(0, process.stdout().length, "epic printed nothing");
        }
    }

    @Test
    @DisplayName("epic decompose refuses execution without an interactive terminal (PM-SEC-3)")
    void epicDecomposeRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var planId = "relay-auth-v" + Generators.integers(2, 99).next();
        var instruction = "instruction-" + Generators.integers(100, 999).next();
        try (var process = operator(environment(), "epic", "decompose", "relay-hardening")) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }

        try (var process = operator(environment(), "epic", "review", "relay-hardening", "--agree")) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }

        try (var process = operator(environment(), "epic", "instruct", "relay-hardening", "--plan", planId,
                                 "--instruction", instruction)) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }
    }

    /**
     * Runs an act verb in a process without an interactive terminal and asserts the operator gate's
     * refusal: exit code 4 and the refusal on standard error.
     *
     * @param args the act verb with its arguments
     * @throws Exception if the process cannot be run
     */
    private void assertRefusedWithoutTerminal(String... args) throws Exception {
        try (var process = operator(environment(), args)) {
            assertEquals(4, process.awaitExit(WAIT), String.join(" ", args));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }
    }

    @Test
    @DisplayName("config <aspect> refuses execution without an interactive terminal (PM-SEC-3)")
    void configAspectRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);

        assertRefusedWithoutTerminal("config", "language", "--interface", "de");
    }

    @Test
    @DisplayName("plan add and epic add refuse execution without an interactive terminal (PM-SEC-3)")
    void startingRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);

        assertRefusedWithoutTerminal("plan", "add", "--project", "pm-mcp-clients", "--description", "x");
        assertRefusedWithoutTerminal("epic", "add", "--project", "pm-mcp-clients", "--description", "x");
    }

    @Test
    @DisplayName("lesson check runs without an interactive terminal; plan add --lesson still refuses (PM-SEC-3)")
    void lessonCheckRunsWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.target());
            response.json(200, "{}");
        });
        try (var process = operator(environment(), "lesson", "check", "les-0007", "--project", "pm-mcp-clients")) {
            assertNotEquals(4, process.awaitExit(WAIT), process.stderr());
            assertFalse(process.stderr()
                                                    .contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + process.stderr());
            assertFalse(requests.isEmpty(), "the check never reached the runtime");
        }

        assertRefusedWithoutTerminal("plan", "add", "--project", "pm-mcp-clients", "--lesson", "les-0007");
    }

    @Test
    @DisplayName("plan add --pull-request and --local-changes refuse execution without an interactive terminal (PM-SEC-3)")
    void gitSourcesRefuseWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);

        assertRefusedWithoutTerminal("plan", "add", "--project", "pm-mcp-clients", "--pull-request", "4711");
        assertRefusedWithoutTerminal("plan", "add", "--project", "pm-mcp-clients", "--local-changes");
    }

    @Test
    @DisplayName("project add refuses execution without an interactive terminal (PM-SEC-3)")
    void projectAddRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);

        assertRefusedWithoutTerminal("project", "add", ".", "--pilot");
    }

    @Test
    @DisplayName("project unenrol refuses execution without an interactive terminal (PM-SEC-3)")
    void projectUnenrolRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);

        assertRefusedWithoutTerminal("project", "unenrol", "pm-mcp-clients", "--yes");
    }

    @Test
    @DisplayName("a folded verb is an unknown verb of the packaged binary (exit 2)")
    void foldedVerbIsUnknown() throws Exception {
        for (var verb : List.of("start", "onboard", "abort", "unenrol", "enrol", "settings", "git-source")) {
            try (var process = operator(environment(), verb)) {
                assertEquals(2, process.awaitExit(WAIT), verb + " stderr: " + process.stderr());
            }
        }
    }

    @Test
    @DisplayName("accept-edit refuses execution without an interactive terminal (PM-SEC-3)")
    void acceptEditRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        try (var process = operator(environment(), "accept-edit", "enrolment", "pm-mcp-clients")) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }
    }

    @Test
    @DisplayName("enrol-harness refuses execution without an interactive terminal (PM-SEC-3)")
    void enrolHarnessRefusesWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        try (var process = operator(environment(), "enrol-harness", "claude", "--yes")) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
            assertEquals(0, process.stdout().length, "the verb wrote nothing to stdout");
        }
    }

    @Test
    @DisplayName("roles list and show run without an interactive terminal; roles qualify still refuses (PM-SEC-3)")
    void rolesListAndShowRunWithoutTerminal() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var requests = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.target());
            response.json(200, "{}");
        });
        for (var verb : List.of(
                            List.of("roles", "list"),
                            List.of("roles", "show", "implementer"))) {
            requests.clear();
            var args = verb.toArray(String[]::new);
            try (var process = operator(environment(), args)) {
                assertNotEquals(4, process.awaitExit(WAIT), verb.toString());
                assertFalse(process.stderr()
                                                        .contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                    verb + " stderr: " + process.stderr());
                assertTrue(requests.stream().anyMatch(target -> target.startsWith("/api/v1/roles")),
                                    verb + " never reached the runtime: " + requests);
            }
        }

        try (var process = operator(environment(), "roles", "qualify", "implementer", "--yes")) {
            assertEquals(4, process.awaitExit(WAIT));
            var stderr = process.stderr();
            assertTrue(stderr.contains(MessageCatalogue.format("en", "operator.gate.terminal.cause", Map.of())),
                                "stderr: " + stderr);
        }
    }
}
