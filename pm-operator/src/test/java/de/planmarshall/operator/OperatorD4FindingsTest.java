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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.system.CleanupDurations;
import de.planmarshall.api.system.CleanupItemEntry;
import de.planmarshall.api.system.CleanupJob;
import de.planmarshall.api.system.CleanupJobState;
import de.planmarshall.api.system.CleanupProjectItem;
import de.planmarshall.api.system.CleanupSummary;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("D4 findings: cleanup, runtime and the rest")
class OperatorD4FindingsTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final CopyOnWriteArrayList<String> requests = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<String> bodies = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int execute(String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private int executeWithInput(String input, String... args) throws IOException {
        var terminal = new DumbTerminal(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                            new ByteArrayOutputStream());
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            new OperatorContext.Seams(() -> terminal, null, null));
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @Test
    @DisplayName("project release --yes without --reason at a console asks for the reason (TE-207)")
    void releaseYesAsksReason() throws Exception {
        var reason = "maintenance window";
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && "/api/v1/projects/old-app".equals(request.target())) {
                response.json(200, "{\"project_id\":\"old-app\",\"display_name\":\"old-app\"}");
            } else if ("/api/v1/projects/old-app/release".equals(request.target())) {
                bodies.add(request.bodyText());
                response.json(200, "{\"status\":\"released\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithInput(reason + "\n", "project", "release", "old-app", "--yes");

        assertAll(
                            () -> assertEquals(0, code, out + err.toString()),
                            () -> assertEquals(1, bodies.size(), requests.toString()),
                            () -> assertTrue(bodies.getFirst().contains(reason), bodies.getFirst()));
    }

    @Test
    @DisplayName("runtime stop names what is left and the way out (TE-208)")
    void stopNamesLeftAndWayOut() throws Exception {
        fixture.start((request, response) -> {
            if ("POST".equals(request.method()) && request.target().contains("/runtime/stop")) {
                response.json(202, "{}");
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\",\"state\":\"draining\",\"drain_remaining_count\":2,"
                                    + "\"drain_remaining_items\":[\"execute task of fix-relay\",\"build of fix-relay\"],"
                                    + "\"drain_withdrawable\":true}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("runtime", "stop", "--when-done");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("Stopping when what runs is done"), text),
                            () -> assertTrue(text.contains("2 left"), text),
                            () -> assertTrue(text.contains("fix-relay"), text),
                            () -> assertTrue(text.contains("runtime stop --now"), text),
                            () -> assertTrue(text.contains("runtime stop --withdraw"), text),
                            () -> assertFalse(text.contains("runtime   draining"), text),
                            () -> assertFalse(text.contains("runtime   stopping"), text));
    }

    @Test
    @DisplayName("runtime restart and upgrade print their progress line, not a bare status word (TE-208)")
    void restartAndUpgradePrintProgress() throws Exception {
        fixture.start((request, response) -> {
            if ("POST".equals(request.method()) && request.target().contains("/runtime/stop")) {
                response.json(202, "{}");
            } else if ("POST".equals(request.method()) && request.target().contains("/runtime/upgrade")) {
                response.json(202, "{}");
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\",\"state\":\"stopping\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int restart = execute("runtime", "restart", "--when-done");
        var restartText = TestText.plain(out.toString());
        out.getBuffer().setLength(0);
        int upgrade = execute("runtime", "upgrade", "--when-done", "--no-input");
        var upgradeText = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, restart, restartText + err.toString()),
                            () -> assertTrue(restartText.contains("Restarting"), restartText),
                            () -> assertTrue(restartText.contains("runtime restart --now"), restartText),
                            () -> assertFalse(restartText.contains("runtime   restarting"), restartText),
                            () -> assertEquals(0, upgrade, upgradeText + err.toString()),
                            () -> assertTrue(upgradeText.contains("Upgrad"), upgradeText),
                            () -> assertTrue(upgradeText.contains("runtime upgrade --now"), upgradeText),
                            () -> assertFalse(upgradeText.contains("runtime   upgrading"), upgradeText));
    }

    @Test
    @DisplayName("runtime restart under LANG=C prints the mapped progress glyph, never ?")
    void restartUnderAsciiPrintsMappedGlyph() throws Exception {
        fixture.start((request, response) -> {
            if ("POST".equals(request.method()) && request.target().contains("/runtime/stop")) {
                response.json(202, "{}");
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\",\"state\":\"stopping\"}");
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.remove("LC_ALL");
        environment.remove("LC_CTYPE");
        environment.put("LANG", "C");
        var context = new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment), null, null);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                            "runtime", "restart", "--when-done");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("~ Restarting"), text),
                            () -> assertFalse(text.contains("?"), text));
    }

    @Test
    @DisplayName("the upgrade progress title sanitizes the version before painting (TE-208)")
    void upgradeProgressTitleSanitizesVersion() throws Exception {
        fixture.start((request, response) -> {
            if ("POST".equals(request.method()) && request.target().contains("/runtime/upgrade")) {
                response.json(202, "{}");
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\",\"state\":\"upgrading\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("runtime", "upgrade", "0.10.0\u001b[31m", "--when-done", "--no-input");
        var raw = out.toString();

        assertAll(
                            () -> assertEquals(0, code, raw + err.toString()),
                            () -> assertTrue(raw.contains("0.10.0"), raw),
                            () -> assertFalse(raw.contains("\u001b[31m"), raw));
    }

    @Test
    @DisplayName("sweep lists what the next pass removes and --apply reports what it removed (TE-210)")
    void sweepListsAndApplies() throws Exception {
        var candidates = "{\"next_check_at\":\"tomorrow 03:00\",\"items\":["
                            + "{\"step\":\"temp\",\"count\":37,\"bytes\":54525952},"
                            + "{\"step\":\"workers\",\"count\":2,\"bytes\":146800640},"
                            + "{\"step\":\"rows\",\"count\":48,\"bytes\":0}]}";
        fixture.start((request, response) -> {
            if ("GET".equals(request.method()) && "/api/v1/operator/sweep".equals(request.target())) {
                response.json(200, candidates);
            } else if ("POST".equals(request.method()) && "/api/v1/operator/sweep".equals(request.target())) {
                response.json(200, "{\"items\":[{\"step\":\"temp\",\"count\":37,\"bytes\":54525952},"
                                    + "{\"step\":\"workers\",\"count\":2,\"bytes\":146800640},"
                                    + "{\"step\":\"rows\",\"count\":48,\"bytes\":0}],\"freed_bytes\":201326592}");
            } else {
                response.send(404, null, "");
            }
        });

        int list = execute("sweep");
        var listText = TestText.plain(out.toString());
        out.getBuffer().setLength(0);
        int apply = execute("sweep", "--apply");
        var applyText = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, list, listText + err.toString()),
                            () -> assertTrue(listText.contains("The next automatic pass (tomorrow 03:00) would remove:"),
                                                listText),
                            // The step and the count are columns as wide as their longest cell (CR2-044).
                            () -> assertTrue(listText.contains("  temporary files                   37 · 52 MB"), listText),
                            () -> assertTrue(listText.contains("  worker directories of ended jobs   2 · 140 MB"), listText),
                            () -> assertTrue(listText.contains("  old rows of the workspace         48"), listText),
                            () -> assertTrue(listText.contains("pm-operator sweep --apply"), listText),
                            () -> assertEquals(0, apply, applyText + err.toString()),
                            () -> assertTrue(applyText.contains("Removed"), applyText),
                            () -> assertTrue(applyText.contains("192 MB freed"), applyText));
    }

    @Test
    @DisplayName("sweep reports a runtime answer without candidates as unavailable (TE-210)")
    void sweepUnavailableCandidates() throws Exception {
        fixture.start((request, response) -> {
            if ("GET".equals(request.method()) && "/api/v1/operator/sweep".equals(request.target())) {
                response.json(200, "{}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("sweep");
        var text = TestText.plain(err.toString());

        assertAll(
                            () -> assertEquals(1, code, text + out.toString()),
                            () -> assertTrue(text.contains("did not report the sweep's candidates"), text),
                            () -> assertEquals("", out.toString()));
    }

    @Test
    @DisplayName("sweep --apply reports an accepted pass without a completed result (TE-210)")
    void sweepApplyAcceptedWithoutResult() throws Exception {
        fixture.start((request, response) -> {
            if ("POST".equals(request.method()) && "/api/v1/operator/sweep".equals(request.target())) {
                response.json(202, "{}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("sweep", "--apply");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("accepted the sweep without a completed result"), text));
    }

    @Test
    @DisplayName("sweep passes the project and machine scope to the preview and apply reads (TE-210)")
    void sweepPassesScope() throws Exception {
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("/api/v1/operator/sweep?project=old-app&machine=true".equals(request.target())) {
                if ("GET".equals(request.method())) {
                    response.json(200, "{\"next_check_at\":\"tomorrow 03:00\",\"items\":[]}");
                } else if ("POST".equals(request.method())) {
                    response.json(200, "{\"items\":[],\"freed_bytes\":0}");
                } else {
                    response.send(404, null, "");
                }
            } else {
                response.send(404, null, "");
            }
        });

        int list = execute("sweep", "old-app", "--machine");
        var listText = TestText.plain(out.toString());
        out.getBuffer().setLength(0);
        int apply = execute("sweep", "old-app", "--machine", "--apply");

        assertAll(
                            () -> assertEquals(0, list, listText + err.toString()),
                            () -> assertEquals(0, apply, out + err.toString()),
                            () -> assertTrue(listText.contains("pm-operator sweep 'old-app' --machine --apply"),
                                                listText),
                            () -> assertTrue(requests.contains("GET /api/v1/operator/sweep?project=old-app&machine=true"),
                                                requests.toString()),
                            () -> assertTrue(requests.contains("POST /api/v1/operator/sweep?project=old-app&machine=true"),
                                                requests.toString()));
    }

    @Test
    @DisplayName("runtime upgrade --notes strips control sequences and encodes the version (TE-213)")
    void notesStripsAndEncodes() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/system/release-notes?version=0.10.0%2Bbuild".equals(request.target())) {
                response.send(200, null, "Note \u001b[31mred\u001b[0m and \u001b]0;title\u0007ok");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("runtime", "upgrade", "--notes", "0.10.0+build");
        var text = out.toString();

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertFalse(text.contains("\u001b"), text),
                            () -> assertTrue(text.contains("red"), text),
                            () -> assertTrue(text.contains("ok"), text));
    }

    @Test
    @DisplayName("the status runtime line carries the lifecycle state (TE-215)")
    void statusCarriesLifecycle() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\",\"state\":\"draining\",\"drain_remaining_count\":2,"
                                    + "\"running_since\":\"2026-11-14T10:00:00Z\",\"workers_count\":1,"
                                    + "\"build_slots_used\":0,\"build_slots_total\":4}");
            } else if ("/api/v1/projects".equals(request.target())) {
                response.json(200, "{\"projects\":[]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("status");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("Runtime pm-mcpd 0.9.1"), text),
                            () -> assertTrue(text.contains("draining"), text),
                            () -> assertTrue(text.contains("2 left"), text),
                            () -> assertTrue(text.contains("system"), text));
    }

    @Test
    @DisplayName("cleanup starts a stopped runtime on demand without its own not-running line (TE-219)")
    void cleanupStartsAStoppedRuntime() throws Exception {
        var home = tempDir.resolve("home");
        var bin = home.resolve("bin");
        Files.createDirectories(bin);
        var marker = tempDir.resolve("runtime-started");
        var executable = bin.resolve("pm-mcpd");
        Files.writeString(executable,
                            "#!/bin/sh\nprintf '%s' \"$0\" > '" + marker + "'\nexit 1\n",
                            StandardCharsets.UTF_8);
        Files.setPosixFilePermissions(executable, PosixFilePermissions.fromString("rwx------"));
        var environment = new HashMap<>(fixture.environment());
        environment.put("PM_MCP_HOME", home.toString());
        var context = new OperatorContext(environment, tempDir, true);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "cleanup");
        var text = TestText.plain(out.toString() + err.toString());

        assertAll(
                            () -> assertFalse(out.toString().contains("runtime   not running"), out.toString()),
                            () -> assertNotEquals(0, code, text),
                            () -> assertTrue(Files.exists(marker), "the runtime was not started: " + text),
                            () -> assertTrue(Files.readString(marker).strip().endsWith("bin/pm-mcpd"),
                                                Files.readString(marker)));
    }

    @Test
    @DisplayName("the job names the remaining items per project, the unenrolled project and the durations (TE-220)")
    void jobNamesMoreUnenrolledAndDurations() {
        var listed = new CleanupItemEntry("token-usage", "plan", "token-usage", "merged (#88)", "9 Sep", 125829120L,
                            11, 0, null);
        var core = new CleanupProjectItem("pm-mcp-core", 10, 1, 19, 2, 681574400L, List.of(listed), null);
        var unenrolled = new CleanupProjectItem("unenrolled", 0, 0, 0, 0, 1181116000L,
                            List.of(new CleanupItemEntry("legacy-portal", "unenrolled_project", "legacy-portal",
                                                null, "unenrolled 2 Sep", 1181116000L, 0, 0, null)), null);
        var summary = new CleanupSummary(12, 2, 40, 5, 1, 1932735283L, 4, "today 03:00", "tomorrow 03:00");
        var job = new CleanupJob("cln-0007", CleanupJobState.OPEN, "today 03:00", summary,
                            List.of(core, unenrolled), Map.of());
        var command = new CleanupCommand(new OperatorContext(fixture.environment(), tempDir, true));
        command.durations = new CleanupDurations(30, 30, 30, 30, 30, 3);
        var writer = new StringWriter();

        command.printJob(new PrintWriter(writer), job, Set.of());
        var text = writer.toString();

        assertAll(
                            () -> assertTrue(text.contains("9 more: cleanup --project pm-mcp-core"), text),
                            () -> assertTrue(text.contains("Unenrolled projects"), text),
                            () -> assertTrue(text.contains("legacy-portal"), text),
                            () -> assertTrue(text.contains("durations 30 days, reminder 3 days"), text));
    }

    @Test
    @DisplayName("client status reads the install records and never calls the runtime (TE-222)")
    void clientStatusReadsInstallRecords() throws Exception {
        Files.writeString(fixture.paths().stateDir().resolve("install-records.json"),
                            "{\"bundles\":[{\"name\":\"claude\",\"status\":\"installed\",\"version\":\"2.4.1\"}]}");
        var server = fixture.start((request, response) -> {
            requests.add(request.target());
            response.json(500, "{\"error\":\"internal_fault\"}");
        });

        int code = execute("client", "status");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("claude"), text),
                            () -> assertTrue(text.contains("2.4.1"), text),
                            () -> assertTrue(server.requests().isEmpty(), requests.toString()));
    }

    @Test
    @DisplayName("runtime install and runtime uninstall exist and send their acts (TE-223)")
    void runtimeInstallAndUninstallExist() throws Exception {
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if (request.target().contains("/runtime/service")
                                && ("POST".equals(request.method()) || "DELETE".equals(request.method()))) {
                response.json(200, "{}");
            } else {
                response.send(404, null, "");
            }
        });

        int install = execute("runtime", "install");
        var installText = TestText.plain(out.toString());
        out.getBuffer().setLength(0);
        int uninstall = execute("runtime", "uninstall");
        var uninstallText = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, install, installText + err.toString()),
                            () -> assertTrue(requests.stream().anyMatch(r -> r.startsWith("POST ")), requests.toString()),
                            () -> assertEquals(0, uninstall, uninstallText + err.toString()),
                            () -> assertTrue(requests.stream().anyMatch(r -> r.startsWith("DELETE ")),
                                                requests.toString()));
    }
}
