/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.message;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The catalogue words of PLAN-26: the German landing axis ({@code Abschluss}), the chat key's
 * capitalised German noun, and the {@code --help} descriptions that read as placeholders.
 */
@DisplayName("PLAN-26 catalogue words and help descriptions")
class Plan26TextsTest {

    private static String de(String key) {
        return MessageCatalogue.format("de", key, Map.of());
    }

    private static String en(String key) {
        return MessageCatalogue.format("en", key, Map.of());
    }

    @Test
    @DisplayName("the German landing axis is Abschluss in onboarding, settings, units and needs")
    void germanLandingAxisIsAbschluss() {
        assertAll(
                            () -> assertEquals("Abschluss", de("onboard.defaults.review.landing")),
                            () -> assertEquals("Abschluss", de("onboard.field.landing")),
                            () -> assertEquals("Abschluss", de("unit.axis.landing")),
                            () -> assertEquals("Abschluss", de("control.aspect.landing")),
                            () -> assertEquals("Abschluss fehlgeschlagen", de("overview.needs.landing_failed")),
                            () -> assertEquals("Abschluss", de("overview.needs.short.landing_failed")),
                            () -> assertEquals("Abschluss CI-Fehler \u00b7 l\u00e4uft",
                                                MessageCatalogue.format("de", "overview.landing.unit",
                                                                    Map.of("unit", "CI-Fehler", "state", "l\u00e4uft"))),
                            () -> assertEquals("landing CI failure \u00b7 running",
                                                MessageCatalogue.format("en", "overview.landing.unit",
                                                                    Map.of("unit", "CI failure", "state", "running"))),
                            () -> assertEquals("1 Abschluss fehlgeschlagen",
                                                MessageCatalogue.format("de", "operator.console.badge.landing_failed",
                                                                    Map.of("count", 1))),
                            () -> assertEquals("2 Abschl\u00fcsse fehlgeschlagen",
                                                MessageCatalogue.format("de", "operator.console.badge.landing_failed",
                                                                    Map.of("count", 2))),
                            () -> assertTrue(MessageCatalogue.format("de", "operator.console.notice.landing_failed",
                                                Map.of("epic", "relay", "reason", "conflict")).contains("der Abschluss")),
                            () -> assertTrue(MessageCatalogue.format("de", "overview.landing.removal",
                                                Map.of("count", 2, "state", "l\u00e4uft"))
                                                .startsWith("Entfernen von 2 verschobenen Dokumenten aus git"))
        );
    }

    @Test
    @DisplayName("the German chat key names its noun with a capital letter")
    void chatKeyNounIsCapitalised() {
        assertAll(
                            () -> assertEquals("h) chat", en("operator.decision.prompt.chat")),
                            () -> assertEquals("t) Chat", de("operator.decision.prompt.chat"))
        );
    }

    @Test
    @DisplayName("the English help descriptions name what the verbs do, and the German role word is Rolle")
    void helpDescriptionsAreNotPlaceholders() {
        assertAll(
                () -> assertEquals("Runs a recipe of the project.", en("recipe.description")),
                () -> assertEquals("Runs a recipe of the project.",
                        en("pm-operator.recipe.usage.description")),
                () -> assertEquals("Lists, reads, or opens unread reports.", en("reports.description")),
                () -> assertEquals("Lists, reads, or opens unread reports.",
                        en("pm-operator.reports.usage.description")),
                () -> assertEquals("Cleans up: views open jobs, deletes, reminds, ignores, or manages kept items.",
                        en("cleanup.description")),
                () -> assertEquals("Cleans up: views open jobs, deletes, reminds, ignores, or manages kept items.",
                        en("pm-operator.cleanup.usage.description")),
                () -> assertEquals("Opens the full-screen overview directly.",
                        en("pm-operator.--tui.description")),
                () -> assertEquals("Opens the full-screen overview directly.",
                        en("pm-operator.option.tui")),
                () -> assertEquals("Opens the full-screen overview directly.", en("--tui.description")),
                () -> assertEquals("Liest das wirksame Rollenset und qualifiziert eine Rolle.",
                        de("roles.description")),
                () -> assertEquals("Liest das wirksame Rollenset und qualifiziert eine Rolle.",
                        de("pm-operator.roles.usage.description"))
        );
    }
}
