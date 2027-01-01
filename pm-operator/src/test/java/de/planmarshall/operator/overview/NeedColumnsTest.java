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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The need cell's words fit the twelve-cell need column, in English and in German. The expected
 * words are the contract: a word chosen to fit is named here rather than derived, so a catalogue
 * change that would overflow the column fails this test.
 */
@EnableGeneratorController
@DisplayName("The need column's words")
class NeedColumnsTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-16T16:00:00Z"),
                        ZoneOffset.UTC);

    @ParameterizedTest(name = "{0} fits in en and de")
    @CsvSource(delimiter = '|', value = {
                        "decision|! decision|! Entscheid",
                        "waiver|! waiver|! Waiver",
                        "waits_for_you|! waiting|! wartet",
                        "integrity_hold|! integrity|! Integrit\u00e4t",
                        "stalled|! stalled|! steht",
                        "condition|! fix needed|! Korrektur",
                        "held|! held|! angehalten",
                        "landing_failed|! landing|! Abschluss",
                        "findings|! findings|! Befunde",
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

    @ParameterizedTest(name = "{0} at {1} columns")
    @CsvSource({"en, 120", "en, 80", "de, 120", "de, 80"})
    @DisplayName("a placeless machine row never repeats its kind in the subject cell")
    void machineRowNamesTheKindOnce(String locale, int columns) {
        var credential = new NeedsOperatorItem(NeedsOperatorKind.CREDENTIAL,
                            "/api/v1/credentials/" + Generators.letterStrings(4, 8).next(),
                            null, null, null, Instant.parse("2026-10-16T09:00:00Z"), "nothing");
        var cleanup = new NeedsOperatorItem(NeedsOperatorKind.CLEANUP_DUE,
                            "/api/v1/system/cleanup", null, null, null,
                            Instant.parse("2026-10-15T08:00:00Z"), "nothing");
        var page = new NeedsOperatorPage(1, 1, false, false, 2, List.of(credential, cleanup));

        var machineRows = new ProjectsOverviewLevel(List.of(), page).rows(locale, CLOCK).stream()
                            .filter(TuiRow::needsOperator)
                            .toList();

        assertEquals(2, machineRows.size(), "both machine items are rows: " + machineRows);
        for (var row : machineRows) {
            var layout = Objects.requireNonNull(row.layout(), "a laid-out row: " + row.id());
            var kindCell = cellText(layout, RowLayout.Kind.NEED);
            var subjectCell = cellText(layout, RowLayout.Kind.TITLE);
            var drawn = layout.compose(columns - 2, false).stream().map(TuiSegment::text).reduce("", String::concat);
            assertAll(
                                () -> assertFalse(kindCell.isBlank(), "the act cell names the act"),
                                () -> assertTrue(subjectCell.isBlank(),
                                                    "a placeless machine row shows no title, as the design draws "
                                                                        + "the reason alone: " + subjectCell),
                                () -> assertTrue(drawn.contains(kindCell.trim()),
                                                    "the row is drawn at " + columns + " columns: " + drawn),
                                () -> assertTrue(TuiLayout.displayWidth(drawn) <= columns - 2, drawn));
        }
    }

    @ParameterizedTest(name = "{0}: {1}, {2}")
    @CsvSource({"CREDENTIAL, credentials", "CLEANUP_DUE, cleanup"})
    @DisplayName("a need of the machine fills its scope, its age and its command at 120 columns (CR2-067)")
    void machineRowFillsItsColumns(NeedsOperatorKind kind, String command) {
        var item = new NeedsOperatorItem(kind, "/api/v1/" + Generators.letterStrings(4, 8).next(), null, null, null,
                            Instant.parse("2026-10-15T08:00:00Z"), "nothing");
        var page = new NeedsOperatorPage(1, 1, false, false, 1, List.of(item));

        var row = new ProjectsOverviewLevel(List.of(), page).rows("en", CLOCK, 120, 40, Set.of()).stream()
                            .filter(TuiRow::needsOperator).findFirst().orElseThrow();

        var layout = Objects.requireNonNull(row.layout(), "a laid-out row");
        assertAll(
                            () -> assertEquals("machine", cellText(layout, RowLayout.Kind.SCOPE).strip()),
                            () -> assertEquals("1 d 8 h", cellText(layout, RowLayout.Kind.AGE).strip()),
                            () -> assertEquals(command, cellText(layout, RowLayout.Kind.COMMAND).strip()),
                            () -> assertEquals("", cellText(layout, RowLayout.Kind.ID_FIELD).strip()));
    }

    private static String cellText(RowLayout layout, RowLayout.Kind kind) {
        return layout.cells().stream()
                            .filter(cell -> cell.kind() == kind)
                            .map(RowLayout.Cell::text)
                            .findFirst()
                            .orElse("");
    }
}
