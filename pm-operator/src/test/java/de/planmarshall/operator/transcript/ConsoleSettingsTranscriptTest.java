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

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.util.regex.Pattern;

import de.planmarshall.operator.TestText;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * The machine settings in the console (UC-ONB-10): the settings screen, the paired devices, and
 * the remembered consents, typed at the prompt and compared with a recorded transcript.
 */
@DisplayName("pm-operator console settings transcript")
@EnabledOnOs({OS.MAC, OS.LINUX})
class ConsoleSettingsTranscriptTest {

    private static final Clock FIXED_CLOCK = TranscriptDialogues.SETTINGS_CLOCK;
    private static final Clock FIXED_CLOCK_120_DAYS = Clock.offset(FIXED_CLOCK, Duration.ofDays(120));

    @Test
    @DisplayName("renders the machine settings, the devices, and the consents as recorded")
    void machineSettings() throws Exception {
        var dialogue = TranscriptDialogues.consoleSettings(FIXED_CLOCK);
        assertTrue(TestText.unwrapped(dialogue.rendered()).contains("last used 1 d ago"),
                            () -> "raw output should reflect fixed clock: " + dialogue.rendered());
        dialogue.assertRecorded();
    }

    @Test
    @DisplayName("the transcript test passes with the clock moved forward by 120 days")
    void machineSettingsClockMovedForward120Days() throws Exception {
        var dialogue = TranscriptDialogues.consoleSettings(FIXED_CLOCK_120_DAYS);
        assertTrue(TestText.unwrapped(dialogue.rendered()).contains("last used 4 months ago"),
                            () -> "raw output should reflect the age rule with clock 120 days ahead: " + dialogue.rendered());
        dialogue.assertRecordedApartFromTimes();
    }

    @Test
    @DisplayName("renders the German machine settings and the devices as recorded")
    void machineSettingsGerman() throws Exception {
        var dialogue = TranscriptDialogues.consoleSettingsGerman(FIXED_CLOCK_120_DAYS);
        assertTrue(dialogue.rendered().contains("zuletzt benutzt"),
                            () -> "the German row should carry the catalogue's words: " + dialogue.rendered());
        dialogue.assertRecorded();
    }

    @Test
    @DisplayName("the printed ages follow the injected clock, not the system clock")
    void machineSettingsFollowTheInjectedClock() throws Exception {
        var atBaseInstant = TranscriptDialogues.consoleSettings(FIXED_CLOCK);
        var oneHundredTwentyDaysLater = TranscriptDialogues.consoleSettings(FIXED_CLOCK_120_DAYS);

        assertNotEquals(atBaseInstant.withoutMachineRoot(), oneHundredTwentyDaysLater.withoutMachineRoot(),
                            "a console reading the system clock prints the same ages for both clocks");
        // A row wider than the terminal is broken between its words, so each device is looked for
        // with its age behind it, in the order the list prints them.
        assertTrue(devicesInOrder(atBaseInstant.rendered(), "last used 1 d ago", "last used 5 d ago",
                            "last used last month"), atBaseInstant::rendered);
        assertTrue(devicesInOrder(oneHundredTwentyDaysLater.rendered(), "last used 4 months ago",
                            "last used 4 months ago", "last used 5 months ago"), oneHundredTwentyDaysLater::rendered);
    }

    private static boolean devicesInOrder(String rendered, String firefox, String safari, String chrome) {
        return Pattern.compile(".*Firefox on mbp-oliver.*?" + Pattern.quote(firefox) + ".*Safari on iPad.*?"
                            + Pattern.quote(safari) + ".*Chrome on build-box.*?" + Pattern.quote(chrome) + ".*")
                            .matcher(TestText.unwrapped(rendered)).matches();
    }
}
