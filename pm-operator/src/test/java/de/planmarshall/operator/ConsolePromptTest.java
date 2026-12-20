/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@EnableGeneratorController
@DisplayName("ConsolePrompt")
class ConsolePromptTest {

    @Nested
    @DisplayName("prompt formatting")
    class PromptFormatting {

        private final Style plain = new Style(false, false);

        @Test
        @DisplayName("renders the plain prompt when nothing needs the operator")
        void defaultPrompt() {
            assertAll(
                                () -> assertEquals("pm › ", ConsolePrompt.format(0, null, false, plain)),
                                () -> assertEquals("pm › ", ConsolePrompt.format("de", 0, "running", false, plain))
            );
        }

        @Test
        @DisplayName("renders the needs count as pm !18 › and fits 80 columns")
        void needsCount() {
            var prompt = ConsolePrompt.format("en", 18, "running", false, plain);

            assertAll(
                                () -> assertEquals("pm !18 › ", prompt),
                                () -> assertTrue(prompt.length() < 80, prompt),
                                () -> assertEquals("pm !18 › ", ConsolePrompt.format("de", 18, null, false, plain))
            );
        }

        @Test
        @DisplayName("renders the lost connection, stopped, stopping and upgrading states")
        void lifecycleStates() {
            assertAll(
                                () -> assertEquals("pm ✗ reconnecting › ",
                                                    ConsolePrompt.format("en", 18, null, true, plain)),
                                () -> assertEquals("pm ✗ verbinde neu › ",
                                                    ConsolePrompt.format("de", 18, null, true, plain)),
                                () -> assertEquals("pm (stopped) › ",
                                                    ConsolePrompt.format("en", 3, "stopped", false, plain)),
                                () -> assertEquals("pm [stopping] › ",
                                                    ConsolePrompt.format("en", 3, "draining", false, plain)),
                                () -> assertEquals("pm [upgrading] › ",
                                                    ConsolePrompt.format("en", 3, "upgrading", false, plain))
            );
        }

        @Test
        @DisplayName("paints the needs glyph in the attention colour only")
        void paintedGlyph() {
            var painted = ConsolePrompt.format("en", 18, null, false, new Style(true, true));

            assertAll(
                                () -> assertTrue(painted.contains("\u001b[33m!"), painted),
                                () -> assertTrue(painted.endsWith("18 › "), painted),
                                () -> assertFalse(painted.contains("\u001b[33m18"), painted)
            );
        }
    }

    @Nested
    @DisplayName("badge kind formatting")
    class BadgeKindFormatting {

        @Test
        @DisplayName("formats question badges singular and plural")
        void questionBadges() {
            assertAll(
                                () -> assertEquals("1 question", ConsolePrompt.formatBadge("question", 1)),
                                () -> assertEquals("1 question", ConsolePrompt.formatBadge("decision", 1)),
                                () -> assertEquals("3 questions", ConsolePrompt.formatBadge("question", 3)),
                                () -> assertEquals("2 questions", ConsolePrompt.formatBadge("decision", 2))
            );
        }

        @Test
        @DisplayName("formats waiver request badges singular and plural")
        void waiverRequestBadges() {
            assertAll(
                                () -> assertEquals("1 waiver request", ConsolePrompt.formatBadge("waiver", 1)),
                                () -> assertEquals("4 waiver requests", ConsolePrompt.formatBadge("waiver", 4))
            );
        }

        @Test
        @DisplayName("formats operator wait badges")
        void operatorWaitBadges() {
            assertAll(
                                () -> assertEquals("1 waits for you", ConsolePrompt.formatBadge("operator_wait", 1)),
                                () -> assertEquals("2 wait for you", ConsolePrompt.formatBadge("operator_wait", 2))
            );
        }

        @Test
        @DisplayName("formats integrity hold badges")
        void integrityHoldBadges() {
            assertAll(
                                () -> assertEquals("1 integrity hold", ConsolePrompt.formatBadge("integrity_hold", 1)),
                                () -> assertEquals("2 integrity holds", ConsolePrompt.formatBadge("integrity_hold", 2))
            );
        }

        @Test
        @DisplayName("formats hold and status badges")
        void holdBadges() {
            assertAll(
                                () -> assertEquals("1 stalled", ConsolePrompt.formatBadge("stalled", 1)),
                                () -> assertEquals("2 need a fix", ConsolePrompt.formatBadge("condition", 2)),
                                () -> assertEquals("1 held", ConsolePrompt.formatBadge("held", 1)),
                                () -> assertEquals("1 landing failed", ConsolePrompt.formatBadge("landing_failed", 1)),
                                () -> assertEquals("3 new findings", ConsolePrompt.formatBadge("findings", 3)),
                                () -> assertEquals("1 setup", ConsolePrompt.formatBadge("setup", 1)),
                                () -> assertEquals("2 another reason", ConsolePrompt.formatBadge("custom", 2))
            );
        }

        @Test
        @DisplayName("names a kind it has no badge for by the catalogue's word, never the wire word")
        void unknownKindBadgeUsesTheCatalogueWord() {
            var badge = ConsolePrompt.formatBadge("quota_exhausted", 1);

            assertAll(
                                () -> assertEquals("1 another reason", badge),
                                () -> assertFalse(badge.contains("quota_exhausted"), badge)
            );
        }

        @Test
        @DisplayName("names a kind that happens to name another catalogue key as another reason")
        void kindNamingAnotherKeyReadsAsAnotherReason() {
            var title = ConsolePrompt.formatBadge("title", 1);
            var generated = "zz" + Generators.letterStrings(6, 12).next();
            var unknown = ConsolePrompt.formatBadge(generated, 1);

            assertAll(
                                () -> assertEquals("1 another reason", title),
                                () -> assertFalse(title.contains("What waits"), title),
                                () -> assertEquals("1 another reason", unknown),
                                () -> assertFalse(unknown.contains(generated), unknown)
            );
        }

        @Test
        @DisplayName("returns null when count is zero or negative")
        void zeroOrNegativeCount() {
            assertAll(
                                () -> assertNull(ConsolePrompt.formatBadge("question", 0)),
                                () -> assertNull(ConsolePrompt.formatBadge("question", -1))
            );
        }

        @Test
        @DisplayName("formats machine setup badge")
        void machineSetupBadge() {
            assertEquals("setup 3/7", ConsolePrompt.formatMachineSetupBadge(3, 7));
        }

        @Test
        @DisplayName("formats project setup badge")
        void projectSetupBadge() {
            assertEquals("setup pm-mcp-clients 5/9", ConsolePrompt.formatProjectSetupBadge("pm-mcp-clients", 5, 9));
        }

        @Test
        @DisplayName("a project name's control sequence never reaches the prompt")
        void projectSetupBadgeIsClean() {
            var badge = ConsolePrompt.formatProjectSetupBadge("cui\u001b[31mparent", 2, 10);

            assertAll(
                                () -> assertFalse(badge.contains("\u001b"), badge),
                                () -> assertTrue(badge.contains("parent"), badge)
            );
        }
    }

    /**
     * The badge key is derived from {@link NeedsOperatorKind}: every word the enum reads as a kind
     * reads that kind's badge, so the badges cannot drift from the contract's kinds and aliases.
     */
    @Nested
    @DisplayName("badge key derived from the contract's kind")
    class BadgeKeyDerivation {

        @Test
        @DisplayName("the alias waiver_request reads the waiver badge in both languages")
        void waiverRequestReadsTheWaiverBadge() {
            assertAll(
                                () -> assertEquals(ConsolePrompt.badgeKey("waiver"), ConsolePrompt.badgeKey("waiver_request")),
                                () -> assertEquals("2 waiver requests", ConsolePrompt.formatBadge("en", "waiver_request", 2)),
                                () -> assertEquals(ConsolePrompt.formatBadge("en", "waiver", 1),
                                                    ConsolePrompt.formatBadge("en", "waiver_request", 1)),
                                () -> assertEquals(ConsolePrompt.formatBadge("en", "waiver", 2),
                                                    ConsolePrompt.formatBadge("en", "waiver_request", 2)),
                                () -> assertEquals(ConsolePrompt.formatBadge("de", "waiver", 1),
                                                    ConsolePrompt.formatBadge("de", "waiver_request", 1)),
                                () -> assertEquals(ConsolePrompt.formatBadge("de", "waiver", 2),
                                                    ConsolePrompt.formatBadge("de", "waiver_request", 2))
            );
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(value = NeedsOperatorKind.class, mode = EnumSource.Mode.EXCLUDE, names = "OTHER")
        @DisplayName("every kind of the contract has a badge of its own, by its wire word and by its name")
        void everyKindHasItsOwnBadge(NeedsOperatorKind kind) {
            assertAll(
                                () -> assertNotEquals(ConsolePrompt.BADGE_FALLBACK, ConsolePrompt.badgeKey(kind.value()),
                                                    kind.value()),
                                () -> assertEquals(ConsolePrompt.badgeKey(kind.value()), ConsolePrompt.badgeKey(kind.name()),
                                                    kind.name())
            );
        }

        @Test
        @DisplayName("a wire word in another case or with surrounding blanks reads the badge of the canonical word")
        void caseAndBlanksReadTheCanonicalBadge() {
            var kinds = Arrays.stream(NeedsOperatorKind.values())
                                .filter(kind -> kind != NeedsOperatorKind.OTHER)
                                .toArray(NeedsOperatorKind[]::new);
            var canonical = Generators.fixedValues(kinds).next().value();
            var cased = new StringBuilder();
            for (var letter : canonical.toCharArray()) {
                cased.append(Generators.booleans().next() ? Character.toUpperCase(letter) : letter);
            }
            var blanks = " ".repeat(Generators.integers(1, 3).next());
            var variant = blanks + cased + blanks;

            assertAll(
                                () -> assertEquals(ConsolePrompt.badgeKey(canonical), ConsolePrompt.badgeKey(variant), variant),
                                () -> assertEquals(ConsolePrompt.formatBadge("en", canonical, 2),
                                                    ConsolePrompt.formatBadge("en", variant, 2), variant),
                                () -> assertEquals(ConsolePrompt.formatBadge("de", canonical, 2),
                                                    ConsolePrompt.formatBadge("de", variant, 2), variant)
            );
        }
    }
}
