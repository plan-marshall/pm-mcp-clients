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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The short kind word of every need kind fits the ten-cell word bound of the twelve-cell need column
 * in both languages and is the catalogue's short key, never a cut of the long word.
 *
 * <p>The count form ({@code ! 2 · word}) spends six of the twelve cells before the word. Its text
 * always holds the whole word, but the cell shows it whole only for a word of up to six cells; a
 * longer word is cut to the cell and ends in {@code …}.
 */
@EnableGeneratorController
@DisplayName("The short kind word of a need")
class ShortNeedKindTest {

    private static final int WORD_LIMIT = RowLayout.NEED_COLUMNS - 2;

    /** What the need cell shows for two needs of a kind, in English and in German. */
    private record CountCells(String en, String de) {
    }

    private static final Map<NeedsOperatorKind, CountCells> COUNT_CELLS = Map.ofEntries(
                        Map.entry(NeedsOperatorKind.DECISION,
                                            new CountCells("! 2 \u00b7 decis\u2026", "! 2 \u00b7 Entsc\u2026")),
                        Map.entry(NeedsOperatorKind.WAIVER,
                                            new CountCells("! 2 \u00b7 waiver", "! 2 \u00b7 Waiver")),
                        Map.entry(NeedsOperatorKind.WAITS_FOR_YOU,
                                            new CountCells("! 2 \u00b7 waiti\u2026", "! 2 \u00b7 wartet")),
                        Map.entry(NeedsOperatorKind.STALLED,
                                            new CountCells("! 2 \u00b7 stall\u2026", "! 2 \u00b7 steht")),
                        Map.entry(NeedsOperatorKind.OVERDUE,
                                            new CountCells("! 2 \u00b7 overd\u2026", "! 2 \u00b7 \u00fcberf\u2026")),
                        Map.entry(NeedsOperatorKind.CONDITION,
                                            new CountCells("! 2 \u00b7 fix n\u2026", "! 2 \u00b7 Korre\u2026")),
                        Map.entry(NeedsOperatorKind.INTEGRITY_HOLD,
                                            new CountCells("! 2 \u00b7 integ\u2026", "! 2 \u00b7 Integ\u2026")),
                        Map.entry(NeedsOperatorKind.HELD,
                                            new CountCells("! 2 \u00b7 held", "! 2 \u00b7 angeh\u2026")),
                        Map.entry(NeedsOperatorKind.LANDING_FAILED,
                                            new CountCells("! 2 \u00b7 landi\u2026", "! 2 \u00b7 Absch\u2026")),
                        Map.entry(NeedsOperatorKind.FINDINGS,
                                            new CountCells("! 2 \u00b7 findi\u2026", "! 2 \u00b7 Befun\u2026")),
                        Map.entry(NeedsOperatorKind.SETUP,
                                            new CountCells("! 2 \u00b7 setup", "! 2 \u00b7 Setup")),
                        Map.entry(NeedsOperatorKind.CREDENTIAL,
                                            new CountCells("! 2 \u00b7 crede\u2026", "! 2 \u00b7 Zugang")),
                        Map.entry(NeedsOperatorKind.CLEANUP_DUE,
                                            new CountCells("! 2 \u00b7 clean\u2026", "! 2 \u00b7 Aufr\u00e4\u2026")),
                        Map.entry(NeedsOperatorKind.DISK_SHORT,
                                            new CountCells("! 2 \u00b7 disk", "! 2 \u00b7 Platte")),
                        Map.entry(NeedsOperatorKind.KIT_REFUSED,
                                            new CountCells("! 2 \u00b7 kit", "! 2 \u00b7 Kit")),
                        Map.entry(NeedsOperatorKind.OTHER,
                                            new CountCells("! 2 \u00b7 reason", "! 2 \u00b7 Grund")));

    @ParameterizedTest(name = "{0} in en and de")
    @EnumSource(NeedsOperatorKind.class)
    @DisplayName("shortNeedsItemKind names the catalogue's short word and fits the need cell")
    void shortKindFitsTheNeedCellForEveryKindAndLanguage(NeedsOperatorKind kind) {
        for (var locale : List.of("en", "de")) {
            var key = "overview.needs.short." + kind.value();
            assertTrue(MessageCatalogue.hasKey(locale, key), locale + " lacks " + key);
            var word = OverviewFormatting.shortNeedsItemKind(kind, locale);
            var expected = MessageCatalogue.format(locale, key, Map.of());
            assertAll(
                                () -> assertEquals(10, WORD_LIMIT, "the ! marker and space take two cells"),
                                () -> assertFalse(word.isBlank(), locale + " word is blank for " + kind),
                                () -> assertEquals(expected, word, locale + " short word for " + kind),
                                () -> assertTrue(TuiLayout.displayWidth(word) <= WORD_LIMIT,
                                                    locale + " " + word + " is " + TuiLayout.displayWidth(word) + " cells"),
                                () -> assertFalse(word.contains("\u2026"), locale + " " + word + " is cut"),
                                () -> assertFalse(word.contains("..."), locale + " " + word + " is cut"));
        }
    }

    @ParameterizedTest(name = "{0} in en and de")
    @EnumSource(NeedsOperatorKind.class)
    @DisplayName("the count form of needText holds the short word, and the need cell cuts what does not fit")
    void countFormIsCutToTheNeedCellForEveryKindAndLanguage(NeedsOperatorKind kind) {
        var expected = COUNT_CELLS.get(kind);
        assertNotNull(expected, "no expected count cell for " + kind);
        for (var locale : List.of("en", "de")) {
            var word = OverviewFormatting.shortNeedsItemKind(kind, locale);
            var countPrefix = MessageCatalogue.format(locale, "overview.needs.count", Map.of("count", 2));
            var countText = OverviewFormatting.needText(locale, kind.value(), 2);
            var expectedCell = "de".equals(locale) ? expected.de() : expected.en();
            var rendered = RowLayout.builder()
                                .need(countText)
                                .id("row")
                                .title("Title")
                                .order(RowLayout.Kind.NEED, RowLayout.Kind.ID, RowLayout.Kind.TITLE)
                                .build()
                                .compose(120, true);
            var cell = rendered.stream().map(TuiSegment::text).findFirst().orElse("");
            assertAll(
                                () -> assertEquals(countPrefix + " \u00b7 " + word, countText,
                                                    locale + " count form for " + kind),
                                () -> assertEquals(expectedCell, cell.stripTrailing(), locale + " cell for " + kind));
        }
    }
}
