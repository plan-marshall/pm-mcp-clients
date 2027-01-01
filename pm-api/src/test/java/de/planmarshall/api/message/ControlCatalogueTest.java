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
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.planmarshall.api.control.HoldKind;
import de.planmarshall.api.control.PlanAction;

@DisplayName("ControlCatalogueTest")
class ControlCatalogueTest {

    @Test
    @DisplayName("should load the control area in English and German with identical key sets")
    void shouldLoadControlArea() {
        var en = MessageCatalogue.getMessages("en", "control");
        var de = MessageCatalogue.getMessages("de", "control");

        assertFalse(en.isEmpty(), "English control messages must not be empty");
        assertFalse(de.isEmpty(), "German control messages must not be empty");
        assertEquals(new TreeSet<>(en.keySet()), new TreeSet<>(de.keySet()),
                "Keys in English and German control message packs must match exactly");
    }

    /**
     * The prefix rule the text tables rest on, checked over the packs instead of the document: the
     * control area's keys are {@code control} keys, and the shared conflict words the tables named
     * live in the {@code common} area under {@code common.conflict.}.
     */
    @Test
    @DisplayName("the control area's keys are control.* keys and the conflict words are common.* keys")
    void shouldKeepThePrefixRuleOverThePacks() {
        for (var locale : MessageCatalogue.SUPPORTED_LOCALES) {
            var controlKeys = MessageCatalogue.getMessages(locale, "control").keySet();
            assertFalse(controlKeys.isEmpty(), locale + ": the control pack must carry its texts");
            assertTrue(controlKeys.stream().allMatch(key -> key.startsWith("control.")),
                    locale + ": a key outside control.* in the control pack: " + controlKeys);
            assertTrue(MessageCatalogue.getMessages(locale, "common").keySet().stream()
                            .anyMatch(key -> key.startsWith("common.conflict.")),
                    locale + ": the common.conflict.* words the tables named are gone");
        }
    }

    @Test
    @DisplayName("should name the start over the full scope with the count it makes, and without one where it is unknown")
    void shouldNameTheStartOverTheScope() {
        var full = Map.of("running", 4, "scope", 3);
        var unknown = Map.of("running", "unknown", "scope", 3);

        assertAll(
                () -> assertEquals("Start it anyway (4 of 3 at once)",
                        MessageCatalogue.format("en", "control.epic.start_over_scope", full)),
                () -> assertEquals("Starte ihn trotzdem (4 von 3 gleichzeitig)",
                        MessageCatalogue.format("de", "control.epic.start_over_scope", full)),
                () -> assertEquals("Start it anyway",
                        MessageCatalogue.format("en", "control.epic.start_over_scope", unknown)),
                () -> assertEquals("Starte ihn trotzdem",
                        MessageCatalogue.format("de", "control.epic.start_over_scope", unknown)));
    }

    @Test
    @DisplayName("should assert every plan action and hold kind has a key in both packs")
    void shouldHaveKeysForEveryEnumValue() {
        for (var action : PlanAction.values()) {
            var key = "control.plan." + action.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for action: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for action: " + key);
        }
        for (var kind : HoldKind.values()) {
            var key = "control.hold.kind." + kind.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for hold kind: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for hold kind: " + key);
        }
    }

    /**
     * The closed cause list of each hold kind (core's {@code Hold.Cause} and the State Catalogue,
     * § Holds and Their Acts), with the kind as its fallback sentence.
     */
    private static final Map<String, java.util.List<String>> HOLD_CAUSES = Map.of(
            "stalled", java.util.List.of("no_progress"),
            "overdue", java.util.List.of("no_change", "long_running"),
            "condition", java.util.List.of("precondition_unmet", "footprint_violation"),
            "integrity_hold", java.util.List.of("store_tampered", "enrolment_tampered",
                    "git_metadata_changed"),
            "held", java.util.List.of("lost", "infeasible", "row_unknown", "row_not_launchable",
                    "spec_unreadable"),
            "landing_failed", java.util.List.of("ejected", "closed", "timed_out", "cancelled",
                    "refused_merge", "refused_push"));

    @Test
    @DisplayName("should carry a sentence for every cause of the closed hold lists in both languages")
    void shouldHaveCauseSentencesForEveryClosedListCause() {
        assertEquals(19, HOLD_CAUSES.values().stream().mapToInt(java.util.List::size).sum(),
                "the closed cause list of the six hold kinds holds 19 causes");
        for (var entry : HOLD_CAUSES.entrySet()) {
            var kind = entry.getKey();
            var kindKey = "control.hold.cause." + kind;
            var kindEn = MessageCatalogue.format("en", kindKey, Map.of());
            var kindDe = MessageCatalogue.format("de", kindKey, Map.of());
            assertAll("kind " + kind,
                    () -> assertFalse(kindEn.isBlank(), kindKey + " (en)"),
                    () -> assertFalse(kindDe.isBlank(), kindKey + " (de)"),
                    () -> assertTrue(MessageCatalogue.hasKey("de", kindKey), kindKey + " (de)"));
            for (var cause : entry.getValue()) {
                var key = kindKey + "." + cause;
                var en = MessageCatalogue.format("en", key, Map.of());
                var de = MessageCatalogue.format("de", key, Map.of());
                assertAll("cause " + kind + "." + cause,
                        () -> assertTrue(MessageCatalogue.hasKey("en", key), key + " (en)"),
                        () -> assertTrue(MessageCatalogue.hasKey("de", key), key + " (de)"),
                        () -> assertFalse(en.isBlank(), key),
                        () -> assertFalse(de.isBlank(), key),
                        () -> assertEquals(false, en.equals(kindEn),
                                key + " should name its cause, not only its kind"));
            }
        }
    }

    @Test
    @DisplayName("should format the unknown scope text word for word in both languages")
    void shouldFormatTheUnknownScopeText() {
        var params = Map.of("epic", "relay-hardening", "scope", 3, "plan", "relay-token-store");

        assertEquals("How many plans run is not known; relay-hardening may run 3 at once, and the next "
                + "plan, relay-token-store, waits for a free place.",
                MessageCatalogue.format("en", "control.epic.scope_unknown", params));
        assertEquals("Wie viele Pl\u00e4ne laufen, ist nicht bekannt; relay-hardening darf 3 gleichzeitig "
                + "ausf\u00fchren, und der n\u00e4chste Plan, relay-token-store, wartet auf einen freien Platz.",
                MessageCatalogue.format("de", "control.epic.scope_unknown", params));
    }

    @Test
    @DisplayName("should format parameterized control messages in both languages")
    void shouldFormatParameterizedMessages() {
        assertEquals("Pause fix-relay?", MessageCatalogue.format("en", "control.pause.title",
                Map.of("plan", "fix-relay")));
        assertEquals("fix-relay anhalten?", MessageCatalogue.format("de", "control.pause.title",
                Map.of("plan", "fix-relay")));

        assertEquals("pausing after the task", MessageCatalogue.format("en", "control.plan.state.pausing",
                Map.of("point", "task")));
        assertEquals("h\u00e4lt nach der Phase an", MessageCatalogue.format("de", "control.plan.state.pausing",
                Map.of("point", "phase")));

        assertEquals("a condition", MessageCatalogue.format("en", "control.hold.kind.condition", Map.of()));
        assertEquals("eine Integrit\u00e4tssperre", MessageCatalogue.format("de", "control.hold.kind.integrity_hold",
                Map.of()));

        assertEquals("Applies where fix-relay next reads it; the plan's version becomes 8.",
                MessageCatalogue.format("en", "control.settings.applies",
                        Map.of("plan", "fix-relay", "version", 8)));
    }
}
