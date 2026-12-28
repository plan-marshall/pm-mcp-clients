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
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What {@link ScreenCaptureIT} writes for a line that names keys before the capture, in one step or in
 * several, for a line without a terminal, and for a run of a set (27-tui-testing.adoc#screen-captures). It runs
 * in every build of the integration tests, unlike the capture sets, which are selected by a property.
 */
@DisplayName("pm-operator screen captures: the keys before a capture, a line without a terminal, a run")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
class ScreenCaptureKeysIT {

    private static final String TYPED = "status";

    @BeforeEach
    void requireScript() {
        NativeRequirements.requireScript();
    }

    @Test
    @DisplayName("the keys before a capture are typed before it: the capture shows the state they opened")
    void keysBeforeTheCaptureAreTypedBeforeIt(@TempDir Path output) throws Exception {
        var name = Generators.letterStrings(4, 12).next();
        var capture = ScreenCaptureIT.parse(name + " | fully-onboarded | - |  | \\cexit\\n | 80x24 | en_US.UTF-8 | - | " + TYPED);

        new ScreenCaptureIT().capture(capture, output);

        var screen = read(output, name + ".txt");
        var before = read(output, name + ".before.txt");
        assertAll(
                            () -> assertTrue(screen.contains("\u203a " + TYPED), "the state the keys opened: " + screen),
                            () -> assertFalse(before.contains("\u203a " + TYPED), "the screen before the keys: " + before),
                            () -> assertTrue(Files.exists(output.resolve(name + ".attrs.txt"))),
                            () -> assertTrue(Files.exists(output.resolve(name + ".before.attrs.txt"))));
    }

    @Test
    @DisplayName("a line typed in part after a view was left is captured as it stands")
    void lineTypedInPartAfterAViewIsCaptured(@TempDir Path output) throws Exception {
        var name = Generators.letterStrings(4, 12).next();
        var capture = ScreenCaptureIT.parse(name + " | fully-onboarded | - |  | \\cexit\\n | 80x24 | en_US.UTF-8 | - | "
                            + TYPED + " | - | - | q | plans\\n");

        new ScreenCaptureIT().capture(capture, output);

        var screen = read(output, name + ".txt");
        assertTrue(screen.stripTrailing().endsWith("\u203a " + TYPED), "the line typed in part: " + screen);
    }

    @Test
    @DisplayName("a capture without keys before it writes its one screen")
    void captureWithoutKeysWritesOneScreen(@TempDir Path output) throws Exception {
        var name = Generators.letterStrings(4, 12).next();
        var capture = ScreenCaptureIT.parse(name + " | fully-onboarded | - | status | - | 80x24 | en_US.UTF-8 | -");

        new ScreenCaptureIT().capture(capture, output);

        assertAll(
                            () -> assertTrue(Files.exists(output.resolve(name + ".txt"))),
                            () -> assertFalse(Files.exists(output.resolve(name + ".before.txt"))));
    }

    @Test
    @DisplayName("the raw output up to the screen is written apart from the output of leaving the view")
    void rawOutputEndsAtTheCapturedScreen(@TempDir Path output) throws Exception {
        var name = Generators.letterStrings(4, 12).next();
        var capture = ScreenCaptureIT.parse(name + " | running-work | - | plans | q | 80x24 | en_US.UTF-8 | -");

        new ScreenCaptureIT().capture(capture, output);

        var raw = Files.readString(output.resolve(name + ScreenCaptureIT.RAW));
        var whole = Files.readString(output.resolve(name + ".stdout.txt"));
        assertAll(
                            () -> assertFalse(raw.isBlank(), "the raw output up to the screen"),
                            () -> assertTrue(whole.startsWith(raw), "the whole output starts with it"),
                            () -> assertTrue(whole.length() > raw.length(), "leaving the view adds output"));
    }

    @Test
    @DisplayName("a console capture whose event draws nothing fails instead of writing the old screen")
    void eventThatDrawsNothingFailsTheCapture(@TempDir Path output) {
        var name = Generators.letterStrings(4, 12).next();
        var capture = ScreenCaptureIT.parse(name
                            + " | fully-onboarded | - |  | exit\\n | 80x24 | en_US.UTF-8 | - | - | {\"event\":\"system.metrics\",\"data\":{}}");
        var captures = new ScreenCaptureIT();

        var failure = assertThrows(AssertionError.class, () -> captures.capture(capture, output));

        assertAll(
                            () -> assertTrue(String.valueOf(failure.getMessage()).contains("drew nothing"), failure.getMessage()),
                            () -> assertFalse(Files.exists(output.resolve(name + ".txt"))));
    }

    @Test
    @DisplayName("keys in several steps write one screen per step, and each step is recorded")
    void keysInStepsWriteAScreenPerStep(@TempDir Path output) throws Exception {
        var name = Generators.letterStrings(4, 12).next();
        var capture = ScreenCaptureIT.parse(name + " | fully-onboarded | - |  | \\cexit\\n | 80x24 | en_US.UTF-8 | - | sta;;tus");

        new ScreenCaptureIT().capture(capture, output);

        var first = read(output, name + ".01.txt");
        var second = read(output, name + ".02.txt");
        var steps = read(output, name + ".steps.txt").split("\n");
        assertAll(
                            () -> assertTrue(first.stripTrailing().endsWith("\u203a sta"), "after the first step: " + first),
                            () -> assertTrue(second.stripTrailing().endsWith("\u203a " + TYPED), "after the second step: " + second),
                            () -> assertEquals(second, read(output, name + ".txt"), "the capture is the last step"),
                            () -> assertTrue(Files.exists(output.resolve(name + ".02.attrs.txt"))),
                            () -> assertEquals(2, steps.length, "one line per step"),
                            () -> assertTrue(steps[0].startsWith("01\tsta\t"), steps[0]));
    }

    @Test
    @DisplayName("a line whose size is pipe runs without a terminal and writes what it printed and how it left")
    void pipedLineRunsWithoutATerminal(@TempDir Path output) throws Exception {
        var name = Generators.letterStrings(4, 12).next();
        var capture = ScreenCaptureIT.parse(name + " | fully-onboarded | - | status | - | pipe | en_US.UTF-8 | - | - | - | 0");

        new ScreenCaptureIT().capture(capture, output);

        var printed = read(output, name + ".out.txt");
        assertAll(
                            () -> assertFalse(printed.isBlank(), "the verb printed nothing"),
                            () -> assertFalse(printed.contains("\u001b"), "no escape sequence without a terminal: " + printed),
                            () -> assertEquals("0", read(output, name + ".exit.txt").strip()),
                            () -> assertFalse(Files.exists(output.resolve(name + ".txt")), "a piped line has no screen"));
    }

    @Test
    @DisplayName("a set outside the tree is read from its file, comments and blank lines left out")
    void setOutsideTheTreeIsRead(@TempDir Path directory) throws Exception {
        var first = Generators.letterStrings(4, 12).next();
        var second = first + Generators.letterStrings(1, 4).next();
        var file = directory.resolve("outside.txt");
        Files.write(file, List.of("# a comment", "",
                            first + " | running-work | - | status | - | 80x24 | en_US.UTF-8 | -",
                            second + " | running-work | - | plans | q | pipe | de_DE.UTF-8 | NO_COLOR=1 | \\d\\b\\sx"), StandardCharsets.UTF_8);

        var captures = ScreenCaptureIT.readSetFile(file);

        assertAll(
                            () -> assertEquals(List.of(first, second), captures.stream().map(ScreenCaptureIT.Capture::name).toList()),
                            () -> assertFalse(captures.get(0).piped()),
                            () -> assertTrue(captures.get(1).piped()),
                            () -> assertEquals("\u0004\u007f x", captures.get(1).beforeKeys(), "Ctrl+D, Delete, a space"));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"PM_MCP_BASE", "XDG_STATE_HOME", "XDG_CONFIG_HOME", "HOME", "PATH", "USER", "HOSTNAME", "LANG",
                        "LC_ALL", "JAVA_TOOL_OPTIONS", "LD_PRELOAD"})
    @DisplayName("a line sets only the variables a capture is for: none that places the client or changes how it starts")
    void lineCannotLeaveTheFixture(String variable) {
        var name = Generators.letterStrings(4, 12).next();
        var line = name + " | running-work | - | status | - | 80x24 | en_US.UTF-8 | NO_COLOR=1," + variable + "="
                            + Generators.letterStrings(1, 8).next();

        var refused = assertThrows(IllegalArgumentException.class, () -> ScreenCaptureIT.parse(line));

        assertTrue(refused.getMessage().contains(variable), refused.getMessage());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"../outside", "inner/name", "..", ".hidden", "with space"})
    @DisplayName("a capture name is a file name below the output directory, never a path")
    void nameCannotLeaveTheOutputDirectory(String name) {
        var line = name + " | running-work | - | status | - | 80x24 | en_US.UTF-8 | -";

        var refused = assertThrows(IllegalArgumentException.class, () -> ScreenCaptureIT.parse(line));

        assertTrue(refused.getMessage().contains("name"), refused.getMessage());
    }

    @Test
    @DisplayName("every checked-in set is still read: no rule of the lines refuses what a set of the tree uses")
    void everyCheckedInSetIsRead() throws Exception {
        var directory = Path.of(ScreenCaptureIT.class.getClassLoader().getResource("screen-captures").toURI());
        List<String> sets;
        try (var files = Files.list(directory)) {
            sets = files.map(file -> file.getFileName().toString()).filter(file -> file.endsWith(".txt"))
                                .map(file -> file.substring(0, file.length() - ".txt".length())).sorted().toList();
        }

        var captures = new ArrayList<ScreenCaptureIT.Capture>();
        for (var set : sets) {
            captures.addAll(assertDoesNotThrow(() -> ScreenCaptureIT.readSet(set), set));
        }

        assertFalse(captures.isEmpty(), "the sets of the tree hold captures");
    }

    @ParameterizedTest(name = "{0} at a time")
    @ValueSource(ints = {1, 3})
    @DisplayName("a run records every capture, and a failed line keeps the others")
    void runRecordsEveryCapture(int workers, @TempDir Path output) throws Exception {
        var failing = Generators.letterStrings(4, 12).next();
        var captures = Stream.of("a" + failing, failing, "z" + failing)
                            .map(name -> ScreenCaptureIT.parse(name + " | running-work | - | status | - | 80x24 | en_US.UTF-8 | -"))
                            .toList();

        var results = ScreenCaptureIT.runSet(captures, output, workers, Set.of(), (capture, _) -> {
            if (capture.name().equals(failing)) {
                throw new AssertionError(failing + " did\tnot settle");
            }
        });

        var recorded = read(output, ScreenCaptureIT.RESULTS).split("\n");
        assertAll(
                            () -> assertEquals(List.of(true, false, true), results.stream().map(ScreenCaptureIT.Result::ok).toList()),
                            () -> assertEquals(3, recorded.length, "one line per capture"),
                            () -> assertTrue(recorded[0].startsWith("a" + failing + "\tOK\t"), recorded[0]),
                            () -> assertTrue(recorded[1].startsWith(failing + "\tFAIL\t"), recorded[1]),
                            () -> assertTrue(recorded[1].endsWith("\t" + failing + " did not settle"), recorded[1]),
                            () -> assertEquals(Set.of("a" + failing, "z" + failing), ScreenCaptureIT.recordedAsWritten(output)));
    }

    @Test
    @DisplayName("a resumed run leaves out what an earlier run wrote and keeps its line")
    void resumedRunLeavesOutWhatWasWritten(@TempDir Path output) throws Exception {
        var written = Generators.letterStrings(4, 12).next();
        var open = written + Generators.letterStrings(1, 4).next();
        var captures = Stream.of(written, open)
                            .map(name -> ScreenCaptureIT.parse(name + " | running-work | - | status | - | 80x24 | en_US.UTF-8 | -"))
                            .toList();
        var ran = new ArrayList<String>();

        ScreenCaptureIT.runSet(captures, output, 1, Set.of(written), (capture, _) -> ran.add(capture.name()));

        assertAll(
                            () -> assertEquals(List.of(open), ran),
                            () -> assertEquals(Set.of(written, open), ScreenCaptureIT.recordedAsWritten(output)),
                            () -> assertEquals(Set.of(), ScreenCaptureIT.recordedAsWritten(output.resolve("none"))));
    }

    private static String read(Path output, String name) throws IOException {
        var file = output.resolve(name);
        return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
    }
}
