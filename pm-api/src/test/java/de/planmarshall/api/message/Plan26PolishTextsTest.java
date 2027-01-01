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

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import de.planmarshall.api.control.EpicTerminalReason;
import de.planmarshall.api.control.PlanOutcome;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.onboarding.ConsentKind;

/**
 * The catalogue texts of PLAN-26's polish deliverable (TE-242, 244, 245, 247, 252, 254, 256, 257,
 * 259, 260, 261, 263, 264, 266).
 */
@DisplayName("PLAN-26 polish catalogue texts")
@EnableGeneratorController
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

    /** The automatic run never asks the consents to updates (Consents, The Kinds), so it lists no detail of them. */
    private static final Set<ConsentKind> UPDATE_CONSENTS = EnumSet.of(ConsentKind.UPDATE_KIT_SKILL,
            ConsentKind.UPDATE_KIT_SERVER, ConsentKind.UPDATE_PROJECT_SKILL, ConsentKind.CHECK_KIT_UPDATES,
            ConsentKind.INSTALL_RELEASE);

    @Test
    @DisplayName("the automatic run lists no detail of a consent to updates, which it never asks")
    void automaticRunListsNoConsentToUpdates() {
        for (var kind : UPDATE_CONSENTS) {
            assertFalse(MessageCatalogue.hasKey("en", "onboard.auto.consent.detail." + kind.wireValue()),
                    kind.wireValue());
        }
    }

    @Test
    @DisplayName("the keys the design names exist in English and German")
    void designNamedKeysExist() {
        for (var locale : new String[]{"en", "de"}) {
            for (var kind : ConsentKind.values()) {
                if (kind == ConsentKind.AUTO_RUN || UPDATE_CONSENTS.contains(kind)) {
                    continue;
                }
                var key = "onboard.auto.consent.detail." + kind.wireValue();
                assertTrue(MessageCatalogue.hasKey(locale, key), locale + " lacks " + key);
                assertFalse(MessageCatalogue.get(locale, key).isBlank(), locale + " has blank " + key);
            }
            for (var key : new String[]{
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
                () -> assertEquals("cleanup --kept lists them, cleanup --release lets them go.",
                        format("en", "operator.cleanup.ignored_hint", Map.of())),
                () -> assertEquals("cleanup --kept listet sie, cleanup --release lässt sie los.",
                        format("de", "operator.cleanup.ignored_hint", Map.of()))
        );
    }

    @Test
    @DisplayName("consent and unavailable-store titles match the transcripts")
    void consentAndStoreTitles() {
        var store = Generators.letterStrings(3, 24).next();

        assertAll(
                () -> assertEquals("Ask the steward to refine the defaults?",
                        format("en", "onboard.roles.consent.title", Map.of())),
                () -> assertEquals("Den Steward bitten, die Vorgaben zu verfeinern?",
                        format("de", "onboard.roles.consent.title", Map.of())),
                () -> assertEquals("The " + store + " is not available now",
                        format("en", "onboard.store.unavailable.title", Map.of("store", store))),
                () -> assertEquals(store + " ist jetzt nicht verf\u00fcgbar",
                        format("de", "onboard.store.unavailable.title", Map.of("store", store)))
        );
    }

    @Test
    @DisplayName("not answering follows the design in both languages")
    void notAnsweringFollowsDesign() {
        assertAll(
                () -> assertEquals("The runtime does not answer. pm-operator drain sends it a signal.",
                        format("en", "operator.system.not_answering", Map.of())),
                () -> assertEquals("Die Runtime antwortet nicht. pm-operator drain sendet ihr ein Signal.",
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
                () -> assertEquals("gestoppt",
                        format("de", "overview.ended.short.aborted", Map.of())),
                () -> assertEquals("wegen einer Integrit\u00e4tssperre gestoppt",
                        format("de", "overview.ended.outcome", Map.of("outcome", "aborted")))
        );
    }

    @ParameterizedTest
    @MethodSource("outcomesWithOneWord")
    @DisplayName("an outcome has one German word in the list and in the printed tree (CR2-053)")
    void germanOutcomeHasOneWord(String outcome) {
        assertEquals(format("de", "overview.ended.outcome", Map.of("outcome", outcome)),
                format("de", "overview.ended.short." + outcome, Map.of()));
    }

    /** Every outcome of a plan and every end of an epic but the abort, whose short text is its own. */
    static Stream<String> outcomesWithOneWord() {
        return Stream.concat(
                EnumSet.complementOf(EnumSet.of(PlanOutcome.ABORTED)).stream().map(PlanOutcome::value),
                Arrays.stream(EpicTerminalReason.values()).map(EpicTerminalReason::value)).distinct();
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
                () -> assertEquals("Revoked: iPad (dev-1)",
                        format("en", "operator.devices.revoked", Map.of("label", "iPad", "id", "dev-1"))),
                () -> assertEquals("Revoked 2 devices. No browser is paired; web pair issues a new code.",
                        format("en", "operator.devices.revoked_all", Map.of("count", 2))),
                () -> assertEquals("1 consent withdrawn; it is asked again the next time.",
                        format("en", "operator.consents.withdrawn", Map.of("count", 1))),
                () -> assertEquals("The console needs no pairing and is not listed. Network listener: on.",
                        format("en", "operator.devices.console_not_listed",
                                Map.of("state", "on"))),
                () -> assertEquals("The console needs no pairing and is not listed. Network listener: unknown.",
                        format("en", "operator.devices.console_not_listed",
                                Map.of("state", "unknown"))),
                () -> assertEquals("Die Konsole braucht keine Kopplung und steht nicht in der Liste."
                        + " Netzwerk-Listener: unbekannt.",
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
                () -> assertEquals("--now cannot be combined with --drain or --when-done.",
                        format("en", "operator.system.timing_conflict", Map.of())),
                () -> assertEquals("--now ist mit --drain oder --when-done nicht kombinierbar.",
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

/**
 * Deliverable 8's catalogue pins: the German expiry line with its hold count known and unknown,
 * the device revoke texts naming the id and the position form, and the German keys their prompts
 * print.
 */
@DisplayName("PLAN-23 deliverable 8 catalogue")
class OperatorD8CatalogueTest {

    private static String fullExpired(String locale, int count) {
        var expired = MessageCatalogue.format(locale, "operator.settings.tokens.expired", Map.of("count", count));
        return MessageCatalogue.format(locale, "operator.settings.tokens.warned", Map.of("text", expired));
    }

    private static String fullExpiredUnknown(String locale) {
        var expired = MessageCatalogue.format(locale, "operator.settings.tokens.expired_unknown", Map.of());
        return MessageCatalogue.format(locale, "operator.settings.tokens.warned", Map.of("text", expired));
    }

    @Test
    @DisplayName("the German expiry line is a sentence with the count known and unknown")
    void germanExpiryLine() {
        assertAll(
                () -> assertEquals("\u26a0 abgelaufen: h\u00e4lt 1 Plan an", fullExpired("de", 1)),
                () -> assertEquals("\u26a0 abgelaufen: h\u00e4lt 2 Pl\u00e4ne an", fullExpired("de", 2)),
                () -> assertEquals("\u26a0 abgelaufen", fullExpiredUnknown("de")),
                () -> assertEquals("\u26a0 expired: holds 1 plan", fullExpired("en", 1)),
                () -> assertEquals("\u26a0 expired", fullExpiredUnknown("en"))
        );
    }

    @Test
    @DisplayName("the revoke texts name the device id, the bulk count and the position form in en and de")
    void revokeTexts() {
        assertAll(
                () -> assertEquals("Revoke Safari on iPad? (dev-2) It is signed out at once; its open pages close with the reason.",
                        MessageCatalogue.format("en", "operator.devices.revoke_confirm",
                                Map.of("label", "Safari on iPad", "id", "dev-2"))),
                () -> assertEquals("Revoked: Safari on iPad (dev-2)",
                        MessageCatalogue.format("en", "operator.devices.revoked",
                                Map.of("label", "Safari on iPad", "id", "dev-2"))),
                () -> assertTrue(MessageCatalogue.get("en", "operator.devices.revoke_usage")
                        .contains("list position <n>")),
                () -> assertTrue(MessageCatalogue.get("de", "operator.devices.revoke_usage")
                        .contains("Listenposition <n>")),
                () -> assertTrue(MessageCatalogue.get("en", "operator.devices.revoke_others_title")
                        .contains("every browser is signed out")),
                () -> assertTrue(MessageCatalogue.get("de", "operator.devices.revoke_others_title")
                        .contains("jeder Browser wird abgemeldet"))
        );
    }

    @Test
    @DisplayName("the German answer prompts print the keys the German catalogue defines")
    void germanPromptKeys() {
        assertAll(
                () -> assertTrue(MessageCatalogue.get("de", "operator.credentials.store_confirm")
                        .contains("j) speichern")),
                () -> assertTrue(MessageCatalogue.get("en", "operator.credentials.store_confirm")
                        .contains("y) store")),
                () -> assertEquals("j", MessageCatalogue.get("de", "operator.key.yes")),
                () -> assertEquals("y", MessageCatalogue.get("en", "operator.key.yes"))
        );
    }
}
