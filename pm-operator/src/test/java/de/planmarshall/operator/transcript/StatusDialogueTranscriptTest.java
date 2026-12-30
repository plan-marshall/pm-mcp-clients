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
 * The {@code pm-operator status} dialogue against the mock runtime's overview scenario
 * (PM-TEST-7): the verb runs with the terminal a transcript test drives, and every rendered
 * character is compared with {@code status.transcript}.
 */
@EnableGeneratorController
@DisplayName("pm-operator status dialogue transcript")
@EnabledOnOs({OS.MAC, OS.LINUX})
class StatusDialogueTranscriptTest {

    @Test
    @DisplayName("renders the status overview exactly as recorded")
    void rendersStatusScenario() throws Exception {
        TranscriptDialogues.status().assertRecorded();
    }

    @Test
    @DisplayName("renders the status overview on any later day and hour as recorded, apart from its times")
    void rendersOnALaterDay() throws Exception {
        // What the native twin meets, which reads the clock of the day: other ages, another width of
        // their column, and with it other breaks of the rows that are wider than the terminal.
        var later = Duration.ofDays(Generators.integers(1, 1200).next())
                            .plusHours(Generators.integers(0, 23).next());

        var dialogue = TranscriptDialogues.status(later);

        assertAll(
                            () -> assertNotEquals(TranscriptDialogues.status().withoutMachineRoot(),
                                                dialogue.withoutMachineRoot(), "the ages follow the clock"),
                            dialogue::assertRecordedApartFromTimesAsOneLine);
    }
}
