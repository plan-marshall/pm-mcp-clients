/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The need cell's words fit the twelve-cell need column, in English and in German. The expected
 * words are the contract: a word chosen to fit is named here rather than derived, so a catalogue
 * change that would overflow the column fails this test.
 */
@DisplayName("The need column's words")
class NeedColumnsTest {

    @ParameterizedTest(name = "{0} fits in en and de")
    @CsvSource(delimiter = '|', value = {
                        "decision|! decision|! Entscheid",
                        "waiver|! waiver|! Waiver",
                        "waits_for_you|! waiting|! wartet",
                        "integrity_pause|! integrity|! Integrit\u00e4t",
                        "stalled|! stalled|! steht",
                        "condition|! fix needed|! Korrektur",
                        "held|! held|! angehalten",
                        "landing_failed|! landing|! Landung",
                        "findings|! findings|! Findings",
                        "setup|! setup|! Setup",
                        "credential|! credential|! Zugang",
                        "cleanup_due|! cleanup|! Aufr\u00e4umen",
                        "other|! reason|! Grund"
    })
    @DisplayName("each settled kind names only words its column holds")
    void needsFitTheColumn(String kind, String english, String german) {
        var en = OverviewFormatting.needText("en", kind, 1);
        var de = OverviewFormatting.needText("de", kind, 1);
        assertAll(
                            () -> assertEquals(english, en),
                            () -> assertEquals(german, de),
                            () -> assertTrue(TuiLayout.displayWidth(en) <= RowLayout.NEED_COLUMNS,
                                                "en " + en + " is " + TuiLayout.displayWidth(en)),
                            () -> assertTrue(TuiLayout.displayWidth(de) <= RowLayout.NEED_COLUMNS,
                                                "de " + de + " is " + TuiLayout.displayWidth(de)));
    }

    @Test
    @DisplayName("a count-prefixed marker uses the short word too")
    void countPrefixUsesTheShortWord() {
        var german = OverviewFormatting.needText("de", "waits_for_you", 2);
        assertAll(
                            () -> assertEquals("! 2 \u00b7 wartet", german),
                            () -> assertTrue(TuiLayout.displayWidth(german) <= RowLayout.NEED_COLUMNS,
                                                "de " + german + " is " + TuiLayout.displayWidth(german)));
    }
}
