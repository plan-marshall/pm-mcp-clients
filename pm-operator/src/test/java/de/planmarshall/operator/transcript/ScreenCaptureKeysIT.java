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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * What {@link ScreenCaptureIT} writes for a line that names keys before the capture
 * (27-tui-testing.adoc#screen-captures). It runs in every build of the integration tests, unlike the
 * capture sets, which are selected by a property.
 */
@DisplayName("pm-operator screen captures: the keys before a capture")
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
        var capture = ScreenCaptureIT.parse("keys | fully-onboarded | - |  | \\cexit\\n | 80x24 | en_US.UTF-8 | - | " + TYPED);

        new ScreenCaptureIT().capture(capture, output);

        var screen = read(output, "keys.txt");
        var before = read(output, "keys.before.txt");
        assertAll(
                            () -> assertTrue(screen.contains("\u203a " + TYPED), "the state the keys opened: " + screen),
                            () -> assertFalse(before.contains("\u203a " + TYPED), "the screen before the keys: " + before),
                            () -> assertTrue(Files.exists(output.resolve("keys.attrs.txt"))),
                            () -> assertTrue(Files.exists(output.resolve("keys.before.attrs.txt"))));
    }

    @Test
    @DisplayName("a capture without keys before it writes its one screen")
    void captureWithoutKeysWritesOneScreen(@TempDir Path output) throws Exception {
        var capture = ScreenCaptureIT.parse("plain | fully-onboarded | - | status | - | 80x24 | en_US.UTF-8 | -");

        new ScreenCaptureIT().capture(capture, output);

        assertAll(
                            () -> assertTrue(Files.exists(output.resolve("plain.txt"))),
                            () -> assertFalse(Files.exists(output.resolve("plain.before.txt"))));
    }

    private static String read(Path output, String name) throws IOException {
        var file = output.resolve(name);
        return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
    }
}
