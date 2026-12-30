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

import static org.junit.jupiter.api.Assertions.fail;

import io.nayuki.qrcodegen.QrCode;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.testsupport.BinaryUnderTest;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.PmOperator;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import com.fasterxml.jackson.core.JsonFactory;

import picocli.CommandLine;

/**
 * The transcript dialogues against the native binary (PM-TEST-7). The binary is driven through a
 * pseudo terminal, because it has no test seam and checks for a real interactive terminal. The
 * test runs only when {@code target/pm-operator} was built with {@code -Pnative}; on the JVM the
 * in-process transcript tests cover the same transcripts. With
 * {@code -Dpm.it.native.required=true} a missing native image fails the test instead of skipping.
 *
 * <p>The binary reads the clock of the day, and the scenario of {@code status} and of the printed
 * epic holds fixed moments, so their ages grow with every day: the age, the width of its column and
 * the place where a wide row breaks are no part of what these two compare
 * ({@link TranscriptAssert#assertMatchesApartFromTimes}). The transcripts with the rows as they
 * are printed are pinned by the in-process tests, which run on the recorded clock.
 */
@DisplayName("pm-operator native transcript dialogues")
@EnabledOnOs({OS.MAC, OS.LINUX})
class NativeTranscriptIT {

    private static final String TERM = "TERM";
    private static final String PATH = "PATH";

    private final BinaryUnderTest binary = BinaryUnderTest.locate("pm-operator", PmOperator.class,
                        MachinePaths.class, CommandLine.class, JsonFactory.class,
                        Terminal.class, LineReader.class, QrCode.class);

    @Test
    @DisplayName("status matches the recorded transcript on the native binary")
    void statusMatchesRecordedTranscript() throws Exception {
        requireNativeImage();
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .scenario(StandardScenarios.RUNNING_WORK).timing(MockTiming.ORDERED).build())) {
            MockMachine.recordLiveRuntime(runtime);

            var rendered = PseudoTerminal.run(binary.with("status"), environment(runtime),
                                Path.of("").toAbsolutePath());

            // The ages of this scenario count from the clock of the day: see the note of the class.
            TranscriptAssert.assertMatchesApartFromTimes(TranscriptAssert.fixture("status"), rendered,
                                new TranscriptNormalizer().replacing(runtime.base(), "<machine-root>"));
        }
    }

    @Test
    @DisplayName("plan fix-relay matches the recorded transcript on the native binary")
    void planViewMatchesRecordedTranscript() throws Exception {
        requireNativeImage();
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .scenario(StandardScenarios.PLAN_VIEW).timing(MockTiming.ORDERED).build())) {
            MockMachine.recordLiveRuntime(runtime);

            var rendered = PseudoTerminal.run(binary.with("plan", "fix-relay", "--all"),
                                environment(runtime), Path.of("").toAbsolutePath());

            TranscriptAssert.assertMatches(TranscriptAssert.fixture("plan-view"), rendered,
                                new TranscriptNormalizer().replacing(runtime.base(), "<machine-root>"), false);
        }
    }

    @Test
    @DisplayName("web pair matches the recorded transcript on the native binary")
    void webPairMatchesRecordedTranscript() throws Exception {
        requireNativeImage();
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .scenario(StandardScenarios.WEB_PAIRING).timing(MockTiming.ORDERED).build())) {
            MockMachine.recordLiveRuntime(runtime);

            var rendered = PseudoTerminal.run(binary.with("web", "pair"), environment(runtime),
                                Path.of("").toAbsolutePath());

            TranscriptAssert.assertMatches(TranscriptAssert.fixture("web-pair"), rendered,
                                new TranscriptNormalizer().replacing(runtime.base(), "<machine-root>"), false);
        }
    }

    @Test
    @DisplayName("epic relay-hardening matches the recorded transcript on the native binary")
    void controlEpicMatchesRecordedTranscript() throws Exception {
        requireNativeImage();
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .scenario(StandardScenarios.RUNNING_WORK).timing(MockTiming.ORDERED).build())) {
            MockMachine.recordLiveRuntime(runtime);

            var rendered = PseudoTerminal.run(binary.with("epic", "relay-hardening"),
                                environment(runtime), Path.of("").toAbsolutePath());

            // The ages of this scenario count from the clock of the day: see the note of the class.
            TranscriptAssert.assertMatchesApartFromTimes(TranscriptAssert.fixture("control-epic"), rendered,
                                new TranscriptNormalizer().replacing(runtime.base(), "<machine-root>"));
        }
    }

    @Test
    @DisplayName("plan add --no-input matches the recorded transcript on the native binary")
    void startPlanMatchesRecordedTranscript() throws Exception {
        requireNativeImage();
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .scenario(StandardScenarios.START_SOURCES).timing(MockTiming.ORDERED).build())) {
            MockMachine.recordLiveRuntime(runtime);

            var rendered = PseudoTerminal.run(binary.with("plan", "add", "--project", "pm-mcp-clients",
                                                    "--description", "Add a Codeberg provider", "--no-input"),
                                environment(runtime), Path.of("").toAbsolutePath());

            TranscriptAssert.assertMatches(TranscriptAssert.fixture("start-plan-no-input"), rendered,
                                new TranscriptNormalizer().replacing(runtime.base(), "<machine-root>"), false);
        }
    }

    private void requireNativeImage() {
        if (Boolean.getBoolean("pm.it.native.required") && !binary.nativeImage()) {
            fail("target/pm-operator is not built; -Dpm.it.native.required=true requires the native binary");
        }
        Assumptions.assumeTrue(binary.nativeImage(), "target/pm-operator is not built; run -Pnative package first");
    }

    private static Map<String, String> environment(MockRuntime runtime) {
        var environment = new HashMap<>(runtime.environment());
        environment.put("USER", "operator");
        environment.put("HOSTNAME", "transcript-host");
        environment.put("LANG", "en_US.UTF-8");
        environment.put(TERM, "xterm-256color");
        environment.put(PATH, "/usr/bin:/bin");
        return environment;
    }
}
