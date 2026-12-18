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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import de.planmarshall.api.onboarding.ConsentKind;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The catalogue texts of PLAN-26's polish deliverable (TE-242, 244, 245, 247, 252, 254, 256, 257,
 * 259, 260, 261, 263, 264, 266).
 */
@DisplayName("PLAN-26 polish catalogue texts")
class Plan26PolishTextsTest {

    private static String format(String locale, String key, Map<String, ?> params) {
        return MessageCatalogue.format(locale, key, params);
    }

    @Test
    @DisplayName("the English badges carry singular and plural forms")
    void englishBadgePlurals() {
        assertAll(
                            () -> assertEquals("1 needs a fix", format("en", "operator.console.badge.conditions",
                                                Map.of("count", 1))),
                            () -> assertEquals("3 need a fix", format("en", "operator.console.badge.conditions",
                                                Map.of("count", 3))),
                            () -> assertEquals("1 landing failed", format("en", "operator.console.badge.landing_failed",
                                                Map.of("count", 1))),
                            () -> assertEquals("2 landings failed", format("en", "operator.console.badge.landing_failed",
                                                Map.of("count", 2))),
                            () -> assertEquals("1 new finding", format("en", "operator.console.badge.findings",
                                                Map.of("count", 1))),
                            () -> assertEquals("3 new findings", format("en", "operator.console.badge.findings",
                                                Map.of("count", 3))),
                            () -> assertEquals("1 setup", format("en", "operator.console.badge.setup_needs",
                                                Map.of("count", 1))),
                            () -> assertEquals("2 setups", format("en", "operator.console.badge.setup_needs",
                                                Map.of("count", 2)))
        );
    }

    @Test
    @DisplayName("the keys the design names exist in English and German")
    void designNamedKeysExist() {
        for (var locale : new String[] {"en", "de"}) {
            for (var kind : ConsentKind.values()) {
                if (kind == ConsentKind.AUTO_RUN) {
                    continue;
                }
                var key = "onboard.auto.consent.detail." + kind.wireValue();
                assertTrue(MessageCatalogue.hasKey(locale, key), locale + " lacks " + key);
                assertFalse(MessageCatalogue.get(locale, key).isBlank(), locale + " has blank " + key);
            }
            for (var key : new String[] {
                                "onboard.auto.consent.remembered", "onboard.auto.consent.tokens",
                                "onboard.defaults.validate.main_per_project",
                                "operator.config.harnesses.default_locked", "operator.cleanup.left_out",
                                "operator.cleanup.kept_hint", "operator.cleanup.ignored_hint"}) {
                assertTrue(MessageCatalogue.hasKey(locale, key), locale + " lacks " + key);
                assertFalse(MessageCatalogue.get(locale, key).isBlank(), locale + " has blank " + key);
            }
        }
        assertAll(
                            () -> assertTrue(format("en", "onboard.auto.consent.tokens",
                                                Map.of("estimate", "about 300 tokens")).contains("about 300 tokens")),
                            () -> assertTrue(format("en", "onboard.auto.consent.remembered",
                                                Map.of("action", "look for harnesses")).contains("look for harnesses")),
                            () -> assertEquals("the default; choose another default first",
                                                format("en", "operator.config.harnesses.default_locked", Map.of())),
                            () -> assertEquals("die Vorgabe; w\u00e4hle zuerst eine andere Vorgabe",
                                                format("de", "operator.config.harnesses.default_locked", Map.of())),
                            () -> assertEquals("kept for good", format("en", "operator.cleanup.left_out", Map.of())),
                            () -> assertEquals("dauerhaft behalten", format("de", "operator.cleanup.left_out", Map.of())),
                            () -> assertEquals("Kept for good 2 (cleanup --kept)",
                                                format("en", "operator.cleanup.kept_hint", Map.of("count", 2))),
                            () -> assertEquals("Dauerhaft behalten 2 (cleanup --kept)",
                                                format("de", "operator.cleanup.kept_hint", Map.of("count", 2))),
                            () -> assertEquals("cleanup --kept lists them, cleanup --release gives them back.",
                                                format("en", "operator.cleanup.ignored_hint", Map.of())),
                            () -> assertEquals("cleanup --kept listet sie, cleanup --release gibt sie wieder frei.",
                                                format("de", "operator.cleanup.ignored_hint", Map.of()))
        );
    }

    @Test
    @DisplayName("consent and unavailable-store titles match the transcripts")
    void consentAndStoreTitles() {
        assertAll(
                            () -> assertEquals("Ask the steward to refine the defaults?",
                                                format("en", "onboard.roles.consent.title", Map.of())),
                            () -> assertEquals("Den Steward bitten, die Vorgaben zu verfeinern?",
                                                format("de", "onboard.roles.consent.title", Map.of())),
                            () -> assertEquals("Linux Secret Service is not available now",
                                                format("en", "onboard.store.unavailable.title",
                                                                    Map.of("store", "Linux Secret Service"))),
                            () -> assertEquals("Linux Secret Service ist gerade nicht verf\u00fcgbar",
                                                format("de", "onboard.store.unavailable.title",
                                                                    Map.of("store", "Linux Secret Service")))
        );
    }

    @Test
    @DisplayName("not answering follows the design in both languages")
    void notAnsweringFollowsDesign() {
        assertAll(
                            () -> assertEquals("The runtime does not answer. pm-operator drain stops it by a signal.",
                                                format("en", "operator.system.not_answering", Map.of())),
                            () -> assertEquals("Die Runtime antwortet nicht. pm-operator drain stoppt sie durch ein Signal.",
                                                format("de", "operator.system.not_answering", Map.of()))
        );
    }

    @Test
    @DisplayName("German short outcomes match the long words and aborted is no noun")
    void germanShortOutcomes() {
        assertAll(
                            () -> assertEquals("zusammengef\u00fchrt",
                                                format("de", "overview.ended.short.merged", Map.of())),
                            () -> assertEquals("abgebrochen",
                                                format("de", "overview.ended.short.cancelled", Map.of())),
                            () -> assertEquals("abgebrochen",
                                                format("de", "overview.ended.short.aborted", Map.of()))
        );
    }

    @Test
    @DisplayName("the German waiting count has a singular")
    void germanWaitingCount() {
        assertAll(
                            () -> assertEquals("1 wartet auf dich",
                                                format("de", "overview.epic.counts.waiting", Map.of("count", 1))),
                            () -> assertEquals("2 warten auf dich",
                                                format("de", "overview.epic.counts.waiting", Map.of("count", 2)))
        );
    }

    @Test
    @DisplayName("the console catalogue follows the text table of 04-console")
    void consoleCatalogueFollowsDesign() {
        assertAll(
                            () -> assertEquals("Reconnected: pm-mcpd 0.9.1, restarted at 14:41."
                                                + " 1 question open, 2 plans running.",
                                                format("en", "operator.console.connection.back", Map.of(
                                                                    "version", "pm-mcpd 0.9.1", "time", "14:41",
                                                                    "questions", 1, "plans", 2))),
                            () -> assertEquals("Wieder verbunden: pm-mcpd 0.9.1, neu gestartet um 14:41."
                                                + " 1 Frage offen, 2 Pl\u00e4ne laufen.",
                                                format("de", "operator.console.connection.back", Map.of(
                                                                    "version", "pm-mcpd 0.9.1", "time", "14:41",
                                                                    "questions", 1, "plans", 2))),
                            () -> assertEquals("Epic storage-v2: 2 held for you",
                                                format("en", "operator.console.notice.held",
                                                                    Map.of("epic", "storage-v2", "count", 2))),
                            () -> assertEquals("Epic storage-v2: 1 wartet auf dich",
                                                format("de", "operator.console.notice.held",
                                                                    Map.of("epic", "storage-v2", "count", 1))),
                            () -> assertEquals("Epic storage-v2: 1 new finding",
                                                format("en", "operator.console.notice.findings",
                                                                    Map.of("epic", "storage-v2", "count", 1))),
                            () -> assertEquals("Epic storage-v2: 3 new findings",
                                                format("en", "operator.console.notice.findings",
                                                                    Map.of("epic", "storage-v2", "count", 3))),
                            () -> assertEquals("Epic storage-v2: 3 neue Findings",
                                                format("de", "operator.console.notice.findings",
                                                                    Map.of("epic", "storage-v2", "count", 3))),
                            () -> assertEquals("Epic storage-v2: the landing failed: git conflict",
                                                format("en", "operator.console.notice.landing_failed",
                                                                    Map.of("epic", "storage-v2", "what", "other",
                                                                                        "reason", "git conflict"))),
                            () -> assertEquals("Epic storage-v2: the removal from git failed: git conflict",
                                                format("en", "operator.console.notice.landing_failed",
                                                                    Map.of("epic", "storage-v2", "what", "removal",
                                                                                        "reason", "git conflict"))),
                            () -> assertEquals("Epic storage-v2: das Entfernen aus git ist fehlgeschlagen: git conflict",
                                                format("de", "operator.console.notice.landing_failed",
                                                                    Map.of("epic", "storage-v2", "what", "removal",
                                                                                        "reason", "git conflict"))),
                            () -> assertEquals("plan fix-relay asks a question",
                                                format("en", "operator.console.notification.question", Map.of(
                                                                    "scope", "plan", "name", "fix-relay", "project", ""))),
                            () -> assertEquals("Plan fix-relay bittet um einen Waiver",
                                                format("de", "operator.console.notification.waiver", Map.of(
                                                                    "plan", "fix-relay"))),
                            () -> assertEquals("plan fix-relay needs you: decision",
                                                format("en", "operator.console.notification.needs", Map.of(
                                                                    "scope", "plan", "name", "fix-relay",
                                                                    "kind", "decision")))
        );
    }

    @Test
    @DisplayName("device and consent results follow the design table")
    void deviceAndConsentResults() {
        assertAll(
                            () -> assertEquals("Renamed: iPad",
                                                format("en", "operator.devices.renamed", Map.of("label", "iPad"))),
                            () -> assertEquals("Umbenannt: iPad",
                                                format("de", "operator.devices.renamed", Map.of("label", "iPad"))),
                            () -> assertEquals("Revoked: iPad",
                                                format("en", "operator.devices.revoked", Map.of("label", "iPad"))),
                            () -> assertEquals("Revoked 2 devices. No browser is paired; web pair issues a new code.",
                                                format("en", "operator.devices.revoked_all", Map.of("count", 2))),
                            () -> assertEquals("Revoked: iPad. web pair issues a new code.",
                                                format("en", "operator.devices.revoked_this", Map.of("label", "iPad"))),
                            () -> assertEquals("1 consent withdrawn; it is asked again the next time.",
                                                format("en", "operator.consents.withdrawn", Map.of("count", 1))),
                            () -> assertEquals("The console needs no pairing and is not listed. Network listener: on.",
                                                format("en", "operator.devices.console_not_listed",
                                                                    Map.of("state", "on"))),
                            () -> assertEquals("The console needs no pairing and is not listed. Network listener: off.",
                                                format("en", "operator.devices.console_not_listed",
                                                                    Map.of("state", "unknown"))),
                            () -> assertEquals("Die Konsole braucht keine Kopplung und steht nicht in der Liste."
                                                + " Netzwerk-Listener: aus.",
                                                format("de", "operator.devices.console_not_listed",
                                                                    Map.of("state", "unknown")))
        );
    }

    @Test
    @DisplayName("the cleanup prompt and timing conflict follow the design")
    void cleanupAndTimingTexts() {
        assertAll(
                            () -> assertEquals("days, at least 7, or never",
                                                format("en", "operator.cleanup.ask_days", Map.of("min", 7))),
                            () -> assertEquals("days, at least 7",
                                                format("en", "operator.cleanup.ask_days.remind", Map.of("min", 7))),
                            () -> assertEquals("--now cannot be combined with --when-done.",
                                                format("en", "operator.system.timing_conflict", Map.of())),
                            () -> assertEquals("--now ist mit --when-done nicht kombinierbar.",
                                                format("de", "operator.system.timing_conflict", Map.of())),
                            () -> assertFalse(MessageCatalogue.getMessages("en", "system")
                                                .containsKey("operator.cleanup.leave_out"),
                                                "the duplicate leave_out key is removed from system"),
                            () -> assertFalse(MessageCatalogue.getMessages("de", "system")
                                                .containsKey("operator.cleanup.leave_out"),
                                                "the duplicate leave_out key is removed from system"),
                            () -> assertEquals("Leave out", format("en", "operator.cleanup.leave_out", Map.of())),
                            () -> assertEquals("Lass aus", format("de", "operator.cleanup.leave_out", Map.of()))
        );
    }

    @Test
    @DisplayName("resident memory and the rate-limit reset read as catalogue words")
    void systemAndStartTexts() {
        assertAll(
                            () -> assertEquals("\u00b7 680 MB im RAM",
                                                format("de", "system.runtime.memory_resident",
                                                                    Map.of("size", "680 MB"))),
                            () -> assertEquals("\u00b7 680 MB resident",
                                                format("en", "system.runtime.memory_resident",
                                                                    Map.of("size", "680 MB"))),
                            () -> assertFalse(format("en", "start.cause.rate_limited_epoch",
                                                Map.of("epoch", 1_792_507_200L)).contains("resets_at")),
                            () -> assertFalse(format("de", "start.cause.rate_limited_epoch",
                                                Map.of("epoch", 1_792_507_200L)).contains("resets_at")),
                            () -> assertTrue(format("en", "start.cause.rate_limited_epoch",
                                                Map.of("epoch", 1_792_507_200L)).contains("1792507200")),
                            () -> assertEquals("aborted by an integrity hold",
                                                format("en", "overview.ended.outcome", Map.of("outcome", "aborted")))
        );
    }

    @Test
    @DisplayName("one word per concept for off track, kept for good and the last sweep")
    void oneWordPerConcept() {
        assertAll(
                            () -> assertEquals("off track: repeating",
                                                format("en", "operator.plan.tree.off_track",
                                                                    Map.of("signal", "repeating"))),
                            () -> assertEquals("vom Weg ab: repeating",
                                                format("de", "operator.plan.tree.off_track",
                                                                    Map.of("signal", "repeating"))),
                            () -> assertTrue(format("de", "operator.cleanup.delete_preview_unchecked",
                                                Map.of("count", 2)).contains("dauerhaft behalten")),
                            () -> assertFalse(format("de", "operator.cleanup.delete_preview_unchecked",
                                                Map.of("count", 2)).contains("f\u00fcr immer")),
                            () -> assertTrue(format("de", "operator.system.cleanup.kept",
                                                Map.of("count", 4, "time", "heute 03:00"))
                                                .contains("letzte Bereinigung")),
                            () -> assertFalse(format("de", "operator.system.cleanup.kept",
                                                Map.of("count", 4, "time", "heute 03:00"))
                                                .contains("letzte Leerung"))
        );
    }

    @Test
    @DisplayName("the German leaving line reads idiomatically")
    void germanLeavingLine() {
        assertAll(
                            () -> assertEquals("Solange die \u00dcbersicht offen war, ist nichts angekommen.",
                                                format("de", "operator.overview.meanwhile", Map.of(
                                                                    "where", "die \u00dcbersicht",
                                                                    "events", format("de",
                                                                                        "operator.overview.meanwhile.nothing",
                                                                                        Map.of())))),
                            () -> assertEquals("ist 1 Entscheidung angekommen",
                                                format("de", "operator.overview.meanwhile.decisions",
                                                                    Map.of("count", 1)))
        );
    }
}
