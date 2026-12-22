/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Pattern;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * Shell tests for {@code start.sh} and {@code stop.sh} enforcing worktree isolation and port assignment.
 */
@DisplayName("start.sh and stop.sh shell tests")
@EnabledOnOs({OS.MAC, OS.LINUX})
class StartStopScriptsTest {

    /** The line start.sh prints before it compiles the module again with a nested Maven build. */
    private static final String NESTED_BUILD_LINE = "Building pm-mock-runtime";

    /** How long a started JVM or script may take: only a hang reaches it, not a loaded machine. */
    private static final Duration PROCESS_LIMIT = Duration.ofMinutes(1);

    @TempDir
    Path temp;

    /** The copy of start.sh in a throw-away module tree that the script treats as built. */
    private Path startScript;

    /**
     * Copies {@code start.sh} into a throw-away module tree whose classpath file and build stamp
     * say "up to date" and that holds no class file newer than the stamp. Run from the real module
     * inside the reactor, the script finds the classes the reactor has just compiled newer than its
     * stamp, deletes {@code target/classes} of the module and of pm-api and compiles both again with
     * a nested {@code ./mvnw}; the copy keeps it from building, so the tests exercise the port checks
     * they are about.
     *
     * @throws IOException if the tree cannot be written
     */
    @BeforeEach
    void copyStartScript() throws IOException {
        var module = temp.resolve("pm-mock-runtime");
        Files.createDirectories(module.resolve("target/classes"));
        startScript = module.resolve("start.sh");
        Files.copy(mockRuntimeDir().resolve("start.sh"), startScript);
        Files.writeString(module.resolve("target/classpath.txt"), "");
        Files.writeString(module.resolve("target/.build-stamp"), "");
    }

    private Path mockRuntimeDir() {
        if (Files.exists(Path.of("start.sh"))) {
            return Path.of(".").toAbsolutePath().normalize();
        }
        return Path.of("pm-mock-runtime").toAbsolutePath().normalize();
    }

    private Path startScript() {
        return startScript;
    }

    private Path stopScript() {
        return mockRuntimeDir().resolve("stop.sh");
    }

    @Test
    @DisplayName("start.sh with assigned port (-p) held by another process fails, names holder and leaves it running")
    void startWithOccupiedAssignedPortFlagFails() throws Exception {
        try (var socket = new ServerSocket(0)) {
            var occupiedPort = socket.getLocalPort();
            var pb = new ProcessBuilder(
                    "bash", startScript().toString(),
                    "-p", String.valueOf(occupiedPort),
                    "-s", "status-only"
            );
            pb.directory(startScript().getParent().toFile());
            pb.redirectErrorStream(true);
            var process = pb.start();
            var outputFuture = CompletableFuture.supplyAsync(() -> {
                try {
                    return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                } catch (IOException _) {
                    return "";
                }
            });
            var exited = process.waitFor(PROCESS_LIMIT);
            assertTrue(exited, "start.sh should exit within 60 seconds");
            var exitCode = process.exitValue();
            assertNotEquals(0, exitCode, "start.sh must fail when assigned port is in use");

            var combinedOutput = outputFuture.get(5, TimeUnit.SECONDS);

            assertFalse(combinedOutput.contains(NESTED_BUILD_LINE),
                    "start.sh must not run its own Maven build; got:\n" + combinedOutput);
            assertTrue(combinedOutput.contains(String.valueOf(occupiedPort)),
                    "Output must name the occupied port " + occupiedPort + "; got:\n" + combinedOutput);
            var currentPid = String.valueOf(ProcessHandle.current().pid());
            assertTrue(combinedOutput.contains(currentPid),
                    "Output must name the holder process PID " + currentPid + "; got:\n" + combinedOutput);

            assertFalse(socket.isClosed(), "Holder socket must remain open and process left running");
        }
    }

    @Test
    @DisplayName("start.sh with assigned port (PM_MOCK_WEB_PORT) held by another process fails, names holder and leaves it running")
    void startWithOccupiedAssignedEnvPortFails() throws Exception {
        try (var socket = new ServerSocket(0)) {
            var occupiedPort = socket.getLocalPort();
            var pb = new ProcessBuilder(
                    "bash", startScript().toString(),
                    "-s", "status-only"
            );
            pb.directory(startScript().getParent().toFile());
            pb.environment().put("PM_MOCK_WEB_PORT", String.valueOf(occupiedPort));
            pb.redirectErrorStream(true);
            var process = pb.start();
            var outputFuture = CompletableFuture.supplyAsync(() -> {
                try {
                    return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                } catch (IOException _) {
                    return "";
                }
            });
            var exited = process.waitFor(PROCESS_LIMIT);
            assertTrue(exited, "start.sh should exit within 60 seconds");
            var exitCode = process.exitValue();
            assertNotEquals(0, exitCode, "start.sh must fail when assigned env port is in use");

            var combinedOutput = outputFuture.get(5, TimeUnit.SECONDS);

            assertFalse(combinedOutput.contains(NESTED_BUILD_LINE),
                    "start.sh must not run its own Maven build; got:\n" + combinedOutput);
            assertTrue(combinedOutput.contains(String.valueOf(occupiedPort)),
                    "Output must name the occupied port " + occupiedPort + "; got:\n" + combinedOutput);
            var currentPid = String.valueOf(ProcessHandle.current().pid());
            assertTrue(combinedOutput.contains(currentPid),
                    "Output must name the holder process PID " + currentPid + "; got:\n" + combinedOutput);

            assertFalse(socket.isClosed(), "Holder socket must remain open and process left running");
        }
    }

    @Test
    @DisplayName("stop.sh in one worktree leaves a mock started from another worktree running")
    void stopInOneWorktreeLeavesOtherWorktreeMockRunning(@TempDir Path tempDir) throws Exception {
        var worktreeA = tempDir.resolve("worktreeA");
        var worktreeB = tempDir.resolve("worktreeB");
        Files.createDirectories(worktreeA.resolve("target"));
        Files.createDirectories(worktreeB.resolve("target"));

        // Copy stop.sh into both simulated worktree directories
        var stopScriptA = worktreeA.resolve("stop.sh");
        var stopScriptB = worktreeB.resolve("stop.sh");
        Files.copy(stopScript(), stopScriptA);
        Files.copy(stopScript(), stopScriptB);
        stopScriptA.toFile().setExecutable(true);
        stopScriptB.toFile().setExecutable(true);

        // Start a mock runtime process simulating worktree A, letting the OS pick an ephemeral port
        // inside the process so another concurrent test cannot grab a pre-probed port in between.
        var logA = worktreeA.resolve("target/pm-mock-runtime.log");
        var cp = System.getProperty("java.class.path");
        var pbA = new ProcessBuilder(
                "java", "-cp", cp,
                "de.planmarshall.mock.cli.MockRuntimeCli",
                "--scenario", "status-only",
                "--web-port", "0"
        );
        pbA.directory(worktreeA.toFile());
        pbA.redirectErrorStream(true);
        pbA.redirectOutput(logA.toFile());
        var processA = pbA.start();
        try {
            Files.writeString(worktreeA.resolve("target/pm-mock-runtime.pid"), String.valueOf(processA.pid()));

            // Wait until processA prints its bound port and is listening
            var portPattern = Pattern.compile("Loopback Web Port:\\s+(\\d+)");
            int portA = -1;
            boolean connected = false;
            long deadline = System.currentTimeMillis() + PROCESS_LIMIT.toMillis();
            while (System.currentTimeMillis() < deadline && processA.isAlive()) {
                var logText = Files.exists(logA) ? Files.readString(logA, StandardCharsets.UTF_8) : "";
                var matcher = portPattern.matcher(logText);
                if (matcher.find()) {
                    portA = Integer.parseInt(matcher.group(1));
                    try (var probe = new Socket("127.0.0.1", portA)) {
                        if (probe.isConnected()) {
                            connected = true;
                            break;
                        }
                    } catch (IOException _) {
                        // Listener may still be finishing startup
                    }
                }
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(100));
            }
            if (!processA.isAlive() || portA <= 0 || !connected) {
                var logOutput = Files.exists(logA) ? Files.readString(logA, StandardCharsets.UTF_8) : "";
                throw new AssertionError("processA failed to start (alive=" + processA.isAlive()
                        + (processA.isAlive() ? "" : ", code=" + processA.exitValue())
                        + ", port=" + portA + ", connected=" + connected + "):\n" + logOutput);
            }

            // In worktree B, log points to portA, but worktree B has NO PID file (or its own PID)
            Files.writeString(worktreeB.resolve("target/pm-mock-runtime.log"), "Loopback Web Port:  " + portA + "\n");

            // Execute stop.sh in worktree B
            var pbStopB = new ProcessBuilder("bash", stopScriptB.toString());
            pbStopB.directory(worktreeB.toFile());
            var stopB = pbStopB.start();
            assertTrue(stopB.waitFor(PROCESS_LIMIT), "stop.sh in worktree B should exit within 60 seconds");
            assertEquals(0, stopB.exitValue(), "stop.sh must succeed when its worktree has no mock running");

            // Verify that processA in worktree A is STILL running!
            assertTrue(processA.isAlive(), "Mock in worktree A must NOT be stopped by stop.sh in worktree B");
        } finally {
            processA.destroy();
            processA.waitFor(Duration.ofSeconds(5));
            if (processA.isAlive()) {
                processA.destroyForcibly();
            }
        }
    }
}
