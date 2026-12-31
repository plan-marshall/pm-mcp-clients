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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.resource.HarnessEnrolmentResource;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("EnrolHarnessCommand")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
class EnrolHarnessCommandTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private Path binRoot;
    private Path bin;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        binRoot = Files.createTempDirectory(Path.of("/tmp"), "pm-harness");
        bin = Files.createDirectories(binRoot.resolve("bin"));
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
        if (binRoot != null) {
            try (var walk = Files.walk(binRoot)) {
                for (var path : walk.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    /** The language of the next run, or {@code null} for the fixture's own. */
    private @Nullable String language;

    private Path executable(String name, String output, int exitCode) throws IOException {
        var path = bin.resolve(name);
        Files.writeString(path, "#!/bin/sh\nprintf '%s\\n' \"" + output + "\"\nexit " + exitCode + "\n");
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rwx------"));
        return path.toRealPath();
    }

    private int execute(String input, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("PATH", bin.toString());
        if (language != null) {
            environment.put("LANG", language);
        }
        var context = new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(
                                                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                                                new ByteArrayOutputStream()),
                            _ -> {
                            });
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    /** A version of the given major number, so that two versions of one test differ. */
    private static String version(int major) {
        var number = Generators.integers(0, 99);
        return major + "." + number.next() + "." + number.next();
    }

    /** The digest of a file that is not the one found on the machine. */
    private static String digest() throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                            .digest(Generators.letterStrings(4, 8).next().getBytes(StandardCharsets.UTF_8)));
    }

    private static String sha256(Path path) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                            .digest(Files.readAllBytes(path)));
    }

    @Test
    @DisplayName("shows path, version and digest and records the confirmed harness")
    void enrolsHarness() throws Exception {
        var executable = executable("claude", "2.4.1 (Claude Code)", 0);
        var digest = sha256(executable);
        var server = fixture.start((request, response) -> {
            if ("/api/v1/harnesses/claude".equals(request.target())
                                && "GET".equals(request.method())) {
                response.send(404, null, "");
            } else if ("/api/v1/harnesses/claude/enrol".equals(request.target())
                                && "POST".equals(request.method())) {
                response.json(200, new HarnessEnrolmentResource("claude", executable.toString(),
                                    "2.4.1", digest, HarnessEnrolmentResource.Status.ENROLLED).toJson());
            } else {
                response.send(404, null, "");
            }
        });

        assertEquals(0, execute("", "enrol-harness", "claude", "--yes"));

        var output = out.toString();
        assertTrue(output.contains("Harness: claude"), output);
        assertTrue(output.contains(executable.toString()), output);
        assertTrue(output.contains(digest), output);
        assertTrue(output.contains("2.4.1"), output);
        assertTrue(TestText.plain(output).contains("✓ Harness claude enrolled"), output);

        var get = server.awaitRequest(Duration.ofSeconds(1));
        assertEquals("GET", get.method());
        var post = server.awaitRequest(Duration.ofSeconds(1));
        assertEquals("POST", post.method());
        assertEquals("/api/v1/harnesses/claude/enrol", post.target());
        assertTrue(post.bodyText().contains("\"client\":\"claude\""), post.bodyText());
        assertTrue(post.bodyText().contains("\"executable_path\":\"" + executable + "\""), post.bodyText());
        assertTrue(post.bodyText().contains("\"version\":\"2.4.1\""), post.bodyText());
        assertTrue(post.bodyText().contains("\"sha256_digest\":\"" + digest + "\""), post.bodyText());
        assertTrue(post.bodyText().contains("\"status\":\"detected\""), post.bodyText());
    }

    @Test
    @DisplayName("shows the recorded and the detected values and reports a re-baseline")
    void rebaselinesChangedHarness() throws Exception {
        var recordedVersion = version(2);
        var executable = executable("claude", version(3), 0);
        var digest = sha256(executable);
        var recordedSha = digest();
        var recordedPath = "/old/" + Generators.letterStrings(4, 8).next() + "/claude";
        fixture.start((request, response) -> {
            if ("/api/v1/harnesses/claude".equals(request.target())) {
                response.json(200, new HarnessEnrolmentResource("claude", recordedPath, recordedVersion,
                                    recordedSha, HarnessEnrolmentResource.Status.ENROLLED).toJson());
            } else {
                response.json(200, "");
            }
        });

        assertEquals(0, execute("", "enrol-harness", "claude", "--yes"));

        var output = out.toString();
        assertTrue(output.contains("Recorded"), output);
        assertTrue(output.contains(recordedPath), output);
        assertTrue(output.contains(recordedSha), output);
        assertTrue(output.contains(digest), output);
        assertTrue(TestText.plain(output).contains("✓ Harness claude re-baselined"), output);
    }

    @Test
    @DisplayName("recorded stands above detected for path, version and digest, and no value is cut")
    void recordedAboveDetected() throws Exception {
        var recordedVersion = version(2);
        var detectedVersion = version(3);
        var executable = executable("claude", detectedVersion, 0);
        var digest = sha256(executable);
        var recordedSha = digest();
        var recordedPath = "/old/" + Generators.letterStrings(70, 80).next() + "/claude";
        fixture.start((request, response) -> {
            if ("/api/v1/harnesses/claude".equals(request.target())) {
                response.json(200, new HarnessEnrolmentResource("claude", recordedPath, recordedVersion,
                                    recordedSha, HarnessEnrolmentResource.Status.ENROLLED).toJson());
            } else {
                response.json(200, "");
            }
        });

        int code = execute("", "enrol-harness", "claude", "--yes");

        var lines = out.toString().lines().toList();
        int sha = lines.indexOf("SHA-256:");
        int path = lines.indexOf("Executable:");
        int version = lines.indexOf("Version:");
        assertAll(
                            () -> assertEquals(0, code, out + err.toString()),
                            () -> assertTrue(sha > 0 && path > 0 && version > 0, out.toString()),
                            () -> assertEquals("  Recorded " + recordedSha, lines.get(sha + 1)),
                            () -> assertEquals("  Detected " + digest, lines.get(sha + 2)),
                            () -> assertEquals("  Recorded " + recordedVersion, lines.get(version + 1)),
                            () -> assertEquals("  Detected " + detectedVersion, lines.get(version + 2)),
                            () -> assertEquals("  Recorded " + recordedPath, lines.get(path + 1)),
                            () -> assertEquals("  Detected " + executable, lines.get(path + 2)),
                            () -> assertTrue(lines.stream().filter(line -> !line.contains(recordedPath))
                                                .allMatch(line -> line.length() <= 80), out.toString()));
    }

    @Test
    @DisplayName("a declined confirmation sends nothing")
    void declinesConfirmation() throws Exception {
        executable("claude", "2.4.1", 0);
        var server = fixture.start((request, response) -> response.send(404, null, ""));

        assertEquals(0, execute("n\n", "enrol-harness", "claude"));

        assertTrue(out.toString().contains("The harness was not enrolled"), out.toString());
        assertEquals("", err.toString());
        assertNotNull(server.awaitRequest(Duration.ofSeconds(1)), "the recorded values are read");
        assertEquals(1, server.requests().size(), "no enrolment request may be sent");
    }

    @Test
    @DisplayName("an interactive yes records the harness")
    void confirmsInteractively() throws Exception {
        executable("claude", "2.4.1", 0);
        var server = fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.send(404, null, "");
            } else {
                response.json(200, "");
            }
        });

        assertEquals(0, execute("y\n", "enrol-harness", "claude"));

        var post = server.awaitRequest(Duration.ofSeconds(1));
        assertEquals("GET", post.method());
        assertEquals("POST", server.awaitRequest(Duration.ofSeconds(1)).method());
    }

    @Test
    @DisplayName("--no-input without --yes needs the confirmation and sends nothing")
    void noInputNeedsYes() throws Exception {
        executable("claude", "2.4.1", 0);
        var server = fixture.start((request, response) -> response.send(404, null, ""));

        assertEquals(3, execute("", "enrol-harness", "claude", "--no-input"));

        assertTrue(out.toString().contains("Harness enrolment confirmation required (--yes)"), out.toString());
        assertEquals(1, server.requests().size(), "no enrolment request may be sent");
    }

    @Test
    @DisplayName("refuses an unknown client before it starts the runtime")
    void refusesUnknownClient() {
        assertEquals(2, execute("", "enrol-harness", "cursor"));
        assertTrue(err.toString().contains("Unknown harness client: cursor"), err.toString());
    }

    @Test
    @DisplayName("reports an executable that is not on PATH")
    void reportsMissingExecutable() {
        assertEquals(1, execute("", "enrol-harness", "claude", "--yes"));
        assertTrue(err.toString().contains("not found on PATH"), err.toString());
    }

    @Test
    @DisplayName("the reason of a failed probe is the catalogue's, in the operator's language (CC-088)")
    void probeReasonIsGerman() throws Exception {
        int exit = Generators.integers(2, 9).next();
        executable("claude", Generators.letterStrings(4, 8).next(), exit);
        language = "de_DE.UTF-8";

        int code = execute("", "enrol-harness", "claude", "--yes");

        var text = err.toString();
        assertAll(
                            () -> assertEquals(1, code, text),
                            () -> assertTrue(text.contains("\u2717 Die Versionsabfrage von claude ist fehlgeschlagen:"
                                                + " sie endete mit Exit-Code " + exit), text),
                            () -> assertFalse(text.contains("version probe of"), text));
    }

    @Test
    @DisplayName("reports a failed version probe")
    void reportsFailedProbe() throws Exception {
        executable("claude", "boom", 1);

        assertEquals(1, execute("", "enrol-harness", "claude", "--yes"));
        assertTrue(err.toString().contains("version probe of claude failed"), err.toString());
    }

    @Test
    @DisplayName("reports a version outside the supported range")
    void reportsUnsupportedVersion() throws Exception {
        executable("claude", "99.0.0", 0);
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.send(404, null, "");
            } else {
                response.json(409, "{\"error\":\"harness_version_unsupported\"}");
            }
        });

        assertEquals(1, execute("", "enrol-harness", "claude", "--yes"));
        assertTrue(err.toString().contains("outside the supported range"), err.toString());
    }

    @Test
    @DisplayName("refuses a coding-agent environment before the executable is probed (PM-SEC-3)")
    void refusesCodingAgentEnvironment() throws Exception {
        var marker = binRoot.resolve("probed");
        Files.writeString(bin.resolve("claude"),
                            "#!/bin/sh\ntouch '" + marker + "'\nprintf '2.4.1\\n'\n");
        Files.setPosixFilePermissions(bin.resolve("claude"), PosixFilePermissions.fromString("rwx------"));
        var environment = new HashMap<>(fixture.environment());
        environment.put("PATH", bin.toString());
        environment.put("CLAUDE_CODE", "1");
        var context = new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment), null, _ -> {
                            });

        var writer = new StringWriter();
        var error = new StringWriter();
        var code = PmOperator.execute(context, new PrintWriter(writer), new PrintWriter(error),
                            "enrol-harness", "claude", "--yes");

        assertEquals(4, code);
        var plain = TestText.plain(error.toString());
        assertTrue(plain.contains("Operator acts are refused here"), error.toString());
        assertTrue(plain.contains("CLAUDE_CODE is set"), error.toString());
        assertTrue(plain.contains("→ Run pm-operator in a terminal of your own."), error.toString());
        assertTrue(writer.toString().isEmpty());
        assertFalse(Files.exists(marker), "the probe was never reached");
    }

    @Test
    @DisplayName("refuses a recorded read that is not 404")
    void refusesRecordedReadFailure() throws Exception {
        executable("claude", "2.4.1", 0);
        var server = fixture.start((request, response) -> response.json(500, "{\"error\":\"internal_fault\"}"));

        assertEquals(1, execute("", "enrol-harness", "claude", "--yes"));

        assertTrue(err.toString().contains("The runtime hit an unexpected fault"), err.toString());
        assertEquals(1, server.requests().size(), "no enrolment request may be sent");
    }
}
