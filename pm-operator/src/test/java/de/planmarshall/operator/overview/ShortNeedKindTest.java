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
 * The short kind word of every need kind fits the ten-cell word bound of the twelve-cell need column in both languages and
 * is the catalogue's short key, never a cut of the long word; the count form keeps the word and
 * fits the twelve-cell need column.
 */
@EnableGeneratorController
@DisplayName("The short kind word of a need")
class ShortNeedKindTest {

    private static final int WORD_LIMIT = RowLayout.NEED_COLUMNS - 2;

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
    @DisplayName("the count form of needText keeps the short word and fits the need cell")
    void countFormFitsTheNeedCellForEveryKindAndLanguage(NeedsOperatorKind kind) {
        for (var locale : List.of("en", "de")) {
            var word = OverviewFormatting.shortNeedsItemKind(kind, locale);
            var countPrefix = MessageCatalogue.format(locale, "overview.needs.count", Map.of("count", 2));
            var countText = OverviewFormatting.needText(locale, kind.value(), 2);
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
                                () -> assertTrue(TuiLayout.displayWidth(cell) <= RowLayout.NEED_COLUMNS,
                                                    locale + " " + cell + " is " + TuiLayout.displayWidth(cell) + " cells"),
                                () -> assertTrue(cell.startsWith(countPrefix), locale + " " + cell));
        }
    }
}
