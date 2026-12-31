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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.planmarshall.api.control.EpicTerminalReason;
import de.planmarshall.api.control.PlanOutcome;
import de.planmarshall.api.overview.NeedsOperatorKind;

@DisplayName("OverviewCatalogueTest")
class OverviewCatalogueTest {

    @Test
    @DisplayName("should load overview area in English and German with identical key sets")
    void shouldLoadOverviewAreaInEnglishAndGerman() {
        var en = MessageCatalogue.getMessages("en", "overview");
        var de = MessageCatalogue.getMessages("de", "overview");

        assertFalse(en.isEmpty(), "English overview messages must not be empty");
        assertFalse(de.isEmpty(), "German overview messages must not be empty");

        var enKeys = new TreeSet<>(en.keySet());
        var deKeys = new TreeSet<>(de.keySet());

        assertEquals(enKeys, deKeys, "Keys in English and German overview message packs must match exactly");
    }

    @Test
    @DisplayName("the waiver has one word, under the contract's kind: overview.needs.waiver_request is gone from both packs")
    void shouldNotCarryTheWaiverRequestKey() {
        for (var locale : new String[]{"en", "de"}) {
            var messages = MessageCatalogue.getMessages(locale, "overview");

            assertFalse(messages.containsKey("overview.needs.waiver_request"),
                    "overview.needs.waiver_request must not come back in the " + locale + " pack");
            assertTrue(messages.containsKey("overview.needs.waiver"), locale);
            assertTrue(messages.containsKey("overview.needs.other"), locale);
        }
    }

    @Test
    @DisplayName("the find list reads the shared kinds: the overview's own kind and wait copies are gone")
    void shouldNameTheKindsAndTheOneWaitWordOnly() {
        var retired = List.of(
                "overview.kind.project", "overview.kind.epic", "overview.kind.plan",
                "overview.find.kind.project", "overview.find.kind.epic", "overview.find.kind.plan",
                "overview.find.kind.decision", "overview.find.kind.report",
                "overview.needs.operator_wait");
        var present = new ArrayList<String>();
        for (var locale : List.of("en", "de")) {
            var messages = MessageCatalogue.getMessages(locale, "overview");
            for (String key : retired) {
                if (messages.containsKey(key)) {
                    present.add(locale + ":" + key);
                }
            }
            assertTrue(messages.containsKey("overview.needs.waits_for_you"), locale);
        }

        assertTrue(present.isEmpty(), "a retired overview key survives: " + present);
    }

    @Test
    @DisplayName("every kind of what needs the operator has its overview.needs word in both packs")
    void shouldCarryTheWordOfEveryNeedsKind() {
        var missing = new ArrayList<String>();
        for (var locale : List.of("en", "de")) {
            var messages = MessageCatalogue.getMessages(locale, "overview");
            for (var kind : NeedsOperatorKind.values()) {
                var key = "overview.needs." + kind.value();
                var value = messages.get(key);
                if (value == null || value.isBlank()) {
                    missing.add(locale + ":" + key);
                }
            }
        }
        assertTrue(missing.isEmpty(), "a needs kind without its word: " + missing);
    }

    @Test
    @DisplayName("should format parameterized overview messages")
    void shouldFormatParameterizedOverviewMessages() {
        var offTrackEn = MessageCatalogue.format("en", "overview.plan.off_track", Map.of("signal", "repeating"));
        assertEquals("off track: repeating", offTrackEn);

        var offTrackDe = MessageCatalogue.format("de", "overview.plan.off_track", Map.of("signal", "repeating"));
        assertEquals("vom Weg ab: repeating", offTrackDe);

        var runningTitle = MessageCatalogue.format("en", "overview.running.title", Map.of());
        assertEquals("Running work", runningTitle);

        var countsEn1 = MessageCatalogue.format("en", "overview.project.counts", Map.of("plans", 1, "epics", 2));
        assertEquals("1 plan · 2 epics", countsEn1);

        var countsDe = MessageCatalogue.format("de", "overview.project.counts", Map.of("plans", 3, "epics", 1));
        assertEquals("3 Pläne · 1 Epic", countsDe);

        var runtimeMsg = MessageCatalogue.format("en", "operator.status.runtime", Map.of(
                "version", "0.9.1",
                "time", "08:14",
                "workers", 2
        ));
        assertEquals("Runtime 0.9.1, running since 08:14 · 2 workers", runtimeMsg);
        assertEquals("1 of 2 build slots in use", MessageCatalogue.format("en", "operator.status.build_slots",
                Map.of("slots", 1, "total", 2)));

        var pausingTask = MessageCatalogue.format("en", "overview.state.pausing", Map.of("point", "task"));
        assertEquals("pausing after the task", pausingTask);

        var outcomeMerged = MessageCatalogue.format("en", "overview.ended.outcome", Map.of("outcome", "merged"));
        assertEquals("merged", outcomeMerged);

        // Verify newly added keys for waiver and waits_for_you
        assertEquals("waiver", MessageCatalogue.format("en", "overview.needs.waiver", Map.of()));
        assertEquals("Waiver", MessageCatalogue.format("de", "overview.needs.waiver", Map.of()));
        assertEquals("waits for you", MessageCatalogue.format("en", "overview.needs.waits_for_you", Map.of()));
        assertEquals("wartet auf dich", MessageCatalogue.format("de", "overview.needs.waits_for_you", Map.of()));
    }

    @Test
    @DisplayName("should name the completion review reason and the badge text in both languages")
    void shouldNameTheCompletionReviewReason() {
        assertAll(
                () -> assertEquals("completion review",
                        MessageCatalogue.getMessages("en", "overview").get("overview.needs.completion_review")),
                () -> assertEquals("Abschlussprüfung",
                        MessageCatalogue.getMessages("de", "overview").get("overview.needs.completion_review")),
                // The badge template is not among the literal keys above; it is pinned here.
                () -> assertTrue(MessageCatalogue.getMessages("en", "overview").containsKey("overview.needs.badge")),
                () -> assertTrue(MessageCatalogue.getMessages("de", "overview").containsKey("overview.needs.badge")));
    }

    @Test
    @DisplayName("should normalize locale and handle fallback languages")
    void shouldNormalizeLocale() {
        assertEquals("en", MessageCatalogue.normalizeLocale(null));
        assertEquals("en", MessageCatalogue.normalizeLocale(""));
        assertEquals("en", MessageCatalogue.normalizeLocale("   "));
        assertEquals("en", MessageCatalogue.normalizeLocale("en"));
        assertEquals("de", MessageCatalogue.normalizeLocale("de"));
        assertEquals("en", MessageCatalogue.normalizeLocale("en-US"));
        assertEquals("de", MessageCatalogue.normalizeLocale("de_DE"));
        assertEquals("en", MessageCatalogue.normalizeLocale("fr-FR"));
        assertEquals("en", MessageCatalogue.normalizeLocale("es_ES"));
    }

    @Test
    @DisplayName("should handle ICU parser edge cases and branch coverage")
    void shouldHandleIcuEdgeCases() {
        // Fallback when key is missing completely
        assertEquals("unknown.key", MessageCatalogue.format("en", "unknown.key", Map.of()));

        // Template without braces
        assertEquals("Running work", MessageCatalogue.format("en", "overview.running.title", null));

        // Plural exact match (=0) vs one vs other
        var reports0 = MessageCatalogue.format("en", "operator.overview.keys.reports", Map.of("count", 0));
        assertEquals("reports", reports0);
        var reports1 = MessageCatalogue.format("en", "operator.overview.keys.reports", Map.of("count", 1));
        assertEquals("1 report", reports1);
        var reports5 = MessageCatalogue.format("en", "operator.overview.keys.reports", Map.of("count", 5));
        assertEquals("5 reports", reports5);
        var reportsInvalid = MessageCatalogue.format("en", "operator.overview.keys.reports", Map.of("count", "not_a_num"));
        assertEquals("reports", reportsInvalid);

        // Select other fallback
        var pausingPhase = MessageCatalogue.format("en", "overview.state.pausing", Map.of("point", "other_point"));
        assertEquals("pausing after the phase", pausingPhase);

        // Ended outcome other fallback
        var outcomeOther = MessageCatalogue.format("en", "overview.ended.outcome", Map.of("outcome", "unknown_outcome"));
        assertEquals("ended", outcomeOther);
    }

    @Test
    @DisplayName("every way a plan or an epic ends has a branch of its own in both languages, so a client that reads the branches writes each of them")
    void everyEndHasABranchOfItsOwn() {
        for (var locale : List.of("en", "de")) {
            var outcomes = MessageCatalogue.get(locale, "overview.ended.outcome");
            var ends = MessageCatalogue.get(locale, "overview.ended.epic_end");
            assertAll(locale,
                    () -> assertEquals(List.of(), Arrays.stream(PlanOutcome.values()).map(PlanOutcome::value)
                                    .filter(value -> !outcomes.contains(" " + value + " {")).toList(),
                            "outcomes of a plan without a branch"),
                    () -> assertEquals(List.of(), Arrays.stream(EpicTerminalReason.values())
                                    .map(EpicTerminalReason::value)
                                    .filter(value -> !ends.contains(" " + value + " {")).toList(),
                            "ends of an epic without a branch"),
                    () -> assertTrue(outcomes.contains(" other {") && ends.contains(" other {"),
                            "both texts keep the general branch"));
        }
    }
}
