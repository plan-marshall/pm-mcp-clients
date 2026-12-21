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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import io.nayuki.qrcodegen.QrCode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.testsupport.BinaryUnderTest;
import de.planmarshall.api.testsupport.CliProcess;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.PmOperator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import com.fasterxml.jackson.core.JsonFactory;

import picocli.CommandLine;

/**
 * The native {@code pm-operator} answers {@code --help} and {@code status} instead of exiting 1
 * with picocli's {@code Could not inject spec}. The check runs only when {@code GRAALVM_HOME} and
 * {@code JAVA_HOME} are set, as the CI job's GraalVM 25 setup sets both.
 */
@DisplayName("pm-operator native command health")
@EnabledOnOs({OS.MAC, OS.LINUX})
class NativeOperatorHealthIT {

    private static final Duration WAIT = Duration.ofSeconds(30);

    private BinaryUnderTest binary;
    private MockRuntime runtime;

    @BeforeEach
    void setUp() throws IOException {
        requireGraalVmEnvironment();
        binary = BinaryUnderTest.locate("pm-operator", PmOperator.class,
                            MachinePaths.class, CommandLine.class, JsonFactory.class,
                            Terminal.class, LineReader.class, QrCode.class);
        if (Boolean.getBoolean("pm.it.native.required") && !binary.nativeImage()) {
            fail("target/pm-operator is not built; -Dpm.it.native.required=true requires the native binary");
        }
        Assumptions.assumeTrue(binary.nativeImage(),
                            "target/pm-operator is not built; run -Pnative package first");
        runtime = MockRuntime.start(MockRuntimeConfig.builder()
                            .scenario(StandardScenarios.RUNNING_WORK).timing(MockTiming.ORDERED).build());
        MockMachine.recordLiveRuntime(runtime);
    }

    @AfterEach
    void tearDown() {
        if (runtime != null) {
            runtime.close();
        }
    }

    @Test
    @DisplayName("--help exits 0 and prints the usage")
    void helpExitsZero() throws Exception {
        try (var process = run("--help")) {
            var exit = process.awaitExit(WAIT);
            var stdout = new String(process.stdout(), StandardCharsets.UTF_8);
            assertNotNull(exit, "did not end; stderr: " + process.stderr());
            assertAll(
                                () -> assertEquals(0, exit.intValue(), "stderr: " + process.stderr()),
                                () -> assertTrue(stdout.contains("Usage: pm-operator"), "stdout: " + stdout),
                                () -> assertEquals("", process.stderr(), "stderr")
            );
        }
    }

    @Test
    @DisplayName("status exits 0 and reports the running mock runtime")
    void statusExitsZero() throws Exception {
        try (var process = run("status")) {
            var exit = process.awaitExit(WAIT);
            var stdout = new String(process.stdout(), StandardCharsets.UTF_8);
            assertNotNull(exit, "did not end; stderr: " + process.stderr());
            assertAll(
                                () -> assertEquals(0, exit.intValue(), "stderr: " + process.stderr()),
                                () -> assertTrue(stdout.contains("Runtime pm-mcpd"), "stdout: " + stdout),
                                () -> assertEquals("", process.stderr(), "stderr")
            );
        }
    }

    @Test
    @DisplayName("completion bash exits 0 and prints the static completion script in the native binary")
    void completionBashExitsZero() throws Exception {
        try (var process = run("completion", "bash")) {
            var exit = process.awaitExit(WAIT);
            var stdout = new String(process.stdout(), StandardCharsets.UTF_8);
            assertNotNull(exit, "did not end; stderr: " + process.stderr());
            assertAll(
                                () -> assertEquals(0, exit.intValue(), "stderr: " + process.stderr()),
                                () -> assertTrue(stdout.contains("_complete_pm-operator"), "stdout: " + stdout),
                                () -> assertEquals("", process.stderr(), "stderr")
            );
        }
    }

    private static void requireGraalVmEnvironment() {
        var missing = blank(System.getenv("GRAALVM_HOME")) || blank(System.getenv("JAVA_HOME"));
        if (Boolean.getBoolean("pm.it.native.required")) {
            if (missing) {
                fail("GRAALVM_HOME and JAVA_HOME must both be set when -Dpm.it.native.required=true");
            }
            return;
        }
        Assumptions.assumeFalse(missing,
                            "GRAALVM_HOME and JAVA_HOME must both be set to run the native operator health check");
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private CliProcess run(String... arguments) throws IOException {
        return CliProcess.start(binary.with(arguments), environment(), Path.of("").toAbsolutePath());
    }

    private Map<String, String> environment() {
        var environment = new HashMap<>(runtime.environment());
        environment.put("USER", "operator");
        environment.put("HOSTNAME", "native-health-host");
        environment.put("LANG", "en_US.UTF-8");
        environment.put("TERM", "xterm-256color");
        environment.put("PATH", "/usr/bin:/bin");
        environment.put("XDG_STATE_HOME", runtime.base().resolve("xdg-state").toString());
        return environment;
    }
}
