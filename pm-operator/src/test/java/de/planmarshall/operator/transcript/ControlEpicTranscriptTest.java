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
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * The {@code pm-operator epic relay-hardening} dialogue against the mock runtime's running-work
 * scenario: the epic's head, workstreams and plans with their waits, sources, landings,
 * registers, tokens, and events are compared with {@code control-epic.transcript}.
 */
@EnableGeneratorController
@DisplayName("pm-operator epic view dialogue transcript")
@EnabledOnOs({OS.MAC, OS.LINUX})
class ControlEpicTranscriptTest {

    @Test
    @DisplayName("renders the epic resource exactly as recorded")
    void rendersControlEpic() throws Exception {
        TranscriptDialogues.controlEpic().assertRecorded();
    }

    @Test
    @DisplayName("renders the printed epic on any later day and hour as recorded, apart from its times")
    void rendersOnALaterDay() throws Exception {
        // What the native twin meets, which reads the clock of the day: other ages, another width of
        // their column, and with it other breaks of the rows that are wider than the terminal.
        var later = Duration.ofDays(Generators.integers(1, 1200).next())
                            .plusHours(Generators.integers(0, 23).next());

        var dialogue = TranscriptDialogues.controlEpic(later);

        assertAll(
                            () -> assertNotEquals(TranscriptDialogues.controlEpic().withoutMachineRoot(),
                                                dialogue.withoutMachineRoot(), "the ages follow the clock"),
                            dialogue::assertRecordedApartFromTimesAsOneLine);
    }
}
