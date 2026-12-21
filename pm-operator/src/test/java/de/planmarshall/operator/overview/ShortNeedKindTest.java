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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The short kind word of every need kind fits the twelve-cell need column in both languages and
 * is the catalogue's short key, never a cut of the long word.
 */
@EnableGeneratorController
@DisplayName("The short kind word of a need")
class ShortNeedKindTest {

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
                                () -> assertFalse(word.isBlank(), locale + " word is blank for " + kind),
                                () -> assertEquals(expected, word, locale + " short word for " + kind),
                                () -> assertTrue(TuiLayout.displayWidth(word) <= RowLayout.NEED_COLUMNS,
                                                    locale + " " + word + " is " + TuiLayout.displayWidth(word) + " cells"),
                                () -> assertFalse(word.contains("\u2026"), locale + " " + word + " is cut"),
                                () -> assertFalse(word.contains("..."), locale + " " + word + " is cut"));
        }
    }
}
